package com.example.domain.engine

import com.example.data.local.ControllerDecisionRecordEntity
import org.json.JSONObject

/**
 * EVPM Prediction-vs-Outcome Feedback Loop.
 *
 * The [StintSequenceOptimizer] predicts an expected-value-per-minute (EVPM) for every
 * session beat when it builds the daily plan. This engine closes the loop: each prediction
 * is persisted as a [ControllerDecisionRecordEntity] (decisionType [DECISION_TYPE]), and
 * once the matching session type later produces scored learning observations, the realized
 * outcome is compared against what the optimizer expected.
 *
 * The result is a per-beat-type calibration multiplier applied to the *predicted* EVPM the
 * next time the plan is built, so a beat type that systematically over-delivers rises in
 * the selection order and one that systematically under-delivers falls — the utility model
 * itself learns from outcomes instead of staying fixed.
 *
 * Realization signal: the mean [com.example.data.local.LearningObservationEntity.scorePercent]
 * of valid, scored observations of the beat's task type recorded after the prediction was
 * made, expressed as a ratio against [EXPECTED_SCORE_ANCHOR] — the same 72-point mastery
 * anchor the controller uses when sizing expected gains. A ratio above 1 means the learner
 * gained more per minute than the optimizer priced in; below 1 means less.
 */
object EvpmCalibrationEngine {

    const val DECISION_TYPE = "EVPM_PREDICTION"
    const val METADATA_VERSION = 1

    /** Mastery anchor the controller sizes expected gains against. */
    const val EXPECTED_SCORE_ANCHOR = 72f

    /** Predictions older than this never pair with an outcome — the session window passed. */
    const val OUTCOME_WINDOW_MS: Long = 48 * 60 * 60 * 1000L

    /**
     * Bug sweep 12 Dec 2026: predictions older than this are pruned. Calibration is recomputed from the stored rows on
     * every plan build, so this is also its look-back window (90 days of learning is plenty to calibrate on).
     */
    const val PREDICTION_RETENTION_MS: Long = 90L * 24 * 60 * 60 * 1000L

    /**
     * Identity of a plan for prediction logging: the local hour plus the ordered beats and their rounded EVPM. The same
     * plan rebuilt within the hour is not logged again; a changed plan, or the same plan an hour later, is.
     */
    fun planKey(beats: List<DailySessionBeat>, nowMs: Long): String {
        val hour = Math.floorDiv(nowMs, 60L * 60 * 1000L)
        return hour.toString() + "#" + beats.joinToString("|") { "${it.id}:${it.beatType}:${(it.evPerMinute * 10f).toInt()}" }
    }

    /** Shrinkage strength: multiplier = 1 + (n / (n + SHRINKAGE_K)) * (rawRatio - 1). */
    const val SHRINKAGE_K = 4f

    /** Calibration can never move a beat's predicted EVPM outside these bounds. */
    const val MIN_MULTIPLIER = 0.7f
    const val MAX_MULTIPLIER = 1.4f

    /** Minimum paired predictions before a beat type is calibrated at all. */
    const val MIN_PAIRED_SAMPLES = 3

    data class Calibration(
        val multipliersByBeatType: Map<String, Float>,
        val pairedSampleCount: Int
    )

    data class Prediction(
        val beatType: String,
        val predictedEvPerMinute: Float,
        val predictedAt: Long
    )

    data class ScoredOutcome(
        val taskType: String,
        val scorePercent: Int,
        val createdAt: Long
    )

    /** Which learning-observation task type realizes a beat type's outcome. */
    fun taskTypeForBeat(beatType: DailyBeatType): String = when (beatType) {
        DailyBeatType.ADAPTIVE_PROBE_BURST -> "QUIZ"
        DailyBeatType.ADAPTIVE_PRODUCTION -> "WRITING"
        DailyBeatType.BLIND_LISTENING_SCENE -> "LISTENING_COMPREHENSION"
        DailyBeatType.SPONTANEOUS_SPEAKING -> "SPONTANEOUS_SPEAKING"
        DailyBeatType.NATIVE_MEDIA_IMMERSION -> "LISTENING_COMPREHENSION"
        DailyBeatType.SRS_VOCAB_BURST -> "VOCABULARY_RECALL"
        DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT -> "QUIZ"
        DailyBeatType.LIVE_TACTICAL_TRANSFER -> "WEEKLY_TRANSFER"
        DailyBeatType.DELAYED_TRANSFER -> "DELAYED_TRANSFER"
        DailyBeatType.NATIVE_SPEED_ECHO -> "NATIVE_SPEED_ECHO"
    }

    fun predictionRecord(
        decisionId: String,
        beatType: DailyBeatType,
        predictedEvPerMinute: Float,
        predictedAt: Long,
        controllerVersion: String
    ): ControllerDecisionRecordEntity = ControllerDecisionRecordEntity(
        decisionId = decisionId,
        decisionType = DECISION_TYPE,
        selectedAction = beatType.name,
        rationale = "Predicted ${predictedEvPerMinute.round2()} EV/min for ${beatType.name}",
        evidenceObservationIdsJson = "[]",
        controllerVersion = controllerVersion,
        createdAt = predictedAt,
        confidence = 1.0f,
        metadataJson = JSONObject().apply {
            put("version", METADATA_VERSION)
            put("beatType", beatType.name)
            put("predictedEvPerMinute", predictedEvPerMinute.toDouble())
            put("taskType", taskTypeForBeat(beatType))
        }.toString()
    )

