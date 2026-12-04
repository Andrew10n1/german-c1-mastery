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
/**
 * Tunable FSRS-style weights. [DEFAULT] reproduces the original hard-coded scheduler exactly,
 * so existing learner data and tests are unaffected. Per-learner values come from [FsrsFitter].
 */
data class FsrsParams(
    val initialStability: List<Float> = listOf(0.4f, 0.8f, 2.4f, 5.8f),
    val difficultyStep: Float = 0.5f,
    val gainScale: Float = exp(0.5f),
    val stabilityExponent: Float = 0.5f,
    val retrievabilityGain: Float = 0.8f,
    val lapseFactor: Float = 0.35f,
    val hardMultiplier: Float = 0.6f,
    val easyMultiplier: Float = 1.5f
) {
    init { require(initialStability.size == 4) { "need 4 initial stabilities" } }

    /** Flat view for the optimiser, same order as [fromVector]. */
    fun toVector(): FloatArray = floatArrayOf(
        initialStability[0], initialStability[1], initialStability[2], initialStability[3],
        difficultyStep, gainScale, stabilityExponent, retrievabilityGain,
        lapseFactor, hardMultiplier, easyMultiplier
    )

    companion object {
        val DEFAULT = FsrsParams()
        const val SIZE = 11
        fun fromVector(v: FloatArray): FsrsParams {
            require(v.size == SIZE)
            return FsrsParams(
                listOf(v[0], v[1], v[2], v[3]), v[4], v[5], v[6], v[7], v[8], v[9], v[10]
            )
        }
    }
}

object FsrsScheduler {
    private const val FACTOR = 19f / 81f
    private const val DECAY = -0.5f
    private const val DAY_MS = 86_400_000f

    fun retrievability(stabilityDays: Float, elapsedDays: Float): Float {
        val s = stabilityDays.coerceAtLeast(0.1f)
        return (1f + FACTOR * (elapsedDays.coerceAtLeast(0f) / s)).pow(DECAY).coerceIn(0.01f, 1f)
    }

    fun initialStability(grade: Int, params: FsrsParams = FsrsParams.DEFAULT): Float =
        params.initialStability[grade.coerceIn(1, 4) - 1]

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
        params: FsrsParams = FsrsParams.DEFAULT
    ): Schedule {
        val g = grade.coerceIn(1, 4)
        val r = if (previousStability == null) 1f
                else retrievability(previousStability, elapsedDays)
        val sPrev = previousStability ?: initialStability(g, params)
        val dPrev = (previousDifficulty ?: initialDifficulty(g)).coerceIn(1f, 10f)
        val dNext = (dPrev - params.difficultyStep * (g - 3)).coerceIn(1f, 10f)
        val sNext = if (g == 1) {
            (sPrev * params.lapseFactor).coerceIn(0.1f, 120f)
        } else {
            val hard = if (g == 2) params.hardMultiplier else 1f
            val easy = if (g == 4) params.easyMultiplier else 1f
            val inc = 1f + params.gainScale * (11f - dNext) * sPrev.pow(-params.stabilityExponent) *
                (exp(params.retrievabilityGain * (1f - r)) - 1f) * hard * easy
            (sPrev * inc.coerceAtLeast(1f)).coerceIn(0.1f, 120f)
        }
        val retention = targetRetention.coerceIn(0.72f, 0.97f)
        val interval = sNext * (retention.pow(1f / DECAY) - 1f) / FACTOR
        return Schedule(sNext, dNext, interval.coerceIn(0.1f, 365f), r)
    }
}
