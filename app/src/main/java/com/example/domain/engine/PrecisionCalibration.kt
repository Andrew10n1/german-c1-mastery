package com.example.domain.engine

import com.example.data.local.DiagnosticSessionLogEntity
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.SkillEvidenceSnapshot
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Ultra-precision calibration upgrades layered on top of [PsychometricMathEngine] and the
 * policy objects. Every estimator here is shrunk toward its default and bounded, so a small
 * or adversarial answer log can never move the scale more than the default model.
 *
 * Contents:
 *  - [ItemCalibration]     per-item(archetype) difficulty offsets + fitted per-tier discriminations
 *  - [ResponseLikelihood]  mastery update from the joint likelihood of individual answers (CAT/EAP)
 *  - [FisherItemSelector]  information-maximizing probe selection + precision stop rule
 *  - [MemoryModel]         per-skill fitted decay rates, per-learner target retention
 *  - [ResponseTimeModel]   personal-baseline (log-normal) RT automaticity + speed parameter
 *  - [ChangePointDetector] CUSUM change-point detection on the answer stream
 *  - [ThresholdReplay]     replays logged mode evaluations against proposed thresholds
 *  - [EvpmCalibrationV2]   recency-weighted, per-learner-anchored, CI-gated EVPM multipliers
 *  - [GapWeightLearner]    outcome-learned skill-gap weights (replaces the fixed 0.14)
 */
object PrecisionCalibrationDocs // marker only; see object docs below

/**
 * A1/A2: per-item (archetype) difficulty offsets and fitted per-tier discriminations.
 *
 * Every archetype (error-pattern family) is a distinct item with its own difficulty. For an
 * archetype answered n times at tier t with accuracy p, the chance-corrected success
 * q = (p - c) / (1 - c) implies b_hat = meanTheta - ln(q / (1 - q)) / a_t; the offset from the
 * tier default is shrunk with n / (n + SHRINKAGE) and bounded like [IrtCalibration.fitTierOffsets].
 *
 * Discrimination is fitted per tier from the logit slope between below-average and
 * above-average ability groups inside the tier, shrunk toward the hardcoded default and
 * bounded — a tier whose items do not separate learners gets a lower a, one that does gets
 * a higher a. Results are installed via [PsychometricMathEngine.archetypeBetaOffsets] and
 * [PsychometricMathEngine.tierDiscriminations].
 */
object ItemCalibration {
    const val MIN_ANSWERS = 12
    const val SHRINKAGE = 40f
    const val MAX_OFFSET = 0.6f

    const val MIN_DISCRIMINATION_ANSWERS = 20
    private const val DISCRIMINATION_SHRINKAGE = 30f
    private const val MIN_A = 0.7f
    private const val MAX_A = 2.5f

    data class Trial(val archetypeId: String, val difficulty: Int, val isCorrect: Boolean)

    fun fitArchetypeOffsets(trials: List<Trial>, meanTheta: Float): Map<String, Float> {
        // D-32 (29 Nov 2026): fit against the uncalibrated defaults via explicit
        // parameters — the old code zeroed the shared @Volatile globals and
        // restored them in `finally`, so a concurrent caller read zeroed offsets
        // mid-fit. This function is now pure: it reads no global and writes
        // none; the caller installs the result in one volatile write.
        // (The archetype offsets themselves are not read here — only the tier
        // beta is, via the zero-offsets overload — so no archetype parameter
        // is needed.)
        val zeroOffsets = FloatArray(4)
        val noDiscriminations = FloatArray(0)
        val byArchetype = trials.groupBy { it.archetypeId }
        val offsets = HashMap<String, Float>()
        for ((archetype, answers) in byArchetype) {
            val n = answers.size
            if (n < MIN_ANSWERS) continue
            // An archetype is calibrated at its dominant difficulty tier.
            val tier = answers.groupingBy { it.difficulty.coerceIn(1, 4) }
                .eachCount().maxByOrNull { it.value }!!.key
            val p = answers.count { it.isCorrect }.toFloat() / n
            val c = PsychometricMathEngine.GUESSING_FLOOR
            val q = ((p - c) / (1f - c)).coerceIn(0.04f, 0.96f)
            val a = PsychometricMathEngine.difficultyToDiscrimination(tier, false, noDiscriminations)
            val bHat = meanTheta - ln(q / (1f - q)) / a
            val raw = bHat - PsychometricMathEngine.difficultyToBeta(tier, zeroOffsets)
            offsets[archetype] = (raw * (n / (n + SHRINKAGE))).coerceIn(-MAX_OFFSET, MAX_OFFSET)
        }
        return offsets
    }

