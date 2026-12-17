package com.example

import com.example.data.curriculum.PlacementBankLoader
import com.example.domain.engine.PlacementCat
import com.example.domain.engine.PlacementEngine
import com.example.domain.engine.PsychometricMathEngine
import com.example.domain.model.C1Pillar
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Random
import kotlin.math.abs
import kotlin.math.exp

/**
 * Adaptive placement (PlacementCat) acceptance, against the real shipped bank (c1_placement_bank.json)
 * with simulated learners whose answers are drawn from the 3PL model at a known true ability.
 *
 * What this proves: the selection / estimation / stopping logic converges on the right band when the
 * item parameters are right, never repeats an item, balances the pillars, is deterministic and
 * resumable. What it does not prove: that the bank's difficulty priors are right for real learners
 * (they are uncalibrated; see docs/design/placement-cat.md).
 */
class PlacementCatTest {

    private val bank: List<PlacementEngine.PlacementItem> by lazy {
        val f = listOf("src/main/assets/c1_placement_bank.json", "app/src/main/assets/c1_placement_bank.json")
            .map(::File).first { it.exists() }
        PlacementBankLoader.parse(JSONObject(f.readText()).getJSONArray("placementItems"))
    }

    private class Run(val state: PlacementCat.State, val asked: List<PlacementEngine.PlacementItem>)

    /** Answers drawn from the model at [trueTheta]; [paramNoise] perturbs the true item difficulty (misspecification). */
    private fun simulate(
        trueTheta: Double,
        seed: Long,
        config: PlacementCat.Config = PlacementCat.Config(),
        paramNoise: Double = 0.0,
        guessOnly: Boolean = false
    ): Run {
        val rng = Random(seed * 7919L + 13)
        var state = PlacementCat.State(seed)
        val asked = mutableListOf<PlacementEngine.PlacementItem>()
        while (true) {
            val item = PlacementCat.nextItem(bank, state, config) ?: break
            asked += item
            val p = PlacementCat.params(item)
            val b = p.b + paramNoise * rng.nextGaussian()
            val prob = if (guessOnly) p.c else p.c + (1 - p.c) / (1 + exp(-p.a * (trueTheta - b)))
            val correct = rng.nextDouble() < prob
            val chosen = if (correct) item.correctIndex
            else item.options.indices.filter { it != item.correctIndex }[rng.nextInt(item.options.size - 1)]
            state = state.with(PlacementCat.Response(item.id, chosen))
            assertTrue("runaway test", asked.size <= 60)
        }
        return Run(state, asked)
    }

    // ---------------------------------------------------------------- bank

    @Test fun `bank is large enough and every pillar can be placed`() {
        assertTrue("bank too small for adaptive selection: ${bank.size}", bank.size >= 150)
        assertEquals(bank.size, bank.map { it.id }.toSet().size)
        for (pillar in C1Pillar.entries) {
            val items = bank.filter { it.pillar == pillar }
            assertTrue("$pillar has ${items.size} items", items.size >= 12)
            val tiers = items.map { it.difficultyTier }.toSet()
            assertTrue("$pillar spans only tiers $tiers", tiers.size >= 2)
        }
        assertTrue(bank.all { b -> b.id.none { it == ';' || it == ',' || it == ':' } })
    }

    @Test fun `model drafted items are flagged and real items carry their source`() {
        val real = bank.filter { !it.modelDrafted }
        assertTrue("expected real sourced cloze items in the bank", real.size >= 40)
        real.forEach {
            assertNotNull("${it.id}: real item without source", it.sourceLabel)
            assertTrue("${it.id}: source url", it.sourceUrl.orEmpty().startsWith("https://"))
            assertNotNull("${it.id}: real item with a heuristic difficulty must say so via b", it.betaOverride)
        }
        // Every seed and drafted item must be labelled model-drafted (owner rule 1).
        assertTrue(bank.filter { it.id.startsWith("plc-") }.all { it.modelDrafted })
        assertTrue(bank.filter { it.id.startsWith("gr_") }.all { it.modelDrafted })
    }

    // ---------------------------------------------------------------- state

    @Test fun `state survives encode and decode`() {
        val run = simulate(0.2, seed = 5)
        val back = PlacementCat.State.decode(run.state.encode())
        assertEquals(run.state, back)
        assertEquals(PlacementCat.State(42L), PlacementCat.State.decode(PlacementCat.State(42L).encode()))
    }

