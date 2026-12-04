package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Frequency-first vocab block (owner-approved, 4 Dec 2026, Instinct): ~25% of
 * session as a config parameter, shrinking with coverage, never below the
 * speaking minimum.
 */
class VocabBlockPolicyTest {

    private fun budgets35() = DailySessionPlanner.phaseBudgets(
        SessionProfile.BALANCED, SessionDuration.STANDARD_35, 35
    )

    @Test
    fun `default share is 25 percent and configurable`() {
        assertEquals(0.25f, VocabBlockPolicy.DEFAULT_SHARE)
        assertEquals(9, VocabBlockPolicy.blockMinutes(35, 0.0))
        assertEquals(18, VocabBlockPolicy.blockMinutes(35, 0.0, baseShare = 0.5f))
    }

    @Test
    fun `block shrinks as coverage grows but never below the floor share`() {
        val empty = VocabBlockPolicy.shareForCoverage(0.0)
        val half = VocabBlockPolicy.shareForCoverage(0.5)
        val full = VocabBlockPolicy.shareForCoverage(1.0)
        assertTrue(half < empty)
        assertTrue(full < half)
        assertEquals(VocabBlockPolicy.MIN_SHARE, full)
        assertEquals(VocabBlockPolicy.MIN_SHARE, VocabBlockPolicy.shareForCoverage(2.0))
    }

    @Test
    fun `floor raises a small language budget and preserves the sum`() {
        val budgets = budgets35()
        val speakingMin = DailySessionPlanner.phaseBudgets(
            SessionProfile.SPEAKING, SessionDuration.STANDARD_35, 35
        )[SessionPhase.PRODUCE]!!
        val out = VocabBlockPolicy.enforceLanguageFloor(budgets, 0.0, speakingProduceMinimum = speakingMin)
        assertEquals(budgets.values.sum(), out.values.sum())
        assertTrue(out[SessionPhase.LANGUAGE]!! >= VocabBlockPolicy.blockMinutes(35, 0.0))
    }

    @Test
    fun `produce never drops below the speaking minimum`() {
        // The minimum is a drawing floor, not a raise: the floor may pull PRODUCE
        // down TO the minimum but never past it. BALANCED/35 gives PRODUCE 7, so a
        // minimum of 4 leaves 3 donatable minutes and the 0.5 block is fundable.
        val budgets = budgets35().toMutableMap()
        budgets[SessionPhase.LANGUAGE] = 1
        val speakingMin = 4
        val out = VocabBlockPolicy.enforceLanguageFloor(
            budgets, 0.0, baseShare = 0.5f, speakingProduceMinimum = speakingMin
        )
        assertTrue(out[SessionPhase.PRODUCE]!! >= speakingMin)
        assertEquals(budgets.values.sum(), out.values.sum())
    }

    @Test
    fun `a speaking minimum above the produce budget blocks produce as a donor`() {
        // PRODUCE starts at 7 and the minimum is 10: nothing may be drawn from it,
        // and the unfunded remainder stays an honest partial block.
        val budgets = budgets35().toMutableMap()
        budgets[SessionPhase.LANGUAGE] = 1
        val produceBefore = budgets[SessionPhase.PRODUCE]!!
        val out = VocabBlockPolicy.enforceLanguageFloor(
            budgets, 0.0, baseShare = 0.5f, speakingProduceMinimum = 10
        )
        assertEquals(produceBefore, out[SessionPhase.PRODUCE]!!)
        // The other donors can still fund the block in full: PRODUCE simply
        // contributes nothing, and the sum is preserved without it.
        assertEquals(
            VocabBlockPolicy.blockMinutes(budgets.values.sum(), 0.0, baseShare = 0.5f),
            out[SessionPhase.LANGUAGE]!!
        )
        assertEquals(budgets.values.sum(), out.values.sum())
    }

    @Test
    fun `already-satisfied language budget is untouched`() {
        val budgets = budgets35()
        val out = VocabBlockPolicy.enforceLanguageFloor(
            budgets, 0.0, baseShare = 0.05f, speakingProduceMinimum = 0
        )
        assertEquals(budgets, out)
    }

    @Test
    fun `very short sessions get an honest partial block`() {
        val tiny = SessionPhase.LOOP.associateWith { 1 }
        val out = VocabBlockPolicy.enforceLanguageFloor(tiny, 0.0, speakingProduceMinimum = 2)
        assertEquals(tiny.values.sum(), out.values.sum())
        assertTrue(out[SessionPhase.LANGUAGE]!! >= 1)
    }

    @Test
    fun `planner build applies the floor end to end`() {
        val blueprint = DailySessionPlanner.build(
            topic = "t", anchorId = "a", anchorType = "reading",
            input = PlannerInput(
                duration = SessionDuration.STANDARD_35,
                targetMinutes = 35,
                weeklyProfile = SessionProfile.BALANCED,
                vocabCoverage = 0.0
            )
        )
        val language = blueprint.phases.first { it.phase == SessionPhase.LANGUAGE }
        assertTrue(language.minutes >= VocabBlockPolicy.blockMinutes(35, 0.0))
    }
}