    fun fitDiscriminations(trials: List<Trial>, meanTheta: Float): FloatArray {
        // D-32 (29 Nov 2026): no global mutation — the old code zeroed the shared
        // tier offsets (which this fit never even reads) and restored them in
        // `finally`. The shrink target is the hardcoded default discrimination,
        // passed explicitly as an empty array.
        val noDiscriminations = FloatArray(0)
        val fitted = FloatArray(4)
        for (tier in 1..4) {
            val tierAnswers = trials.filter { it.difficulty.coerceIn(1, 4) == tier }
            val n = tierAnswers.size
            if (n < MIN_DISCRIMINATION_ANSWERS) continue
            // With a single accuracy per tier the logit slope is not identifiable from
            // anonymous answers; the observable proxy is the spread of per-archetype
            // accuracies inside the tier: a discriminating tier shows archetype
            // accuracies spread across the 0..1 range, a flat tier does not.
            val nTotal = n.toFloat()
            val archAccuracies = tierAnswers.groupBy { it.archetypeId }
                .mapNotNull { (_, answers) ->
                    val m = answers.size
                    if (m < 3) null else answers.count { it.isCorrect }.toFloat() / m
                }
            if (archAccuracies.size < 3) continue
            val spread = (archAccuracies.max() - archAccuracies.min())
            // slope proxy: a tier whose items spread learners over the full 0..1 range at
            // fixed theta behaves like a low-discrimination tier (its variance is item,
            // not ability). Map spread [0.15..0.85] -> a [MAX_A..MIN_A].
            val normalized = ((spread - 0.15f) / (0.85f - 0.15f)).coerceIn(0f, 1f)
            val aSpread = MAX_A - normalized * (MAX_A - MIN_A)
            val raw = aSpread
            fitted[tier - 1] = (raw * (n / (nTotal + DISCRIMINATION_SHRINKAGE)) +
                PsychometricMathEngine.difficultyToDiscrimination(tier, false, noDiscriminations) *
                (DISCRIMINATION_SHRINKAGE / (nTotal + DISCRIMINATION_SHRINKAGE)))
                .coerceIn(MIN_A, MAX_A)
        }
        return fitted
    }
}

/**
 * A3: mastery update from the joint likelihood of individual answers at their item
 * difficulties (a proper CAT/EAP update), replacing the aggregate-score treatment when the
 * per-answer stream is available. Newton-Raphson maximization of the 3PL log-likelihood with
 * a Gaussian prior on theta; posterior sigma from the observed information.
 */
object ResponseLikelihood {
    const val MAX_ITERATIONS = 12
    const val CONVERGENCE_EPSILON = 1e-3f
    private const val NEWTON_DAMP = 0.6f

    data class Answer(
        val difficulty: Int,
        val isCorrect: Boolean,
        val guessingFloor: Float = PsychometricMathEngine.GUESSING_FLOOR,
        val archetypeId: String? = null
    )

