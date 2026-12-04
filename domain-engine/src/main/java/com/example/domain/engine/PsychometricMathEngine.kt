package com.example.domain.engine

import com.example.data.local.DiagnosticSessionLogEntity
import com.example.data.local.SrsCardStateEntity
import com.example.domain.model.CognitiveLoadLevel
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class AutomaticityClassification(val labelDe: String) {
    FAST_CORRECT_RESPONSE("Schnelle korrekte Antwort (RT-Hinweis)"),
    MODERATE_RESPONSE_TIME("Mittlere Antwortzeit"),
    LONG_RESPONSE_TIME("Lange Antwortzeit (mögliche Übersetzung)"),
    RAPID_INCORRECT_RESPONSE("Sehr schnelle falsche Antwort")
}

data class Bayesian3PlPosterior(
    val updatedMastery: Float,
    val updatedSigma: Float,
    val updatedTier: Int,
    val fisherInformation: Float,
    val surpriseResidual: Float,
    val automaticity: AutomaticityClassification,
    /**
     * Speed/hesitation signal decoupled from mastery: +1 fluent (fast correct), 0 moderate,
     * -1 hesitant or impulsive. Drives fluency practice selection; never the mastery estimate.
     */
    val fluencySignal: Int
)

data class CustomSrsNextSchedule(
    val stabilityDays: Float,
    val difficulty: Float,
    val retrievabilityNow: Float,
    val optimalIntervalDays: Float,
    val lapses: Int
)

/**
 * State-of-the-Art Psychometric & Memory Engine:
 * 1. Kalman-Filtered Temporal Decay + 3-Parameter Logistic (3PL) Item Response Theory
 *    coupled with Hierarchical Response-Time (RT-IRT) Automaticity Scoring.
 * 2. Locally parameterized power-law SRS scheduler (not canonical FSRS).
 * 3. Drift-Diffusion Cognitive Load & Translation-Latency Detection.
 */
object PsychometricMathEngine {

    /** Chance level of a 4-option multiple-choice item (all banked quiz items have 4 options). */
    const val GUESSING_FLOOR = 0.25f

    /** Consecutive correct answers at a tier required before difficulty is promoted. */
    const val CHALLENGE_CHECK_STREAK = 3

    /**
     * Per-tier difficulty shifts (tiers 1..4) fitted from the learner's own answer log by
     * [IrtCalibration]. All zero until enough answers exist; set by the controller.
     */
    @Volatile
    var tierBetaOffsets: FloatArray = FloatArray(4)

    /**
     * Per-item (archetype) difficulty offsets fitted by [ItemCalibration]. Empty until enough
     * answers exist; set by the controller. Keyed by archetypeId.
     */
    @Volatile
    var archetypeBetaOffsets: Map<String, Float> = emptyMap()

    /**
     * Per-tier discriminations fitted by [ItemCalibration]. Empty until enough answers exist;
     * when set, [difficultyToDiscrimination] interpolates these instead of the constants.
     */
    @Volatile
    var tierDiscriminations: FloatArray = FloatArray(0)

    /** Per-pillar Ebbinghaus decay rates fitted by [MemoryModel]; empty until fitted. */
    @Volatile
    var pillarDecayRates: Map<String, Float> = emptyMap()

    /** Per-learner target retention fitted by [MemoryModel]; default 0.90 until fitted. */
    @Volatile
    var targetRetention: Float = 0.90f

    /** Beta of an item: tier default plus the archetype's fitted offset (0 when unfitted). */
    fun itemBeta(difficultyTier: Int, archetypeId: String?): Float {
        val base = difficultyToBeta(difficultyTier)
        if (archetypeId == null) return base
        return base + (archetypeBetaOffsets[archetypeId] ?: 0f)
    }

    /** Absolute fast/translation sanity bounds (ms), exposed for the personal-baseline model. */
    fun absoluteFastThresholdMs(difficultyTier: Int): Long = when (difficultyTier.coerceIn(1, 4)) {
        1 -> 4_500L
        2 -> 5_500L
        3 -> 7_000L
        else -> 8_500L
    }

