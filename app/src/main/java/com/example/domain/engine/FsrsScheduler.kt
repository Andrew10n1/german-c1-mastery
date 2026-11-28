package com.example.domain.engine

import kotlin.math.exp
import kotlin.math.pow

/**
 * FSRS-4 style scheduler, offered alongside the legacy custom power-law model.
 * The retrievability curve uses the standard FSRS FACTOR/DECAY constants; the
 * stability transition follows the FSRS-4 linear-damping family. The legacy
 * [PsychometricMathEngine] functions remain the default so existing learner
 * data and migrations are unaffected; this object can be adopted per-cohort.
 */
object FsrsScheduler {
    private const val FACTOR = 19f / 81f
    private const val DECAY = -0.5f
    private const val DAY_MS = 86_400_000f

    fun retrievability(stabilityDays: Float, elapsedDays: Float): Float {
        val s = stabilityDays.coerceAtLeast(0.1f)
        return (1f + FACTOR * (elapsedDays.coerceAtLeast(0f) / s)).pow(DECAY).coerceIn(0.01f, 1f)
    }

    fun initialStability(grade: Int): Float = when (grade.coerceIn(1, 4)) {
        1 -> 0.4f
        2 -> 0.8f
        3 -> 2.4f
        else -> 5.8f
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
        targetRetention: Float
    ): Schedule {
        val g = grade.coerceIn(1, 4)
        val r = if (previousStability == null) 1f
                else retrievability(previousStability, elapsedDays)
        val sPrev = previousStability ?: initialStability(g)
        val dPrev = (previousDifficulty ?: initialDifficulty(g)).coerceIn(1f, 10f)
        val dNext = (dPrev - 0.5f * (g - 3)).coerceIn(1f, 10f)
        val sNext = if (g == 1) {
            (sPrev * 0.35f).coerceIn(0.1f, 120f)
        } else {
            val hard = if (g == 2) 0.6f else 1f
            val easy = if (g == 4) 1.5f else 1f
            val inc = 1f + exp(0.5f) * (11f - dNext) * sPrev.pow(-0.5f) *
                (exp(0.8f * (1f - r)) - 1f) * hard * easy
            (sPrev * inc.coerceAtLeast(1f)).coerceIn(0.1f, 120f)
        }
        val retention = targetRetention.coerceIn(0.72f, 0.97f)
        val interval = sNext * (retention.pow(1f / DECAY) - 1f) / FACTOR
        return Schedule(sNext, dNext, interval.coerceIn(0.1f, 365f), r)
    }
}