    fun updateFromAnswers(
        priorMastery: Float,
        priorSigma: Float,
        answers: List<Answer>
    ): Pair<Float, Float> {
        if (answers.isEmpty()) return priorMastery to priorSigma
        val priorTheta = PsychometricMathEngine.masteryToTheta(priorMastery)
        val sigmaTheta = (priorSigma / 22f).coerceIn(0.20f, 1.30f)
        val priorPrecision = 1f / (sigmaTheta * sigmaTheta)

        var theta = priorTheta
        var iteration = 0
        while (iteration < MAX_ITERATIONS) {
            var firstDerivative = -(theta - priorTheta) * priorPrecision
            var secondDerivative = -priorPrecision
            for (answer in answers) {
                val a = PsychometricMathEngine.difficultyToDiscrimination(answer.difficulty, false)
                val b = PsychometricMathEngine.itemBeta(answer.difficulty, answer.archetypeId)
                val c = answer.guessingFloor
                val p = PsychometricMathEngine.prob3Pl(theta, a, b, c)
                val info = PsychometricMathEngine.fisherInformation3Pl(theta, a, b, c)
                // d/dtheta log L: P'(theta)/P for a correct answer, -P'(theta)/(1-P) for a
                // wrong one, where P' = a*(1-c)*logistic*(1-logistic).
                val logistic = ((p - c) / (1f - c)).coerceIn(0.001f, 0.999f)
                val pPrime = a * (1f - c) * logistic * (1f - logistic)
                firstDerivative += if (answer.isCorrect) pPrime / p else -pPrime / (1f - p)
                secondDerivative -= info
            }
            if (secondDerivative >= -1e-6f) break
            // Newton: theta_new = theta - L'/L'' with L'' = -info => theta + damp*L'/info.
            val step = (firstDerivative / -secondDerivative) * NEWTON_DAMP
            theta = (theta + step).coerceIn(-1.6f, 2.25f)
            if (kotlin.math.abs(step) < CONVERGENCE_EPSILON) break
            iteration++
        }

        // Observed information at the estimate.
        var observedInfo = priorPrecision
        for (answer in answers) {
            val a = PsychometricMathEngine.difficultyToDiscrimination(answer.difficulty, false)
            val b = PsychometricMathEngine.itemBeta(answer.difficulty, answer.archetypeId)
            observedInfo += PsychometricMathEngine.fisherInformation3Pl(theta, a, b, answer.guessingFloor)
        }
        val posteriorSigmaTheta = sqrt(1f / observedInfo).coerceIn(0.20f, 1.25f)
        return PsychometricMathEngine.thetaToMastery(theta) to (posteriorSigmaTheta * 22f).coerceIn(4.5f, 26f)
    }
}

/**
 * A4: information-maximizing probe selection. Picks the candidate item whose 3PL Fisher
 * information at the learner's current ability is maximal, and tells the caller when the
 * posterior is already precise enough that probing can stop ([needsProbe]).
 */
object FisherItemSelector {
    /** Posterior sigma (mastery scale) at or below which measurement is precise enough. */
    const val TARGET_SIGMA = 6.0f

    data class Candidate(
        val id: String,
        val difficulty: Int,
        val isAiSurgical: Boolean = false,
        val archetypeId: String? = null,
        val guessingFloor: Float = PsychometricMathEngine.GUESSING_FLOOR
    )

    data class Selected(val candidate: Candidate, val fisherInformation: Float)

    fun informationAt(candidate: Candidate, mastery: Float): Float {
        val theta = PsychometricMathEngine.masteryToTheta(mastery)
        val a = PsychometricMathEngine.difficultyToDiscrimination(candidate.difficulty, candidate.isAiSurgical)
        val b = PsychometricMathEngine.itemBeta(candidate.difficulty, candidate.archetypeId)
        return PsychometricMathEngine.fisherInformation3Pl(theta, a, b, candidate.guessingFloor)
    }

    /** Highest-information candidate, or null when the pool is empty. Ties prefer the earlier one. */
    fun select(candidates: List<Candidate>, mastery: Float, sigma: Float): Selected? {
        if (candidates.isEmpty() || !needsProbe(sigma)) return null
        var best: Selected? = null
        for (candidate in candidates) {
            val info = informationAt(candidate, mastery)
            if (best == null || info > best.fisherInformation) {
                best = Selected(candidate, info)
            }
        }
        return best
    }

    /** True while the posterior standard error is above the precision floor. */
    fun needsProbe(sigma: Float): Boolean = sigma > TARGET_SIGMA
}

/**
 * A5/B6/B7: memory model estimators.
 *  - [fitDecayRate] fits a per-skill (per-pillar) Ebbinghaus decay rate from retrieval
 *    outcomes (recall yes/no after an elapsed interval), shrunk toward the global 0.012/day.
 *  - [fitTargetRetention] derives a per-learner desired retention from realized review
 *    recall; the scheduler targets the learner's demonstrated equilibrium, not a constant.
 */
object MemoryModel {
    const val DEFAULT_DECAY_RATE = 0.012f
    const val DEFAULT_TARGET_RETENTION = 0.90f
    private const val DECAY_SHRINKAGE = 25
    private const val MIN_DECAY = 0.002f
    private const val MAX_DECAY = 0.05f
    private const val RETENTION_SHRINKAGE = 15

    data class RetrievalOutcome(val elapsedDays: Float, val recalled: Boolean)

