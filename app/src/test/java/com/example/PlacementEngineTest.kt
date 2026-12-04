package com.example

import com.example.domain.engine.PlacementEngine
import com.example.domain.model.C1Pillar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Placement engine acceptance: a measured placement must produce meaningfully
 * different starting states for different answer patterns, must stay conservative
 * when evidence is thin, and must keep the Day-1 priors for unanswered pillars.
 */
class PlacementEngineTest {

    private fun ans(pillar: C1Pillar, tier: Int, correct: Boolean) =
        PlacementEngine.PlacementAnswer(
            itemId = "$pillar-$tier-$correct",
            pillar = pillar,
            difficultyTier = tier,
            correct = correct
        )

    @Test
    fun `strong learner scores higher than weak learner on same pillars`() {
        val strong = listOf(
            ans(C1Pillar.KONJUNKTIV, 3, true),
            ans(C1Pillar.KONJUNKTIV, 4, true),
            ans(C1Pillar.NOMINALISIERUNG, 3, true),
            ans(C1Pillar.NOMINALISIERUNG, 4, true)
        )
        val weak = listOf(
            ans(C1Pillar.KONJUNKTIV, 1, false),
            ans(C1Pillar.KONJUNKTIV, 2, false),
            ans(C1Pillar.NOMINALISIERUNG, 1, false),
            ans(C1Pillar.NOMINALISIERUNG, 2, false)
        )
        val s = PlacementEngine.score(strong)
        val w = PlacementEngine.score(weak)
        assertTrue(s.overallGrammarMastery > w.overallGrammarMastery)
        val sKonj = s.placedPillars.first { it.pillar == C1Pillar.KONJUNKTIV }
        val wKonj = w.placedPillars.first { it.pillar == C1Pillar.KONJUNKTIV }
        assertTrue(sKonj.masteryScore > wKonj.masteryScore)
    }

    @Test
    fun `unanswered pillar keeps day-1 prior`() {
        val onlyKonj = listOf(
            ans(C1Pillar.KONJUNKTIV, 3, true),
            ans(C1Pillar.KONJUNKTIV, 4, true)
        )
        val result = PlacementEngine.score(onlyKonj)
        val satz = result.placedPillars.first { it.pillar == C1Pillar.SATZGEFUEGE }
        assertEquals(45f, satz.masteryScore, 0.01f)
        assertEquals(18f, satz.confidenceSigma, 0.01f)
    }

    @Test
    fun `wrong answers never pull below B1 floor and correct never above C1 ceiling`() {
        val brutal = C1Pillar.entries.flatMap { p ->
            (1..4).map { t -> ans(p, t, false) }
        }
        val result = PlacementEngine.score(brutal)
        result.placedPillars.forEach { p ->
            assertTrue("${p.pillar} below floor", p.masteryScore >= 25f)
        }
        val perfect = C1Pillar.entries.flatMap { p ->
            (1..4).map { t -> ans(p, t, true) }
        }
        PlacementEngine.score(perfect).placedPillars.forEach { p ->
            assertTrue("${p.pillar} above ceiling", p.masteryScore <= 95f)
        }
    }

    @Test
    fun `calibration requires two answers in every grammar pillar`() {
        val onePillarOnly = (0..7).map { index ->
            PlacementEngine.PlacementAnswer(
                itemId = "focused-$index",
                pillar = C1Pillar.KONJUNKTIV,
                difficultyTier = 2 + (index % 3),
                correct = index % 2 == 0
            )
        }
        assertFalse(PlacementEngine.score(onePillarOnly).calibrated)

        val missingOneResponse = C1Pillar.entries.flatMap { pillar ->
            val count = if (pillar == C1Pillar.NOMINALISIERUNG) 1 else 2
            (1..count).map { tier -> ans(pillar, tier + 1, true) }
        }
        assertFalse(PlacementEngine.score(missingOneResponse).calibrated)

        val covered = C1Pillar.entries.flatMap { pillar ->
            listOf(ans(pillar, 2, true), ans(pillar, 3, true))
        }
        assertTrue(PlacementEngine.score(covered).calibrated)
    }

    @Test
    fun `placed tier feeds the same psychometric tier selector as practice`() {
        val strong = listOf(ans(C1Pillar.KONJUNKTIV, 4, true), ans(C1Pillar.KONJUNKTIV, 4, true))
        val placed = PlacementEngine.score(strong).placedPillars.first { it.pillar == C1Pillar.KONJUNKTIV }
        val expected = com.example.domain.engine.PsychometricMathEngine.selectDifficultyTier(
            placed.masteryScore, placed.confidenceSigma, currentTier = 2
        )
        assertEquals(expected, placed.targetDifficultyTier)
    }

    @Test
    fun `deterministic - same answers give identical result`() {
        val answers = C1Pillar.entries.take(4).flatMap { p ->
            (1..3).map { t -> ans(p, t, t != 2) }
        }
        val a = PlacementEngine.score(answers)
        val b = PlacementEngine.score(answers)
        assertEquals(a.overallGrammarMastery, b.overallGrammarMastery, 0.0001f)
        assertEquals(a.calibrated, b.calibrated)
    }
}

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