    fun absoluteTranslationThresholdMs(difficultyTier: Int): Long = when (difficultyTier.coerceIn(1, 4)) {
        1 -> 10_000L
        2 -> 12_000L
        3 -> 14_000L
        else -> 16_000L
    }

    private const val CUSTOM_SRS_FACTOR = 19f / 81f
    private const val CUSTOM_SRS_DECAY = -0.5f

    /**
     * Applies Kalman process noise (uncertainty inflation over unpracticed days) and
     * gentle Ebbinghaus drift toward baseline when a pillar sits idle > 3 days.
     *
     * Precision upgrades: the decay rate is the per-pillar fitted rate when
     * [pillarDecayRates] has one ([PillarId]/[pillarId]); a predicted SRS retrievability
     * ([predictedRetrievability], 0..1) replaces the elapsed-time heuristic — a skill the
     * memory model predicts is still retained does not drift, whatever the clock says.
     */
    fun projectTemporalPrior(
        storedMastery: Float,
        storedSigma: Float,
        lastPracticedAtMs: Long,
        nowMs: Long,
        pillarId: String? = null,
        predictedRetrievability: Float? = null
    ): Pair<Float, Float> {
        val elapsedDays = ((nowMs - lastPracticedAtMs).coerceAtLeast(0L) / 86_400_000f).coerceAtMost(30f)
        // Variance inflation: sigma_t = sqrt(sigma_0^2 + q * dt)
        val processVariance = 1.65f * elapsedDays
        val inflatedSigma = sqrt(storedSigma * storedSigma + processVariance).coerceIn(4.5f, 26.5f)

        // Gentle skill decay only after 3 days of zero practice, at the fitted per-pillar
        // rate when available (default 0.012/day).
        val decayDays = (elapsedDays - 3f).coerceAtLeast(0f)
        val decayRate = pillarId?.let { pillarDecayRates[it] } ?: 0.012f
        var retentionFactor = exp(-decayRate * decayDays)
        // A high predicted retrievability (the SRS model expects the skill still recallable)
        // suppresses drift; a low one lets it run at full fitted speed.
        if (predictedRetrievability != null && decayDays > 0f) {
            val r = predictedRetrievability.coerceIn(0f, 1f)
            // retentionFactor' = 1 - (1-rf)*(1-r)*2: at r=1 no drift at all, at r=0.5 the
            // original drift, below that drift is capped at 2x the base rate.
            retentionFactor = (1f - (1f - retentionFactor) * (1f - r) * 2f).coerceIn(0f, 1f)
        }
        val anchor = 48f
        val projectedMastery = (anchor + (storedMastery - anchor) * retentionFactor).coerceIn(15f, 99f)
        return projectedMastery to inflatedSigma
    }

    private fun defaultBeta(tier: Int): Float = when (tier) {
        1 -> -1.15f
        2 -> -0.25f
        3 -> 0.60f
        else -> 1.40f
    }

    fun difficultyToBeta(difficultyTier: Int): Float =
        difficultyToBeta(difficultyTier, tierBetaOffsets)

    /**
     * Beta against explicitly supplied tier offsets (D-32, 29 Nov 2026): the
     * calibration fitters pass a zero array here to fit against the
     * uncalibrated defaults, instead of zeroing the shared global.
     */
    fun difficultyToBeta(difficultyTier: Int, offsets: FloatArray): Float {
        val tier = difficultyTier.coerceIn(1, 4)
        return defaultBeta(tier) + (offsets.getOrNull(tier - 1) ?: 0f)
    }

    fun probabilityAtMastery(mastery: Float, difficultyTier: Int, isAiSurgical: Boolean = false): Float {
        return probabilityAtDifficulty(mastery, difficultyTier.toFloat(), isAiSurgical)
    }