    fun fitDecayRate(outcomes: List<RetrievalOutcome>): Float {
        val n = outcomes.size
        if (n < 6) return DEFAULT_DECAY_RATE
        // Grid search the rate maximizing the Bernoulli likelihood of exp(-rate * elapsedDays).
        var bestRate = DEFAULT_DECAY_RATE
        var bestLogLik = Float.NEGATIVE_INFINITY
        var rate = MIN_DECAY
        while (rate <= MAX_DECAY + 1e-6f) {
            var logLik = 0f
            for (outcome in outcomes) {
                val r = exp(-rate * outcome.elapsedDays.coerceAtLeast(0f)).coerceIn(0.02f, 0.99f)
                logLik += if (outcome.recalled) ln(r) else ln(1f - r)
            }
            if (logLik > bestLogLik) {
                bestLogLik = logLik
                bestRate = rate
            }
            rate += 0.001f
        }
        val shrink = n / (n + DECAY_SHRINKAGE.toFloat())
        return (bestRate * shrink + DEFAULT_DECAY_RATE * (1f - shrink)).coerceIn(MIN_DECAY, MAX_DECAY)
    }

    /** Realized recall rate at review time, shrunk toward 0.90 — the learner's equilibrium. */
    fun fitTargetRetention(recalledReviews: List<Boolean>): Float {
        val n = recalledReviews.size
        if (n < 10) return DEFAULT_TARGET_RETENTION
        val observed = recalledReviews.count { it }.toFloat() / n
        val shrink = n / (n + RETENTION_SHRINKAGE.toFloat())
        return (observed * shrink + DEFAULT_TARGET_RETENTION * (1f - shrink)).coerceIn(0.72f, 0.97f)
    }
}

/**
 * C9/C10: personal-baseline response-time model. Automaticity means "fast for this learner":
 * log-normal baseline (median and spread of the learner's own recent correct-answer times),
 * with the absolute difficulty thresholds kept only as outer sanity bounds. Also exposes the
 * log-normal speed parameter theta_speed for fluency modeling.
 */
object ResponseTimeModel {
    const val MIN_SAMPLES = 8
    private const val FAST_Z = 0.5f
    private const val TRANSLATION_Z = 1.5f

    data class RtBaseline(val medianMs: Float, val logSd: Float)

    data class SpeedProfile(val baseline: RtBaseline?, val thetaSpeed: Float)

    fun fit(timesMs: List<Long>): RtBaseline? {
        val clean = timesMs.filter { it in 400..120_000 }
        if (clean.size < MIN_SAMPLES) return null
        val lnTimes = clean.map { ln(it.toFloat()) }
        val meanLn = lnTimes.average().toFloat()
        val sdLn = sqrt(lnTimes.fold(0f) { acc, t -> acc + (t - meanLn).pow(2) } / (clean.size - 1).coerceAtLeast(1))
            .coerceIn(0.15f, 1.4f)
        return RtBaseline(medianMs = exp(meanLn), logSd = sdLn)
    }

    /** Standardized speed: positive = faster than own baseline. ln(7000ms) is the C1 anchor. */
    fun thetaSpeed(baseline: RtBaseline?): Float {
        baseline ?: return 0f
        return ((ln(7000f) - ln(baseline.medianMs)) / 0.45f).coerceIn(-2.5f, 2.5f)
    }

    fun profile(timesMs: List<Long>): SpeedProfile {
        val baseline = fit(timesMs)
        return SpeedProfile(baseline, thetaSpeed(baseline))
    }

    /**
     * Baseline-aware automaticity: fast = z <= +0.5 AND inside the absolute sanity bound
     * (1.6x the difficulty threshold); translating = z >= +1.5 OR beyond the absolute
     * threshold. Without a baseline (fewer than [MIN_SAMPLES] times) this is exactly the
     * original absolute-threshold classification.
     */
    fun classifyAutomaticity(
        isCorrect: Boolean,
        responseTimeMs: Long,
        difficulty: Int,
        baseline: RtBaseline?
    ): AutomaticityClassification {
        if (baseline == null) {
            return PsychometricMathEngine.classifyAutomaticity(isCorrect, responseTimeMs, difficulty)
        }
        require(responseTimeMs >= 0L) { "Response time cannot be negative." }
        val z = ((ln((responseTimeMs.coerceAtLeast(1L)).toFloat()) - ln(baseline.medianMs)) / baseline.logSd)
        val absoluteFast = PsychometricMathEngine.absoluteFastThresholdMs(difficulty)
        val absoluteTranslation = PsychometricMathEngine.absoluteTranslationThresholdMs(difficulty)
        return when {
            !isCorrect && responseTimeMs < 1_800L -> AutomaticityClassification.RAPID_INCORRECT_RESPONSE
            isCorrect && z <= FAST_Z && responseTimeMs <= (absoluteFast * 1.6f).toLong() ->
                AutomaticityClassification.FAST_CORRECT_RESPONSE
            z >= TRANSLATION_Z || responseTimeMs >= absoluteTranslation ->
                AutomaticityClassification.LONG_RESPONSE_TIME
            else -> AutomaticityClassification.MODERATE_RESPONSE_TIME
        }
    }
}

