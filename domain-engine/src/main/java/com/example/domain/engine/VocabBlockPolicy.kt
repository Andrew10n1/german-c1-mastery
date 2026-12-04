package com.example.domain.engine

import kotlin.math.roundToInt

/**
 * Daily frequency-first vocabulary block (owner-approved, 4 Dec 2026, Instinct;
 * learning-lane item 2, SHARE AS A CONFIG PARAMETER - not hard-coded):
 * about 25% of session time for frequency-ordered vocabulary (the LANGUAGE
 * phase carries it), shrinking as the learner's vocabulary coverage grows,
 * and NEVER eating the speaking minimum.
 *
 * Pure arithmetic over phase budgets; ordering of the words themselves is the
 * frequency ranker's job (VocabularyFrequencyRanker + family ordering).
 */
object VocabBlockPolicy {

    /** Default share of session time. A config parameter: callers may pass their own. */
    const val DEFAULT_SHARE = 0.25f
    /** The block never shrinks below this share, however large the vocabulary grows. */
    const val MIN_SHARE = 0.10f
    /** Coverage level at which the shrink fully applies (C1 target vocabulary). */
    private const val FULL_COVERAGE = 1.0

    /** Share for a given known-coverage (0..1): linear shrink from base toward 40% of base. */
    fun shareForCoverage(coverage: Double, baseShare: Float = DEFAULT_SHARE): Float {
        val c = coverage.coerceIn(0.0, FULL_COVERAGE)
        return (baseShare * (1f - 0.6f * c.toFloat())).coerceAtLeast(MIN_SHARE)
    }

    /** Raw block minutes before the speaking-minimum cap. */
    fun blockMinutes(targetMinutes: Int, coverage: Double, baseShare: Float = DEFAULT_SHARE): Int =
        (targetMinutes * shareForCoverage(coverage, baseShare)).roundToInt()

    /**
     * Raise the LANGUAGE phase to the coverage-adjusted block size by drawing
     * minutes from the largest other phases (never below 1 each) and NEVER
     * reducing PRODUCE below [speakingProduceMinimum]. Sum is preserved.
     */
    fun enforceLanguageFloor(
        budgets: Map<SessionPhase, Int>,
        coverage: Double,
        baseShare: Float = DEFAULT_SHARE,
        speakingProduceMinimum: Int
    ): Map<SessionPhase, Int> {
        val total = budgets.values.sum()
        if (total <= 0) return budgets
        val floor = blockMinutes(total, coverage, baseShare)
            .coerceAtMost((total - speakingProduceMinimum).coerceAtLeast(0))
        val current = budgets[SessionPhase.LANGUAGE] ?: 0
        if (current >= floor) return budgets
        var need = floor - current
        val out = budgets.toMutableMap()
        out[SessionPhase.LANGUAGE] = floor
        val donors = SessionPhase.LOOP
            .filter { it != SessionPhase.LANGUAGE }
            .sortedByDescending { out[it] ?: 0 }
        for (phase in donors) {
            if (need <= 0) break
            val have = out[phase] ?: 0
            val floorFor = if (phase == SessionPhase.PRODUCE) speakingProduceMinimum else 1
            val take = minOf(need, (have - floorFor).coerceAtLeast(0))
            if (take > 0) {
                out[phase] = have - take
                need -= take
            }
        }
        // If the donors could not cover it (very short sessions), take the block
        // down to what was actually fundable - honest partial allocation.
        if (need > 0) out[SessionPhase.LANGUAGE] = floor - need
        return out
    }
}