    fun probabilityAtDifficulty(mastery: Float, difficulty: Float, isAiSurgical: Boolean = false): Float {
        val d = difficulty.coerceIn(1f, 4f)
        val lower = d.toInt()
        val upper = (lower + 1).coerceAtMost(4)
        val fraction = d - lower
        val beta = difficultyToBeta(lower) * (1f - fraction) + difficultyToBeta(upper) * fraction
        val discrimination = difficultyToDiscrimination(lower, isAiSurgical) * (1f - fraction) +
            difficultyToDiscrimination(upper, isAiSurgical) * fraction
        return prob3Pl(
            theta = masteryToTheta(mastery),
            a = discrimination,
            b = beta
        )
    }

    fun predictedSuccess(
        mastery: Float,
        sigma: Float,
        difficulty: Int,
        isAiSurgical: Boolean = false
    ): Float {
        val conservativeAbility = (mastery - sigma * 0.65f).coerceIn(15f, 99f)
        return probabilityAtMastery(conservativeAbility, difficulty, isAiSurgical)
    }

    fun selectDifficultyTier(
        mastery: Float,
        sigma: Float,
        currentTier: Int,
        // Probe-burst desirable difficulty (owner-approved teaching fix,
        // 4 Dec 2026, Instinct): aim at the 80-85% success band, not 72%.
        targetSuccessProbability: Float = 0.825f,
        challengeBias: Float = 0f
    ): Int {
        val target = (targetSuccessProbability + challengeBias * 0.06f - (sigma / 100f) * 0.08f)
            .coerceIn(0.55f, 0.85f)
        val candidateCosts = (1..4).associateWith { tier ->
            val probability = predictedSuccess(mastery, sigma, tier)
            kotlin.math.abs(probability - target) + if (tier == currentTier.coerceIn(1, 4)) 0f else 0.035f
        }
        val bestTier = candidateCosts.minByOrNull { it.value }?.key ?: currentTier.coerceIn(1, 4)
        val currentCost = candidateCosts[currentTier.coerceIn(1, 4)] ?: Float.MAX_VALUE
        val bestCost = candidateCosts[bestTier] ?: Float.MAX_VALUE
        // 4 Dec 2026 (Instinct): with the 80-85% probe band the cost gaps compress,
        // so the 0.07 hysteresis alone would strand a learner predicted well above
        // the band ceiling (e.g. 93% success at tier 2) on an too-easy tier forever.
        // Above the ceiling the band itself demands promotion; hysteresis only
        // guards borderline moves inside the band.
        val currentProb = predictedSuccess(mastery, sigma, currentTier.coerceIn(1, 4))
        val aboveBandCeiling = currentProb > 0.85f
        return if (bestTier != currentTier && currentCost - bestCost < 0.07f && !aboveBandCeiling) currentTier.coerceIn(1, 4) else bestTier
    }

    fun updateFromScoredEvidence(
        priorMastery: Float,
        priorSigma: Float,
        scorePercent: Int,
        evidenceReliability: Float
    ): Pair<Float, Float> {
        require(scorePercent in 0..100) { "Score must be in 0..100." }
        require(evidenceReliability in 0.1f..1f) { "Evidence reliability must be in 0.1..1." }
        val measurementSigma = (16f / kotlin.math.sqrt(evidenceReliability)).coerceIn(12f, 40f)
        val priorVariance = priorSigma.coerceIn(4.5f, 26.5f).let { it * it }
        val measurementVariance = measurementSigma * measurementSigma
        val posteriorVariance = 1f / (1f / priorVariance + 1f / measurementVariance)
        val posteriorMean = posteriorVariance *
            (priorMastery / priorVariance + scorePercent / measurementVariance)
        return posteriorMean.coerceIn(15f, 99f) to sqrt(posteriorVariance).coerceIn(4.5f, 26.5f)
    }

    fun difficultyToDiscrimination(difficultyTier: Int, isAiSurgical: Boolean): Float =
        difficultyToDiscrimination(difficultyTier, isAiSurgical, tierDiscriminations)