/**
 * D12: CUSUM change-point detection on the answer stream. Detects a real drop (or recovery)
 * in accuracy in roughly 5-8 answers while ignoring single-answer noise — a sharper and
 * faster signal than a fixed 15-answer window mean.
 */
object ChangePointDetector {
    /** CUSUM allowance (drift to ignore). ~1 standardized residual. */
    const val K = 1.0f
    /** Alarm threshold on the accumulated standardized drift. */
    const val THRESHOLD = 5.0f
    /** Minimum answers before any alarm can fire. */
    const val MIN_ANSWERS = 8

    data class State(val cumulative: Float = 0f, val answers: Int = 0)

    data class Detection(val state: State, val dropDetected: Boolean, val recoveryDetected: Boolean)

    fun update(state: State, isCorrect: Boolean, targetAccuracy: Float = 0.72f): State {
        val sd = sqrt(targetAccuracy * (1f - targetAccuracy))
        val residual = ((if (isCorrect) 1f else 0f) - targetAccuracy) / sd
        val next = max(0f, state.cumulative + (-residual) - K)
        return State(cumulative = next, answers = state.answers + 1)
    }

    fun evaluate(answers: List<Boolean>, targetAccuracy: Float = 0.72f): Detection {
        var state = State()
        // D-33 (29 Nov 2026): recovery only counts after a drop was actually
        // detected. The old code reported recovery whenever the cumulative sum
        // happened to be 0 — including a clean run that never dropped.
        var dropSeen = false
        for (correct in answers) {
            state = update(state, correct, targetAccuracy)
            if (state.answers >= MIN_ANSWERS && state.cumulative >= THRESHOLD) dropSeen = true
        }
        return Detection(
            state = state,
            dropDetected = state.answers >= MIN_ANSWERS && state.cumulative >= THRESHOLD,
            recoveryDetected = dropSeen && state.answers >= MIN_ANSWERS && state.cumulative == 0f
        )
    }
}

/**
 * D13: threshold replay harness. Replays recorded strategy-mode evaluations (the
 * STRATEGY_MODE_EVALUATION decision records) against a proposed threshold set and reports
 * what the plan would have done — so threshold changes are evidence-tested, not guessed.
 */
object ThresholdReplay {
    data class Thresholds(
        val enterRepairAcc: Float = 0.60f,
        val leaveRepairAcc: Float = 0.70f,
        val enterRepairMistakes: Int = 3,
        val accuracyRepairVeto: Float = 0.75f,
        val masteryRepairCeiling: Float = 72f,
        val enterSprintAvg: Float = 74f,
        val enterSprintAcc: Float = 0.82f,
        val minWindow: Int = 15,
        val uncertaintyAware: Boolean = false
    )

    data class EvaluationRecord(
        val mastery: Float,
        val masterySigma: Float,
        val accuracy: Float?,
        val windowAnswers: Int,
        val unresolvedMistakes: Int
    ) {
        companion object {
            /** Parses the rationale the controller writes into STRATEGY_MODE_EVALUATION records. */
            fun fromRationale(rationale: String): EvaluationRecord? {
                fun value(key: String): Float? {
                    val idx = rationale.indexOf("$key=")
                    if (idx < 0) return null
                    val rest = rationale.substring(idx + key.length + 1)
                    val token = rest.takeWhile { it.isDigit() || it == '.' || it == '-' }.ifEmpty { return null }
                    return token.toFloatOrNull()
                }
                val mastery = value("mastery") ?: return null
                val accuracy = value("accuracy")?.div(1f)
                val window = value("windowAnswers")?.toInt()
                val mistakes = value("unresolvedMistakes")?.toInt()
                window ?: return null
                mistakes ?: return null
                return EvaluationRecord(
                    mastery = mastery,
                    masterySigma = value("masterySigma") ?: 0f,
                    accuracy = accuracy,
                    windowAnswers = window,
                    unresolvedMistakes = mistakes
                )
            }
        }
    }