    @Test fun `damaged saved state decodes to null`() {
        assertNull(PlacementCat.State.decode(null))
        assertNull(PlacementCat.State.decode(""))
        assertNull(PlacementCat.State.decode("v2;1;a:0"))
        assertNull(PlacementCat.State.decode("v1;notanumber;a:0"))
        assertNull(PlacementCat.State.decode("v1;7;broken"))
        assertNull(PlacementCat.State.decode("v1;7;a:x"))
    }

    @Test fun `a resumed state asks the same next question`() {
        val run = simulate(0.0, seed = 11)
        for (cut in listOf(0, 1, 5, run.asked.size - 1)) {
            val partial = run.state.truncated(cut)
            val resumed = PlacementCat.State.decode(partial.encode())!!
            assertEquals(run.asked[cut].id, PlacementCat.nextItem(bank, resumed)!!.id)
        }
    }

    // ---------------------------------------------------------------- selection

    @Test fun `no item is ever asked twice`() {
        for (theta in listOf(-1.8, -0.6, 0.5, 1.6)) {
            for (seed in 1L..6L) {
                val ids = simulate(theta, seed).asked.map { it.id }
                assertEquals("repeat at theta=$theta seed=$seed", ids.size, ids.toSet().size)
            }
        }
    }

    @Test fun `selection is deterministic and the seed varies the form`() {
        val a = simulate(0.0, seed = 3).asked.map { it.id }
        val b = simulate(0.0, seed = 3).asked.map { it.id }
        assertEquals(a, b)
        val others = (4L..9L).map { simulate(0.0, seed = it).asked.map { x -> x.id } }
        assertTrue("different seeds should give different forms", others.any { it != a })
    }

    @Test fun `pillars are balanced and each gets the minimum evidence`() {
        for (theta in listOf(-1.5, -0.3, 0.8)) {
            for (seed in 1L..5L) {
                val run = simulate(theta, seed)
                val eligible = PlacementCat.assessedBank(bank)
                val available = C1Pillar.entries.associateWith { p -> eligible.count { it.pillar == p } }
                val counts = C1Pillar.entries.associateWith { p -> run.asked.count { it.pillar == p } }
                assertTrue("theta=$theta seed=$seed counts=$counts", counts.all { (pillar, asked) ->
                    asked in minOf(2, available.getValue(pillar))..available.getValue(pillar)
                })
                // A lower count is allowed only after every eligible item for that pillar was used.
                for ((pillar, asked) in counts) if (asked < available.getValue(pillar)) {
                    assertTrue("unbalanced $counts, $pillar still has eligible items", counts.values.max() - asked <= 1)
                }
                assertEquals(setOf("plc-adjn-1", "plc-adjn-2"), run.asked.filter {
                    it.pillar == C1Pillar.ADJEKTIV_NOMEN
                }.map { it.id }.toSet())
                assertTrue(run.asked.none { it.excludeFromAssessment })
            }
        }
    }

    @Test fun `items get harder after a correct answer and easier after a miss`() {
        // Same pillar balance rules apply, so compare the first two answers of the form.
        val first = PlacementCat.nextItem(bank, PlacementCat.State(21))!!
        val right = PlacementCat.State(21).with(PlacementCat.Response(first.id, first.correctIndex))
        val wrongIdx = first.options.indices.first { it != first.correctIndex }
        val wrong = PlacementCat.State(21).with(PlacementCat.Response(first.id, wrongIdx))
        val afterRight = PlacementCat.estimate(bank, right)
        val afterWrong = PlacementCat.estimate(bank, wrong)
        assertTrue(afterRight.theta > afterWrong.theta)
        // Targeting: the next item in the first pillar is nearer the new estimate than the old one was.
        val nextHigh = PlacementCat.nextItem(bank, right)!!
        val nextLow = PlacementCat.nextItem(bank, wrong)!!
        assertTrue(PlacementCat.params(nextHigh).b >= PlacementCat.params(nextLow).b - 1e-9 ||
            nextHigh.pillar != nextLow.pillar)
    }

    @Test fun `information peaks near the item difficulty`() {
        val p = PlacementCat.Params(a = 1.3, b = 0.5, c = 0.25)
        val atB = PlacementCat.information(0.5, p)
        assertTrue(atB > PlacementCat.information(-2.0, p))
        assertTrue(atB > PlacementCat.information(3.0, p))
        assertTrue(PlacementCat.information(0.8, p) > PlacementCat.information(2.5, p))
    }