    /**
     * Discrimination against explicitly supplied fitted values (D-32, 29 Nov
     * 2026): the calibration fitters pass an empty array to force the
     * hardcoded defaults, instead of relying on (or mutating) the shared
     * global. `isAiSurgical` is accepted for signature compatibility; AI
     * items get no extra discrimination — they are unreviewed and must not
     * count as more informative than curated items.
     */
    fun difficultyToDiscrimination(
        difficultyTier: Int,
        isAiSurgical: Boolean,
        discriminations: FloatArray
    ): Float {
        val tier = difficultyTier.coerceIn(1, 4)
        // Fitted per-tier discriminations take precedence. They are fitted per whole tier;
        // fractional difficulties interpolate them in probabilityAtDifficulty.
        if (tier - 1 in discriminations.indices && discriminations[tier - 1] > 0f) {
            return discriminations[tier - 1]
        }
        return when (tier) {
            1 -> 1.15f
            2 -> 1.30f
            3 -> 1.48f
            else -> 1.62f
        }
    }

    fun masteryToTheta(mastery: Float): Float = (mastery - 50f) / 22f

    fun thetaToMastery(theta: Float): Float = (50f + theta * 22f).coerceIn(15f, 99f)

    /**
     * 3PL Item Characteristic Curve: P(X=1 | theta, a, b, c)
     */
    fun prob3Pl(theta: Float, a: Float, b: Float, c: Float = GUESSING_FLOOR): Float {
        val logistic = 1f / (1f + exp(-a * (theta - b)))
        return (c + (1f - c) * logistic).coerceIn(0.02f, 0.995f)
    }

    /**
     * Exact 3PL Fisher Information I(theta) measuring diagnostic precision at ability theta.
     */
    fun fisherInformation3Pl(theta: Float, a: Float, b: Float, c: Float = GUESSING_FLOOR): Float {
        val p = prob3Pl(theta, a, b, c)
        val ratio = ((p - c) / (1f - c)).coerceAtLeast(0f)
        return (a * a * ratio * ratio * ((1f - p) / p)).coerceAtLeast(0.04f)
    }

    fun classifyAutomaticity(isCorrect: Boolean, responseTimeMs: Long, difficulty: Int): AutomaticityClassification {
        require(responseTimeMs >= 0L) { "Response time cannot be negative." }
        val targetFastMs = when (difficulty.coerceIn(1, 4)) {
            1 -> 4_500L
            2 -> 5_500L
            3 -> 7_000L
            else -> 8_500L
        }
        val translationThresholdMs = when (difficulty.coerceIn(1, 4)) {
            1 -> 10_000L
            2 -> 12_000L
            3 -> 14_000L
            else -> 16_000L
        }
        return when {
            !isCorrect && responseTimeMs < 1_800L -> AutomaticityClassification.RAPID_INCORRECT_RESPONSE
            isCorrect && responseTimeMs <= targetFastMs -> AutomaticityClassification.FAST_CORRECT_RESPONSE
            responseTimeMs >= translationThresholdMs -> AutomaticityClassification.LONG_RESPONSE_TIME
            else -> AutomaticityClassification.MODERATE_RESPONSE_TIME
        }
    }

    /**
     * The single tier-movement policy every promotion path must go through:
     *  - Promotion requires [CHALLENGE_CHECK_STREAK] consecutive correct responses (challenge
     *    check) and moves at most one tier — never a multi-tier jump, never on one lucky answer.
     *  - A correct response is never demoted; an incorrect response drops at most one tier
     *    toward the target.
     *  - Response speed never grants or blocks promotion; only correctness, the streak and the
     *    speed-invariant mastery target enter this decision.
     */
    fun gateTierMovement(
        currentTier: Int,
        targetTier: Int,
        recentStreak: Int,
        correctEvidence: Boolean
    ): Int {
        val current = currentTier.coerceIn(1, 4)
        val target = targetTier.coerceIn(1, 4)
        return when {
            target > current ->
                if (correctEvidence && recentStreak >= CHALLENGE_CHECK_STREAK) min(4, current + 1) else current
            target < current && !correctEvidence -> max(1, current - 1)
            else -> current
        }
    }