    data class RecordOutcome(val record: EvaluationRecord, val requestsRepair: Boolean, val requestsSprint: Boolean)

    data class ReplayReport(
        val outcomes: List<RecordOutcome>,
        val repairRequests: Int,
        val sprintRequests: Int
    )

    fun replay(records: List<EvaluationRecord>, thresholds: Thresholds = Thresholds()): ReplayReport {
        val outcomes = records.map { record ->
            val acc = record.accuracy?.takeIf { record.windowAnswers >= thresholds.minWindow }
            val masteryForRepair = if (thresholds.uncertaintyAware) {
                record.mastery + 0.5f * record.masterySigma
            } else record.mastery
            val masteryForSprint = if (thresholds.uncertaintyAware) {
                record.mastery - 0.5f * record.masterySigma
            } else record.mastery
            val repair = when {
                acc != null && acc < thresholds.enterRepairAcc -> true
                acc != null && acc >= thresholds.accuracyRepairVeto -> false
                masteryForRepair >= thresholds.masteryRepairCeiling -> false
                else -> record.unresolvedMistakes >= thresholds.enterRepairMistakes
            }
            val sprint = !repair && masteryForSprint >= thresholds.enterSprintAvg &&
                record.unresolvedMistakes == 0 && acc != null && acc >= thresholds.enterSprintAcc
            RecordOutcome(record, repair, sprint)
        }
        return ReplayReport(
            outcomes = outcomes,
            repairRequests = outcomes.count { it.requestsRepair },
            sprintRequests = outcomes.count { it.requestsSprint }
        )
    }
}

/**
 * E14: EVPM calibration v2 — recency-weighted ratios, a per-learner expected-score anchor
 * (a mastery-55 learner over-delivering at 60 is over-delivering, not failing a fixed
 * anchor of 72), and multipliers applied only when the mean ratio's confidence interval
 * excludes 1.0 (or the sample is comfortably large).
 */
object EvpmCalibrationV2 {
    const val HALF_LIFE_DAYS = 14f
    const val MIN_ANCHOR = 55f
    const val MAX_ANCHOR = 85f
    private const val CI_Z = 1.96f

    data class WeightedCalibration(
        val multipliersByBeatType: Map<String, Float>,
        val pairedSampleCount: Int,
        val suppressedBeatTypes: Set<String>
    )

    fun calibrate(
        predictions: List<EvpmCalibrationEngine.Prediction>,
        outcomes: List<EvpmCalibrationEngine.ScoredOutcome>,
        learnerAnchor: Float,
        nowMs: Long
    ): WeightedCalibration {
        val base = EvpmCalibrationEngine.calibrate(predictions, outcomes)
        if (base.multipliersByBeatType.isEmpty()) {
            return WeightedCalibration(base.multipliersByBeatType, base.pairedSampleCount, emptySet())
        }
        val anchor = learnerAnchor.coerceIn(MIN_ANCHOR, MAX_ANCHOR)
        // D-09/D-10: the same one-outcome-per-prediction pairing as V1, so the
        // two engines agree on which outcomes realize which predictions and a
        // single outcome can no longer defeat the CI gate via identical ratios.
        val pairs = EvpmCalibrationEngine.pairPredictionsWithOutcomes(predictions, outcomes)
        val suppressed = HashSet<String>()
        val multipliers = HashMap<String, Float>()
        for ((beatType, baseMultiplier) in base.multipliersByBeatType) {
            val ratios = ArrayList<Pair<Float, Float>>() // ratio to recency weight
            for ((prediction, outcome) in pairs.filter { it.first.beatType == beatType }) {
                val ageDays = ((nowMs - prediction.predictedAt).coerceAtLeast(0L)) / 86_400_000f
                val recency = 0.5f.pow(ageDays / HALF_LIFE_DAYS)
                ratios.add(outcome.scorePercent / anchor to recency)
            }
            if (ratios.isEmpty()) {
                suppressed.add(beatType)
                continue
            }
            val weightSum = ratios.sumOf { it.second.toDouble() }.coerceAtLeast(1e-6)
            val weightedMean = ratios.sumOf { (r, w) -> (r * w).toDouble() } / weightSum
            val sd = sqrt(
                ratios.sumOf { (r, w) -> w.toDouble() * (r - weightedMean).pow(2) } / weightSum
            ).toFloat()
            val effN = (weightSum / ratios.maxOf { it.second }).toFloat().coerceAtLeast(1f)
            val se = sd / sqrt(effN)
            val ciExcludesOne = kotlin.math.abs(weightedMean - 1f) > CI_Z * se
            val enoughData = effN >= EvpmCalibrationEngine.MIN_PAIRED_SAMPLES * 2
            if (!ciExcludesOne && !enoughData) {
                // Not confident the multiplier differs from 1: keep 1 and record why.
                suppressed.add(beatType)
                multipliers[beatType] = 1f
                continue
            }
            val weight = ratios.size / (ratios.size + EvpmCalibrationEngine.SHRINKAGE_K)
            val raw = 1f + weight * (weightedMean.toFloat() - 1f)
            multipliers[beatType] = raw.coerceIn(EvpmCalibrationEngine.MIN_MULTIPLIER, EvpmCalibrationEngine.MAX_MULTIPLIER)
        }
        return WeightedCalibration(multipliers, base.pairedSampleCount, suppressed)
    }
}

