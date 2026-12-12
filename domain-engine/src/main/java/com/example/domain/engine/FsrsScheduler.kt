package com.example.domain.engine

import kotlin.math.exp
import kotlin.math.pow

/**
 * FSRS-4.5 scheduler (12 Dec 2026 engine audit, finding 2; replaces the 2 Dec "FSRS-4 style" transition).
 * Retrievability, stability and difficulty follow the published FSRS-4.5 formulas with its default parameters
 * (open-spaced-repetition, w0..w16). The old transition grew stability with `e^0.5 * S^-0.5`, so a card always
 * answered "Gut" needed about 21 reviews in two years where FSRS needs about 6; a lapse kept a flat 35 % of
 * stability (100-day card back in 35 days, FSRS about 7); difficulty never reverted toward the mean.
 * Since 3 Dec 2026 (owner decision, [VocabularySrsRollout.FSRS_ROLLOUT_PERCENT] = 100) this object schedules
 * every vocabulary review; the legacy [PsychometricMathEngine] law remains as the cohort fallback and for
 * non-vocabulary SRS rows (e.g. pronunciation cards). Stored card rows need no migration: stability is in days
 * and difficulty on 1..10 in both models.
 */
/**
 * FSRS-4.5 parameters. The first eight fields are the ones [FsrsPersonalizer] may tune on the learner's own
 * log and [FsrsPersonalizationStore] persists; the rest are the fixed FSRS-4.5 defaults.
 * - [initS1]..[initS4]: w0..w3, initial stability per first grade.
 * - [growth]: e^w8, scale of the stability increase after a recall.
 * - [lapseFactor]: multiplier on the FSRS post-lapse stability (1 = FSRS default).
 * - [hardPenalty]: w15, [easyBonus]: w16.
 */
data class FsrsWeights(
    val initS1: Float = 0.4872f,
    val initS2: Float = 1.4003f,
    val initS3: Float = 3.7145f,
    val initS4: Float = 13.8206f,
    val growth: Float = 5.1934f, // e^1.6474 (w8)
    val lapseFactor: Float = 1.0f,
    val hardPenalty: Float = 0.2272f,
    val easyBonus: Float = 2.8755f,
    val initD: Float = 5.1618f, // w4
    val initDGrade: Float = 1.2298f, // w5
    val difficultyStep: Float = 0.8975f, // w6
    val meanReversion: Float = 0.031f, // w7
    val stabilityDecay: Float = 0.1367f, // w9
    val recallExponent: Float = 1.0461f, // w10
    val lapseScale: Float = 2.1072f, // w11
    val lapseDifficultyExp: Float = 0.0793f, // w12
    val lapseStabilityExp: Float = 0.3246f, // w13
    val lapseRecallExp: Float = 1.587f // w14
) {
    companion object { val DEFAULT = FsrsWeights() }
}

object FsrsScheduler {
    private const val FACTOR = 19f / 81f
    private const val DECAY = -0.5f
    private const val MAX_STABILITY_DAYS = 36_500f
    /** Longest scheduled gap: a C1 card is seen at least once a year. */
    private const val MAX_INTERVAL_DAYS = 365f

    fun retrievability(stabilityDays: Float, elapsedDays: Float): Float {
        val s = stabilityDays.coerceAtLeast(0.1f)
        return (1f + FACTOR * (elapsedDays.coerceAtLeast(0f) / s)).pow(DECAY).coerceIn(0.01f, 1f)
    }

    fun initialStability(grade: Int, w: FsrsWeights = FsrsWeights.DEFAULT): Float = when (grade.coerceIn(1, 4)) {
        1 -> w.initS1
        2 -> w.initS2
        3 -> w.initS3
        else -> w.initS4
    }

    /** FSRS-4.5 D0(G) = w4 - (G - 3) * w5, clamped to 1..10. */
    fun initialDifficulty(grade: Int, w: FsrsWeights = FsrsWeights.DEFAULT): Float =
        (w.initD - (grade.coerceIn(1, 4) - 3) * w.initDGrade).coerceIn(1f, 10f)

    data class Schedule(
        val stabilityDays: Float,
        val difficulty: Float,
        val intervalDays: Float,
        val retrievability: Float
    )

    private fun intervalFor(stability: Float, retention: Float): Float =
        (stability * (retention.pow(1f / DECAY) - 1f) / FACTOR).coerceIn(0.1f, MAX_INTERVAL_DAYS)

    fun next(
        previousStability: Float?,
        previousDifficulty: Float?,
        grade: Int,
        elapsedDays: Float,
        targetRetention: Float,
        weights: FsrsWeights = FsrsWeights.DEFAULT
    ): Schedule {
        val g = grade.coerceIn(1, 4)
        val retention = targetRetention.coerceIn(0.72f, 0.97f)
        // First review: FSRS fixes stability and difficulty to the grade's initial values (5 Dec 2026 fix:
        // applying the transition on top double-counted the grade).
        if (previousStability == null) {
            val s0 = initialStability(g, weights)
            return Schedule(s0, initialDifficulty(g, weights), intervalFor(s0, retention), 1f)
        }
        val w = weights
        val r = retrievability(previousStability, elapsedDays)
        val sPrev = previousStability.coerceAtLeast(0.1f)
        val dPrev = (previousDifficulty ?: initialDifficulty(g, w)).coerceIn(1f, 10f)
        // Difficulty: grade step, then mean reversion toward D0(4).
        val stepped = dPrev - w.difficultyStep * (g - 3)
        val dNext = (w.meanReversion * initialDifficulty(4, w) + (1f - w.meanReversion) * stepped).coerceIn(1f, 10f)
        val sNext = if (g == 1) {
            // FSRS post-lapse stability, never above the stability before the lapse.
            val lapsed = w.lapseScale * dNext.pow(-w.lapseDifficultyExp) *
                ((sPrev + 1f).pow(w.lapseStabilityExp) - 1f) * exp(w.lapseRecallExp * (1f - r)) * w.lapseFactor
            lapsed.coerceIn(0.1f, sPrev)
        } else {
            val hard = if (g == 2) w.hardPenalty else 1f
            val easy = if (g == 4) w.easyBonus else 1f
            val inc = 1f + w.growth * (11f - dNext) * sPrev.pow(-w.stabilityDecay) *
                (exp(w.recallExponent * (1f - r)) - 1f) * hard * easy
            (sPrev * inc.coerceAtLeast(1f)).coerceIn(0.1f, MAX_STABILITY_DAYS)
        }
        return Schedule(sNext, dNext, intervalFor(sNext, retention), r)
    }
}