    /**
     * Computes a full Bayesian 3PL + Response-Time IRT posterior update.
     * Uses response time as a secondary signal; it cannot establish automaticity on its own.
     */
    fun computeBayesian3PlUpdate(
        priorMastery: Float,
        priorSigma: Float,
        currentTier: Int,
        recentStreak: Int,
        itemDifficulty: Int,
        isAiSurgical: Boolean,
        isCorrect: Boolean,
        responseTimeMs: Long,
        guessingFloorC: Float = GUESSING_FLOOR,
        archetypeId: String? = null,
        personalRtBaseline: ResponseTimeModel.RtBaseline? = null
    ): Bayesian3PlPosterior {
        require(responseTimeMs > 0L) { "A scored quiz response requires a measured response time." }
        val theta = masteryToTheta(priorMastery)
        val a = difficultyToDiscrimination(itemDifficulty, isAiSurgical)
        val b = itemBeta(itemDifficulty, archetypeId)
        val p = prob3Pl(theta, a, b, guessingFloorC)
        val info = fisherInformation3Pl(theta, a, b, guessingFloorC)
        val autoClass = ResponseTimeModel.classifyAutomaticity(
            isCorrect, responseTimeMs, itemDifficulty, personalRtBaseline
        )

        // Convert priorSigma (on 0..100 mastery scale) to theta variance
        val sigmaTheta = (priorSigma / 22f).coerceIn(0.20f, 1.30f)
        val priorPrecision = 1f / (sigmaTheta * sigmaTheta)

        // Response time sharpens or softens confidence only. It never changes the mastery
        // point estimate: a slow correct answer is still a correct answer and builds the
        // same accuracy mastery as a fast one. Hesitation is routed to the fluency signal.
        val precisionWeight = when (autoClass) {
            AutomaticityClassification.FAST_CORRECT_RESPONSE -> 1.10f
            AutomaticityClassification.MODERATE_RESPONSE_TIME -> 1.00f
            AutomaticityClassification.LONG_RESPONSE_TIME -> if (isCorrect) 0.92f else 1.00f
            AutomaticityClassification.RAPID_INCORRECT_RESPONSE -> 0.90f
        }

        val posteriorPrecision = priorPrecision + info * precisionWeight
        val posteriorSigmaTheta = sqrt(1f / posteriorPrecision).coerceIn(0.20f, 1.25f)

        // Score gradient of 3PL log-likelihood: d/dtheta log L
        val gradient = if (isCorrect) {
            a * ((p - guessingFloorC) / (p * (1f - guessingFloorC))) * (1f - p)
        } else {
            -a * ((p - guessingFloorC) / (1f - guessingFloorC))
        }

        // Mastery update from correctness only: the point estimate is exactly
        // speed-invariant — divide by the unweighted precision, not the RT-sharpened one.
        // Speed only narrows/widens the reported uncertainty band.
        val deltaTheta = gradient / (priorPrecision + info)
        val updatedTheta = (theta + deltaTheta).coerceIn(-1.6f, 2.25f)
        val updatedMastery = thetaToMastery(updatedTheta)
        val updatedSigma = (posteriorSigmaTheta * 22f).coerceIn(4.5f, 26f)

        val targetTier = selectDifficultyTier(updatedMastery, updatedSigma, currentTier)

        // Difficulty promotion is a challenge check, not a speed contest: it needs
        // CHALLENGE_CHECK_STREAK consecutive correct answers at the current tier (no single
        // lucky answer promotes). Response time never blocks or grants promotion; hesitant
        // correct answers surface through fluencySignal instead.
        val adaptedTier = gateTierMovement(currentTier, targetTier, recentStreak, isCorrect)

        val fluencySignal = when (autoClass) {
            AutomaticityClassification.FAST_CORRECT_RESPONSE -> 1
            AutomaticityClassification.MODERATE_RESPONSE_TIME -> 0
            AutomaticityClassification.LONG_RESPONSE_TIME -> -1
            AutomaticityClassification.RAPID_INCORRECT_RESPONSE -> -1
        }

        val actual = if (isCorrect) 1f else 0f
        return Bayesian3PlPosterior(
            updatedMastery = updatedMastery,
            updatedSigma = updatedSigma,
            updatedTier = adaptedTier,
            fisherInformation = info,
            surpriseResidual = actual - p,
            automaticity = autoClass,
            fluencySignal = fluencySignal
        )
    }