    // ---------------------------------------------------------------- stopping

    @Test fun `the test respects the minimum and maximum length`() {
        val cfg = PlacementCat.Config()
        for (theta in listOf(-2.0, -0.5, 0.5, 1.8)) {
            for (seed in 1L..8L) {
                val run = simulate(theta, seed, cfg)
                val n = run.asked.size
                assertTrue("n=$n below minItems", n >= cfg.minItems)
                assertTrue("n=$n above maxItems", n <= cfg.maxItems)
                val reason = PlacementCat.stopReason(bank, run.state, cfg)
                assertNotNull(reason)
                if (reason == PlacementCat.StopReason.PRECISION) {
                    assertTrue(PlacementCat.estimate(bank, run.state, cfg).se <= cfg.seTarget + 1e-9)
                }
                if (reason == PlacementCat.StopReason.BUDGET) assertEquals(cfg.maxItems, n)
            }
        }
    }

    @Test fun `it does not stop early while the estimate is imprecise`() {
        val cfg = PlacementCat.Config(minItems = 8, maxItems = 40, seTarget = 0.25)
        val run = simulate(0.3, 2, cfg)
        val est = PlacementCat.estimate(bank, run.state, cfg)
        assertTrue(run.asked.size >= 16)
        assertTrue(est.se <= 0.25 || run.asked.size == 40)
    }

    @Test fun `a tiny bank ends cleanly when it is exhausted`() {
        val tiny = bank.take(5)
        var state = PlacementCat.State(1)
        var guard = 0
        while (true) {
            val item = PlacementCat.nextItem(tiny, state) ?: break
            state = state.with(PlacementCat.Response(item.id, item.correctIndex))
            assertTrue(++guard <= 5)
        }
        assertEquals(PlacementCat.StopReason.BANK_EXHAUSTED, PlacementCat.stopReason(tiny, state))
        assertFalse(PlacementCat.result(tiny, state).calibrated)
    }

    // ---------------------------------------------------------------- convergence

    @Test fun `simulated learners converge to their true band`() {
        val truths = listOf(-1.6, -0.8, -0.1, 0.6, 1.3, 2.0)
        val seeds = 1L..40L
        for (theta in truths) {
            val estimates = seeds.map { PlacementCat.estimate(bank, simulate(theta, it).state).theta }
            val rmse = kotlin.math.sqrt(estimates.map { (it - theta) * (it - theta) }.average())
            val bias = estimates.average() - theta
            val trueBand = PlacementCat.Band.forTheta(theta).ordinal
            val withinOne = estimates.count { abs(PlacementCat.Band.forTheta(it).ordinal - trueBand) <= 1 }
            // The prior (weak B2) pulls the extremes inward, so the edges get a looser bound.
            val limit = if (theta > 1.5 || theta < -1.3) 0.85 else 0.65
            assertTrue("theta=$theta rmse=$rmse", rmse <= limit)
            assertTrue("theta=$theta bias=$bias", abs(bias) <= 0.5)
            assertTrue("theta=$theta only $withinOne/40 within one band", withinOne >= 36)
        }
    }

    @Test fun `estimates are ordered by true ability`() {
        val means = listOf(-1.6, -0.6, 0.4, 1.4).map { theta ->
            (1L..20L).map { PlacementCat.estimate(bank, simulate(theta, it).state).theta }.average()
        }
        for (i in 1 until means.size) assertTrue("means=$means", means[i] > means[i - 1] + 0.3)
    }

    @Test fun `convergence survives item difficulties that are off by a few tenths`() {
        // The shipped difficulties are priors, so the engine must not need them to be exact.
        for (theta in listOf(-1.2, 0.0, 1.0)) {
            val estimates = (1L..30L).map { PlacementCat.estimate(bank, simulate(theta, it, paramNoise = 0.4).state).theta }
            val rmse = kotlin.math.sqrt(estimates.map { (it - theta) * (it - theta) }.average())
            assertTrue("theta=$theta rmse=$rmse", rmse <= 0.85)
        }
    }

    @Test fun `random guessing does not read as a high band`() {
        val estimates = (1L..30L).map {
            PlacementCat.estimate(bank, simulate(0.0, it, guessOnly = true).state)
        }
        assertTrue("guessing mean theta ${estimates.map { it.theta }.average()}", estimates.map { it.theta }.average() < -0.9)
        assertTrue(estimates.count { it.band >= PlacementCat.Band.C1_1 } <= 1)
    }

