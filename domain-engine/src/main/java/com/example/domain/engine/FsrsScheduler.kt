package com.example.domain.engine

import kotlin.math.exp
import kotlin.math.pow

/**
 * FSRS-4 style scheduler, offered alongside the legacy custom power-law model.
 * The retrievability curve uses the standard FSRS FACTOR/DECAY constants; the
 * stability transition follows the FSRS-4 linear-damping family.
 * Since 3 Dec 2026 (owner decision, [VocabularySrsRollout.FSRS_ROLLOUT_PERCENT] = 100)
 * this object schedules every vocabulary review; the legacy
 * [PsychometricMathEngine] law remains as the cohort fallback and for
 * non-vocabulary SRS rows (e.g. pronunciation cards).
 */
/**
 * Tunable FSRS-4 weights (7 Dec 2026, Instinct; owner lifted the no-fitting stop
 * 6 Dec 22:42). DEFAULT reproduces the previous fixed constants exactly.
 * [FsrsPersonalizer] may replace it with weights fitted on the learner's own log.
 */
data class FsrsWeights(
    val initS1: Float = 0.4f,
    val initS2: Float = 0.8f,
    val initS3: Float = 2.4f,
    val initS4: Float = 5.8f,
    val growth: Float = 1.6487213f, // exp(0.5)
    val lapseFactor: Float = 0.35f,
    val hardPenalty: Float = 0.6f,
    val easyBonus: Float = 1.5f
) {
    companion object { val DEFAULT = FsrsWeights() }
}

object FsrsScheduler {
    private const val FACTOR = 19f / 81f
    private const val DECAY = -0.5f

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

    fun initialDifficulty(grade: Int): Float = when (grade.coerceIn(1, 4)) {
        1 -> 9f
        2 -> 7f
        3 -> 5f
        else -> 3f
    }

    data class Schedule(
        val stabilityDays: Float,
        val difficulty: Float,
        val intervalDays: Float,
        val retrievability: Float
    )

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
        // First review: FSRS-4 fixes stability and difficulty to the grade's
        // initial values. Applying the transition on top of them double-counts
        // the grade: a first-review lapse used to shrink initialStability(1)
        // from 0.4d to 0.14d, and the difficulty shift re-adjusted
        // initialDifficulty(g) (grade 1: 9 -> 10).
        if (previousStability == null) {
            val s0 = initialStability(g, weights)
            val d0 = initialDifficulty(g)
            val interval0 = s0 * (retention.pow(1f / DECAY) - 1f) / FACTOR
            return Schedule(s0, d0, interval0.coerceIn(0.1f, 365f), 1f)
        }
        val r = retrievability(previousStability, elapsedDays)
        val sPrev = previousStability
        val dPrev = (previousDifficulty ?: initialDifficulty(g)).coerceIn(1f, 10f)
        val dNext = (dPrev - 0.5f * (g - 3)).coerceIn(1f, 10f)
        val sNext = if (g == 1) {
            (sPrev * weights.lapseFactor).coerceIn(0.1f, 120f)
        } else {
            val hard = if (g == 2) weights.hardPenalty else 1f
            val easy = if (g == 4) weights.easyBonus else 1f
            val inc = 1f + weights.growth * (11f - dNext) * sPrev.pow(-0.5f) *
                (exp(0.8f * (1f - r)) - 1f) * hard * easy
            (sPrev * inc.coerceAtLeast(1f)).coerceIn(0.1f, 120f)
        }
        val interval = sNext * (retention.pow(1f / DECAY) - 1f) / FACTOR
        return Schedule(sNext, dNext, interval.coerceIn(0.1f, 365f), r)
    }
}
