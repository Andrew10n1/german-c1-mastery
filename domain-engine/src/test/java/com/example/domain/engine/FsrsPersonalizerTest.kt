package com.example.domain.engine

import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 7 Dec 2026, Instinct: simulated-log checks for the staged FSRS personalizer. */
class FsrsPersonalizerTest {
    private val day = 86_400_000L

    /** Simulated learner whose true memory follows [truth]; returns about [n] reviews. */
    private fun simulate(truth: FsrsWeights, n: Int, seed: Long): List<FsrsPersonalizer.Review> {
        val rnd = Random(seed)
        val cards = 40
        val out = ArrayList<FsrsPersonalizer.Review>()
        val stab = FloatArray(cards) { -1f }
        val diff = FloatArray(cards) { 5f }
        val last = LongArray(cards)
        val due = LongArray(cards) { (rnd.nextInt(10) * day) }
        var guard = 0
        while (out.size < n && guard++ < n * 50) {
            val c = (0 until cards).minByOrNull { due[it] }!!
            val t = due[c]
            val first = stab[c] < 0f
            val elapsed = if (first) 0f else (t - last[c]).toFloat() / day
            val p = if (first) 0.6f else FsrsScheduler.retrievability(stab[c], elapsed)
            val recalled = rnd.nextFloat() < p
            val grade = if (!recalled) 1 else when (rnd.nextInt(10)) { 0 -> 4; 1 -> 2; else -> 3 }
            out += FsrsPersonalizer.Review("c$c", t, grade)
            val nx = FsrsScheduler.next(if (first) null else stab[c], if (first) null else diff[c], grade, elapsed, 0.9f, truth)
            stab[c] = nx.stabilityDays
            diff[c] = nx.difficulty
            last[c] = t
            due[c] = t + (nx.intervalDays * day * (0.8 + 0.6 * rnd.nextDouble())).toLong().coerceAtLeast(day / 4)
        }
        return out
    }

    @Test fun stagesFollowReviewCount() {
        assertEquals(FsrsPersonalizer.Stage.NONE, FsrsPersonalizer.stageFor(99))
        assertEquals(FsrsPersonalizer.Stage.LIGHT, FsrsPersonalizer.stageFor(100))
        assertEquals(FsrsPersonalizer.Stage.MEDIUM, FsrsPersonalizer.stageFor(200))
        assertEquals(FsrsPersonalizer.Stage.FULL, FsrsPersonalizer.stageFor(400))
    }

    @Test fun underThresholdKeepsDefaults() {
        val r = FsrsPersonalizer.personalize(simulate(FsrsWeights.DEFAULT, 80, 1), FsrsWeights.DEFAULT)
        assertTrue(!r.accepted)
        assertEquals(FsrsWeights.DEFAULT, r.weights)
    }

    @Test fun smallDataNeverWorseThanDefaultsOnHeldOut() {
        // 30 simulated learners, matched and mismatched memory, 100-250 reviews.
        val truths = listOf(
            FsrsWeights.DEFAULT,
            FsrsWeights.DEFAULT.copy(initS1 = 0.2f, initS2 = 0.4f, initS3 = 1.2f, initS4 = 2.9f),
            FsrsWeights.DEFAULT.copy(growth = 1.0f)
        )
        var accepted = 0
        for (seed in 1L..30L) {
            val truth = truths[(seed % 3).toInt()]
            val n = 100 + (seed.toInt() % 4) * 50
            val log = simulate(truth, n, seed)
            val r = FsrsPersonalizer.personalize(log, FsrsWeights.DEFAULT)
            val split = (log.size * 0.7).toInt()
            val cur = FsrsPersonalizer.logLoss(log, FsrsWeights.DEFAULT, split)
            val fin = FsrsPersonalizer.logLoss(log, r.weights, split)
            assertTrue("seed $seed worse: $fin > $cur (${r.reason})", fin <= cur + 1e-9)
            if (r.accepted) accepted++
        }
        println("small-data personalizer: accepted $accepted/30, never worse on held-out")
    }

    @Test fun mismatchedLearnerImprovesAtFullStage() {
        val truth = FsrsWeights.DEFAULT.copy(initS1 = 0.2f, initS2 = 0.4f, initS3 = 1.0f, initS4 = 2.5f, growth = 1.2f)
        val log = simulate(truth, 600, 7)
        val r = FsrsPersonalizer.personalize(log, FsrsWeights.DEFAULT)
        println("full stage: ${r.reason}")
        assertTrue(r.reason, r.accepted)
        assertTrue(r.candidateHeldOutLoss < r.currentHeldOutLoss)
    }

    @Test fun matchedLearnerKeepsWeightsWithinBounds() {
        val log = simulate(FsrsWeights.DEFAULT, 500, 11)
        val r = FsrsPersonalizer.personalize(log, FsrsWeights.DEFAULT)
        val w = r.weights
        assertTrue(w.lapseFactor in 0.3f..3.0f && w.hardPenalty in 0.05f..0.95f && w.easyBonus in 1.1f..5.0f)
    }

    @Test fun defaultWeightsAreFsrs45Defaults() {
        // 12 Dec 2026: FSRS-4.5 published defaults (w0, w3, w8; lapseFactor 1 = unscaled post-lapse formula).
        val w = FsrsWeights.DEFAULT
        assertEquals(0.4872f, w.initS1, 0f); assertEquals(13.8206f, w.initS4, 0f)
        assertEquals(1.0f, w.lapseFactor, 0f)
        assertEquals(Math.exp(1.6474).toFloat(), w.growth, 1e-3f)
    }
}