    @Test fun `band probabilities form a distribution and the band is the posterior mean's band`() {
        val run = simulate(0.5, 9)
        val est = PlacementCat.estimate(bank, run.state)
        assertEquals(1.0, est.bandProbabilities.values.sum(), 1e-6)
        assertEquals(PlacementCat.Band.forTheta(est.theta), est.band)
        assertTrue(est.bandProbabilities.getValue(est.band) >= 0.2)
    }

    // ---------------------------------------------------------------- result for the existing consumers

    @Test fun `result keeps the shape the diagnostic consumers read`() {
        val run = simulate(0.4, 4)
        val result = PlacementCat.result(bank, run.state)
        assertEquals(C1Pillar.entries.size, result.placedPillars.size)
        assertEquals(C1Pillar.entries.toSet(), result.placedPillars.map { it.pillar }.toSet())
        assertTrue(result.calibrated)
        result.placedPillars.forEach {
            assertTrue("${it.pillar} mastery ${it.masteryScore}", it.masteryScore in 25f..95f)
            assertTrue(it.confidenceSigma in 5f..20f)
            assertTrue(it.targetDifficultyTier in 1..4)
            assertEquals(
                PsychometricMathEngine.selectDifficultyTier(it.masteryScore, it.confidenceSigma, currentTier = 2),
                it.targetDifficultyTier
            )
            assertNotNull(it.band)
            assertTrue(it.answered >= 2)
        }
        assertEquals(result.placedPillars.map { it.masteryScore }.average().toFloat(), result.overallGrammarMastery, 1e-3f)
        val cat = result.cat!!
        assertEquals(run.asked.size, cat.answered)
        assertEquals(PlacementCat.Band.forTheta(cat.theta.toDouble()), cat.band)
    }

    @Test fun `stronger learners start with higher mastery than weaker ones`() {
        val weak = PlacementCat.result(bank, simulate(-1.5, 1).state)
        val strong = PlacementCat.result(bank, simulate(1.5, 1).state)
        assertTrue(strong.overallGrammarMastery > weak.overallGrammarMastery + 10f)
        assertTrue(strong.cat!!.band > weak.cat!!.band)
    }

    @Test fun `an unfinished placement is not calibrated`() {
        val first = PlacementCat.nextItem(bank, PlacementCat.State(1))!!
        val one = PlacementCat.State(1).with(PlacementCat.Response(first.id, first.correctIndex))
        assertFalse(PlacementCat.result(bank, one).calibrated)
        assertFalse(PlacementCat.result(bank, PlacementCat.State(1)).calibrated)
    }

    @Test fun `a pillar is shrunk toward the other pillars instead of following one answer`() {
        // One lucky answer in a pillar must not outrank a pillar with consistent evidence.
        val pillar = C1Pillar.RHETORIK
        val lone = bank.filter { it.pillar == pillar }.minByOrNull { PlacementCat.params(it).b }!!
        val others = bank.filter { it.pillar != pillar }
            .filter { PlacementCat.params(it).b < -0.5 }.take(6)
        var state = PlacementCat.State(2)
        others.forEach { state = state.with(PlacementCat.Response(it.id, (it.correctIndex + 1) % it.options.size)) }
        state = state.with(PlacementCat.Response(lone.id, lone.correctIndex))
        val est = PlacementCat.estimate(bank, state)
        val rhet = est.pillars.first { it.pillar == pillar }
        assertTrue("one correct easy item should not lift the pillar far above the learner: ${rhet.theta} vs ${est.theta}",
            rhet.theta < est.theta + 1.0)
        assertNotEquals(0, rhet.answered)
    }

    @Test fun `summary counts real and model drafted answers and carries a band distribution`() {
        val run = simulate(0.3, 8)
        val cat = PlacementCat.result(bank, run.state).cat!!
        assertEquals(run.asked.size, cat.realItems + cat.modelDraftedItems)
        assertEquals(run.asked.count { !it.modelDrafted }, cat.realItems)
        assertEquals(PlacementCat.Band.entries.size, cat.bandProbabilities.size)
        assertEquals(1.0, cat.bandProbabilities.sumOf { it.toDouble() }, 1e-4)
        if (cat.bandProbability >= 0.6f) assertNull(cat.neighbourBand) else assertNotNull(cat.neighbourBand)
    }
}