    /**
     * The app's local power-law retention curve; its transition weights are not canonical FSRS.
     * [computeCustomSrsNextState] schedules the next review for the FITTED [targetRetention]
     * — not always 0.90 — so elapsed time starts at the persisted review time. Legacy rows
     * written before `lastReviewedAt` existed (0L) still use the old
     * `nextReviewAt - stabilityDays` reconstruction.
     */
    fun computeCustomSrsRetrievability(
        state: SrsCardStateEntity?,
        nowMs: Long
    ): Float {
        if (state == null) return 0.38f // Unseen high-yield expression -> high initial acquisition urgency
        val stability = state.stabilityDays.coerceAtLeast(0.15f)
        val scheduledMs = (stability * 86_400_000f).toLong()
        val lastReviewMs = state.lastReviewedAt
            .takeIf { it > 0L && it <= state.nextReviewAt }
            ?: (state.nextReviewAt - scheduledMs)
        val elapsedDays = ((nowMs - lastReviewMs).coerceAtLeast(0L) / 86_400_000f)
        return (1f + CUSTOM_SRS_FACTOR * (elapsedDays / stability)).pow(CUSTOM_SRS_DECAY).coerceIn(0.05f, 1.0f)
    }

    /**
     * Desirable-Difficulty Urgency Curve:
     * Peaks sharply as retrievability approaches and drops below the 90% retention cliff.
     *
     * D-07 (29 Nov 2026): continuous piecewise-linear in retrievability. The
     * old step table jumped at every band edge (46.8 -> 25 at r = 0.91,
     * 16 -> 3 at r = 0.96), so a card could lose most of its urgency from a
     * negligible retrievability change. The anchors preserve the old band
     * values at the edges (0.75 -> 72, 0.91 -> 46.8, 0.96 -> 16, 1.0 -> 3)
     * and the original slope of 85 below 0.75; the slopes between anchors are
     * (next anchor - anchor) / (next edge - edge). The lapse term is uniform
     * (10 per lapse) instead of jumping 14 -> 10 -> 0 between bands.
     */
    fun computeCustomSrsUrgency(
        state: SrsCardStateEntity?,
        retrievability: Float
    ): Float {
        if (state == null) return 38f
        val lapseTerm = state.lapses * 10f
        return when {
            retrievability <= 0.75f -> 72f + (0.75f - retrievability) * 85f + lapseTerm
            retrievability <= 0.91f -> 72f + (retrievability - 0.75f) * -157.5f + lapseTerm
            retrievability <= 0.96f -> 46.8f + (retrievability - 0.91f) * -616f + lapseTerm
            // Freshly consolidated -> very low marginal ROI right now; never below 3.
            else -> (16f + (retrievability - 0.96f) * -325f).coerceAtLeast(3f) + lapseTerm
        }
    }