    fun parsePredictions(records: List<ControllerDecisionRecordEntity>): List<Prediction> =
        records.mapNotNull { record ->
            if (record.decisionType != DECISION_TYPE) return@mapNotNull null
            val metadata = runCatching { JSONObject(record.metadataJson) }.getOrNull() ?: return@mapNotNull null
            val beatType = metadata.optString("beatType", record.selectedAction)
            val evpm = metadata.optDouble("predictedEvPerMinute", Double.NaN)
            if (!evpm.isFinite() || evpm <= 0.0) return@mapNotNull null
            Prediction(
                beatType = beatType,
                predictedEvPerMinute = evpm.toFloat(),
                predictedAt = record.createdAt
            )
        }

    /**
     * Pairs each prediction with the mean score of valid scored observations of its task
     * type recorded after the prediction (inside [OUTCOME_WINDOW_MS]) and turns the
     * realized-vs-expected ratio into a bounded, shrink-toward-1 multiplier per beat type.
     */
    /**
     * D-09/D-10 (29 Nov 2026): pairs each prediction with ONE outcome — the
     * nearest scored outcome of its task type recorded after the prediction
     * (inside [OUTCOME_WINDOW_MS]) — and uses each outcome at most once.
     * Predictions are processed in `predictedAt` order for determinism. The
     * old code averaged ALL outcomes in the window per prediction, so one
     * outcome was counted once per overlapping prediction, `paired` counted
     * predictions rather than distinct outcomes, and the V2 CI gate could pass
     * on a single outcome (sd = 0 over identical ratios). A score of 0 is a
     * legitimate outcome (D-09), not missing data.
     */
    fun pairPredictionsWithOutcomes(
        predictions: List<Prediction>,
        outcomes: List<ScoredOutcome>
    ): List<Pair<Prediction, ScoredOutcome>> {
        val scored = outcomes.filter { it.scorePercent in 0..100 }
        val used = HashSet<Int>()
        val pairs = ArrayList<Pair<Prediction, ScoredOutcome>>()
        for (prediction in predictions.sortedBy { it.predictedAt }) {
            val taskType = taskTypeForBeatOrNull(prediction.beatType) ?: continue
            val windowEnd = prediction.predictedAt + OUTCOME_WINDOW_MS
            val nearest = scored.withIndex()
                .filter { (index, outcome) ->
                    index !in used &&
                        outcome.taskType == taskType &&
                        outcome.createdAt >= prediction.predictedAt &&
                        outcome.createdAt <= windowEnd
                }
                .minByOrNull { (_, outcome) -> outcome.createdAt }
                ?: continue
            used.add(nearest.index)
            pairs.add(prediction to nearest.value)
        }
        return pairs
    }

    fun calibrate(
        predictions: List<Prediction>,
        outcomes: List<ScoredOutcome>
    ): Calibration {
        if (predictions.isEmpty() || outcomes.isEmpty()) {
            return Calibration(multipliersByBeatType = emptyMap(), pairedSampleCount = 0)
        }
        val ratiosByBeatType = HashMap<String, MutableList<Float>>()
        for ((prediction, outcome) in pairPredictionsWithOutcomes(predictions, outcomes)) {
            val ratio = outcome.scorePercent / EXPECTED_SCORE_ANCHOR
            ratiosByBeatType.getOrPut(prediction.beatType) { mutableListOf() }.add(ratio)
        }
        val multipliers = ratiosByBeatType.mapValues { (_, ratios) ->
            val meanRatio = ratios.average().toFloat()
            val weight = ratios.size / (ratios.size + SHRINKAGE_K)
            val raw = 1f + weight * (meanRatio - 1f)
            raw.coerceIn(MIN_MULTIPLIER, MAX_MULTIPLIER)
        }.filterKeys { ratiosByBeatType.getValue(it).size >= MIN_PAIRED_SAMPLES }
        val paired = ratiosByBeatType.values.sumOf { it.size }
        return Calibration(multipliersByBeatType = multipliers, pairedSampleCount = paired)
    }

    /** EVPM of a beat after calibration; uncalibrated beat types pass through unchanged. */
    fun calibratedEvpm(
        predictedEvPerMinute: Float,
        beatTypeName: String,
        multipliersByBeatType: Map<String, Float>
    ): Float {
        val multiplier = multipliersByBeatType[beatTypeName] ?: return predictedEvPerMinute
        return (predictedEvPerMinute * multiplier).coerceAtLeast(0f)
    }

    fun taskTypeForBeatOrNullPublic(beatTypeName: String): String? =
        DailyBeatType.entries.firstOrNull { it.name == beatTypeName }?.let { taskTypeForBeat(it) }

    private fun taskTypeForBeatOrNull(beatTypeName: String): String? = taskTypeForBeatOrNullPublic(beatTypeName)

    private fun Float.round2(): Float = (this * 100f).let { kotlin.math.round(it) } / 100f
}
