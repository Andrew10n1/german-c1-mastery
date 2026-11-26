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
        assertTrue(s.overallMastery > w.overallMastery)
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
    fun `calibrated only when enough items answered`() {
        val few = listOf(ans(C1Pillar.KONJUNKTIV, 3, true))
        assertFalse(PlacementEngine.score(few).calibrated)
        val enough = (1..4).flatMap { t ->
            C1Pillar.entries.take(3).map { p -> ans(p, t, true) }
        } // 12 answers
        assertTrue(PlacementEngine.score(enough).calibrated)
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
        assertEquals(a.overallMastery, b.overallMastery, 0.0001f)
        assertEquals(a.cefrBandDe, b.cefrBandDe)
    }
}