    /**
     * Local SRS transition for Rating q in {1=Again, 2=Hard, 3=Good, 4=Easy}; not canonical FSRS.
     */
    fun computeCustomSrsNextState(
        prev: SrsCardStateEntity?,
        quality: Int,
        nowMs: Long
    ): CustomSrsNextSchedule {
        val q = quality.coerceIn(1, 4)
        val rNow = computeCustomSrsRetrievability(prev, nowMs)

        if (prev == null) {
            val initS = when (q) {
                1 -> 0.25f
                2 -> 0.85f
                3 -> 2.40f
                else -> 5.80f
            }
            val initD = when (q) {
                1 -> 7.2f
                2 -> 6.1f
                3 -> 4.9f
                else -> 3.6f
            }
            return CustomSrsNextSchedule(
                stabilityDays = initS,
                difficulty = initD,
                retrievabilityNow = rNow,
                optimalIntervalDays = initS,
                lapses = if (q == 1) 1 else 0
            )
        }

        val prevD = prev.difficulty.coerceIn(1f, 10f)
        val prevS = prev.stabilityDays.coerceAtLeast(0.2f)

        // Mean-reverting difficulty update
        val rawD = prevD - 0.85f * (q - 3)
        val nextD = (0.15f * 5.0f + 0.85f * rawD).coerceIn(1.2f, 9.8f)

        val nextS = if (q == 1) {
            // Post-lapse stability transition for the local scheduler.
            (0.32f * nextD.pow(-0.35f) * (prevS + 1f).pow(0.42f)).coerceIn(0.20f, max(0.5f, prevS * 0.45f))
        } else {
            val hardPenalty = if (q == 2) 0.58f else 1.0f
            val easyBonus = if (q == 4) 1.38f else 1.0f
            val retrievabilityGain = exp(0.82f * (1f - rNow)) - 1f
            // D-08: the old 0.18 floor on the gain made stability grow ~2.8-3.9x
            // even at retrievability ~= 1 (gain ~= 0). A just-reviewed card
            // needs only a small stability bump, not a near-quadrupling.
            val growth = 1f + 3.1f * (11f - nextD) * prevS.pow(-0.18f) * retrievabilityGain.coerceAtLeast(0.02f) * hardPenalty * easyBonus
            (prevS * growth).coerceIn(0.5f, 120f)
        }

        // Interval for the fitted per-learner target retention (default 0.90):
        // I = S * 81/19 * (R^(-2) - 1), which equals S exactly at R = 0.90.
        val retention = targetRetention.coerceIn(0.72f, 0.97f)
        val intervalDays = nextS * (81f / 19f) * (retention.pow(-2f) - 1f)
        return CustomSrsNextSchedule(
            stabilityDays = nextS,
            difficulty = nextD,
            retrievabilityNow = rNow,
            optimalIntervalDays = intervalDays.coerceIn(0.20f, 120f),
            lapses = prev.lapses + if (q == 1) 1 else 0
        )
    }

    /**
     * Multi-signal Drift-Diffusion Cognitive Load & Precision Telemetry Analysis.
     */
    fun analyzeSessionTelemetry(
        logs: List<DiagnosticSessionLogEntity>,
        pillarSigmas: List<Float>,
        srsRetrievabilities: List<Float>
    ): Pair<CognitiveLoadLevel, EnginePrecisionTelemetry> {
        val avgSigma = if (pillarSigmas.isNotEmpty()) pillarSigmas.average().toFloat() else 22f
        val precisionPct = (100f - (avgSigma - 4.5f) * 3.4f).roundToInt().coerceIn(24, 99)

        val meanRetPct = srsRetrievabilities.takeIf { it.isNotEmpty() }?.let {
            (it.average() * 100.0).roundToInt().coerceIn(35, 100)
        }

        if (logs.isEmpty()) {
            return CognitiveLoadLevel.UNKNOWN to EnginePrecisionTelemetry(
                diagnosticPrecisionPercent = precisionPct,
                automaticityIndexPercent = null,
                meanRetrievabilityPercent = meanRetPct,
                medianResponseSeconds = null,
                translationRiskDetected = false,
                reorderedSectorsReason = "No scored response-time observations yet.",
                activeContentModificationsCount = 0
            )
        }

        val recent = logs.take(12)
        val accuracy = recent.count { it.isCorrect }.toFloat() / recent.size
        val sortedMs = recent.map { it.responseTimeMs }.sorted()
        val medianMs = sortedMs[sortedMs.size / 2]
        val medianSec = ((medianMs / 100L).toFloat() / 10f).coerceIn(1.0f, 45.0f)

        // Compare recent 4 trials vs older trials to detect acute latency drift (fatigue)
        val head4Ms = recent.take(4).map { it.responseTimeMs }.average()
        val tailMs = if (recent.size > 4) recent.drop(4).map { it.responseTimeMs }.average() else head4Ms
        val latencyDriftRatio = if (tailMs > 0) (head4Ms / tailMs).toFloat() else 1.0f

        val load = when {
            accuracy < 0.45f || (accuracy < 0.62f && medianMs > 14_500L) || latencyDriftRatio > 1.45f ->
                CognitiveLoadLevel.FATIGUED
            accuracy < 0.68f || medianMs > 11_800L || latencyDriftRatio > 1.25f ->
                CognitiveLoadLevel.ELEVATED
            accuracy >= 0.82f && medianMs <= 7_200L ->
                CognitiveLoadLevel.FRESH
            else ->
                CognitiveLoadLevel.OPTIMAL
        }

        val slowCorrectCount = recent.count { it.isCorrect && it.responseTimeMs > 12_500L }
        val translationRisk = slowCorrectCount >= 2 || medianMs > 12_200L

        // Automaticity combines accuracy + non-translation response speed
        val speedScore = (100f - ((medianSec - 4.2f).coerceAtLeast(0f) * 5.8f)).coerceIn(25f, 100f)
        val automaticityPct = (accuracy * 55f + speedScore * 0.45f).roundToInt().coerceIn(28, 99)

        return load to EnginePrecisionTelemetry(
            diagnosticPrecisionPercent = precisionPct,
            automaticityIndexPercent = automaticityPct,
            meanRetrievabilityPercent = meanRetPct,
            medianResponseSeconds = medianSec,
            translationRiskDetected = translationRisk,
            reorderedSectorsReason = "",
            activeContentModificationsCount = 0
        )
    }

