package com.example

import com.example.domain.engine.PlacementEngine
import com.example.domain.model.C1Pillar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlacementCoverageLevelTest {
    private fun ans(p: C1Pillar, t: Int, ok: Boolean) =
        PlacementEngine.PlacementAnswer("$p-$t-$ok", p, t, ok)

    private fun all(tier: Int, ok: Boolean, n: Int = 2) =
        C1Pillar.entries.flatMap { p -> (1..n).map { ans(p, tier, ok) } }

    @Test
    fun `all easy items missed places far below C1 with a low tier`() {
        val r = PlacementEngine.score(all(2, false))
        assertEquals(PlacementEngine.CoverageLevel.FAR_BELOW_C1, r.coverageLevel)
        r.placedPillars.forEach { assertTrue(it.masteryScore >= 25f && it.targetDifficultyTier <= 2) }
    }

    @Test
    fun `all hard items right stays near C1`() {
        val r = PlacementEngine.score(all(4, true))
        assertEquals(PlacementEngine.CoverageLevel.NEAR_C1, r.coverageLevel)
    }

    @Test
    fun `empty answers are neutral and never far below`() {
        val r = PlacementEngine.score(emptyList())
        assertEquals(PlacementEngine.CoverageLevel.NEAR_C1, r.coverageLevel)
        assertFalse(r.calibrated)
        assertEquals(C1Pillar.entries.size, r.lowEvidencePillars.size)
    }

    @Test
    fun `missing the hardest item alone does not drop a strong learner`() {
        val answers = all(3, true) + C1Pillar.entries.map { ans(it, 4, false) }
        assertTrue(PlacementEngine.score(answers).coverageLevel != PlacementEngine.CoverageLevel.FAR_BELOW_C1)
    }

    @Test
    fun `mixed answers mark the pillar as low evidence`() {
        val answers = all(3, true).filter { it.pillar != C1Pillar.KONJUNKTIV } +
            listOf(ans(C1Pillar.KONJUNKTIV, 2, true), ans(C1Pillar.KONJUNKTIV, 3, false))
        assertEquals(listOf(C1Pillar.KONJUNKTIV), PlacementEngine.score(answers).lowEvidencePillars)
    }

    @Test
    fun `fewer easy misses reduce but do not erase the lift of correct answers`() {
        val weak = PlacementEngine.score(all(2, false)).overallGrammarMastery
        val mid = PlacementEngine.score(all(2, true)).overallGrammarMastery
        assertTrue(mid > weak)
    }
}