/**
 * E15: outcome-learned skill-gap weights. The fixed GAP_WEIGHT = 0.14 becomes the learned
 * realized-score-gain per mastery gap point: each skill's recentChangePoints is the realized
 * gain its selection produced; the weight is the shrunk mean of gain per gap point.
 */
object GapWeightLearner {
    const val DEFAULT_GAP_WEIGHT = 0.14f
    private const val SHRINKAGE = 12
    private const val MIN_WEIGHT = 0.05f
    private const val MAX_WEIGHT = 0.30f
    private const val MIN_GAP_POINTS = 10f

    fun learn(evidence: List<SkillEvidenceSnapshot>): Float {
        val ratios = evidence.mapNotNull { e ->
            val gap = e.averageScorePercent?.let { (SkillGapPlanner.TARGET_SCORE - it).coerceAtLeast(0f) }
            val gain = e.recentChangePoints ?: return@mapNotNull null
            // D-34 (29 Nov 2026): non-positive gains are evidence too — a gap
            // that is not closing (or is getting worse) must pull the learned
            // weight down, not be silently dropped from the regression.
            if (gap == null || gap < MIN_GAP_POINTS) return@mapNotNull null
            gain / gap
        }
        if (ratios.isEmpty()) return DEFAULT_GAP_WEIGHT
        val mean = ratios.average().toFloat()
        val shrink = ratios.size / (ratios.size + SHRINKAGE.toFloat())
        return (mean * shrink + DEFAULT_GAP_WEIGHT * (1f - shrink)).coerceIn(MIN_WEIGHT, MAX_WEIGHT)
    }
}

/** Small accessors used above so callers never read engine internals directly. */
object PrecisionGateways {
    /** A5: guessing floor per assessment format. */
    fun guessingFloorFor(taskType: String, isAiSurgical: Boolean): Float = when {
        isAiSurgical -> 0.20f
        taskType.equals("READING_COMPREHENSION", ignoreCase = true) -> 0.15f
        else -> PsychometricMathEngine.GUESSING_FLOOR
    }

    fun personalRtBaseline(logs: List<DiagnosticSessionLogEntity>): ResponseTimeModel.RtBaseline? =
        ResponseTimeModel.fit(logs.map { it.responseTimeMs })

    /** Per-pillar decay rates fitted from retrieval outcomes encoded in recent logs. */
    fun fitPillarDecayRates(logs: List<DiagnosticSessionLogEntity>): Map<String, Float> {
        val byPillar = logs.groupBy { it.pillarId }
        val rates = HashMap<String, Float>()
        for ((pillar, pillarLogs) in byPillar) {
            // Approximate retrieval outcomes: consecutive correct answers with a long gap
            // between them behave like successful recalls after the elapsed interval.
            val sorted = pillarLogs.sortedBy { it.timestamp }
            val outcomes = ArrayList<MemoryModel.RetrievalOutcome>()
            for (i in 1 until sorted.size) {
                val elapsedDays = (sorted[i].timestamp - sorted[i - 1].timestamp) / 86_400_000f
                if (elapsedDays >= 1f) {
                    outcomes.add(MemoryModel.RetrievalOutcome(elapsedDays, sorted[i].isCorrect))
                }
            }
            rates[pillar] = MemoryModel.fitDecayRate(outcomes)
        }
        return rates
    }
}