    fun lnSafe(x: Float): Float = ln(x.coerceAtLeast(1e-4f))
}

/**
 * Fits per-tier difficulty offsets from observed answers (Rasch-style, discrimination fixed).
 * For tier t with n answers and observed accuracy p: the chance-corrected success
 * q = (p - c) / (1 - c) implies b_hat = meanTheta - ln(q / (1 - q)) / a_t. The offset
 * b_hat - b_default is shrunk toward 0 with n / (n + SHRINKAGE) and bounded, so a handful
 * of answers cannot move the scale. Tiers with fewer than MIN_ANSWERS answers stay at 0.
 */
object IrtCalibration {
    const val MIN_ANSWERS = 12
    const val SHRINKAGE = 40f
    const val MAX_OFFSET = 0.6f

    fun fitTierOffsets(answers: List<Pair<Int, Boolean>>, meanTheta: Float): FloatArray {
        // D-32 (29 Nov 2026): fit against the uncalibrated defaults via explicit
        // parameters — zero offsets and no fitted discriminations. The old code
        // zeroed the shared @Volatile globals and restored them in `finally`, so
        // a concurrent caller (e.g. a plan build during `recalibrateIrt`) read
        // zeroed offsets mid-fit. This function is now pure: it reads no global
        // and writes none; the caller installs the result in one volatile write.
        val zeroOffsets = FloatArray(4)
        val noDiscriminations = FloatArray(0)
        val offsets = FloatArray(4)
        for (tier in 1..4) {
            val tierAnswers = answers.filter { it.first.coerceIn(1, 4) == tier }
            val n = tierAnswers.size
            if (n < MIN_ANSWERS) continue
            val p = tierAnswers.count { it.second }.toFloat() / n
            val c = PsychometricMathEngine.GUESSING_FLOOR
            val q = ((p - c) / (1f - c)).coerceIn(0.04f, 0.96f)
            val a = PsychometricMathEngine.difficultyToDiscrimination(tier, false, noDiscriminations)
            val bHat = meanTheta - ln(q / (1f - q)) / a
            val raw = bHat - PsychometricMathEngine.difficultyToBeta(tier, zeroOffsets)
            offsets[tier - 1] = (raw * (n / (n + SHRINKAGE))).coerceIn(-MAX_OFFSET, MAX_OFFSET)
        }
        return offsets
    }
}
