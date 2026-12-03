package com.example.simlab

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Forgotten-floor sweep at low time budgets. Simulated learners, real FSRS code. MODEL-ONLY. */
class FloorSweepTest {
    private val loc = java.util.Locale.ROOT
    private val out get() = File(System.getProperty("shsvl.out") ?: "build/shsvl").apply { mkdirs() }

    @Test fun floorSweep() {
        val base = SliceConfig(experimentId = "floor-sweep", learners = 150, populationSeed = 5150L, deckSize = 600, newPerDay = 20, sched = SchedKind.FSRS, ranker = Ranker.NEARLY_LOST_FIRST)
        val ps = (0 until base.learners).map { LearnerProfile.generate(it, base.populationSeed) }
        val sb = StringBuilder("tau_median_days,minutes_per_day,floor,known_words_mean,diff_vs_fsrs_lowestR,ci_low,ci_high\n")
        for (tau in listOf(3.6, 7.2, 14.4)) for (m in listOf(5.0, 10.0, 15.0, 30.0)) {
            val c = base.copy(fixedMinutes = m, tauMedianDays = tau)
            val ref = ps.map { VocabSrsSlice.runLearner(c.copy(ranker = Ranker.LOWEST_R), Arm.FULL, it, null).knownWordsDelayed.toDouble() }
            for (f in listOf(0.0, 0.4, 0.6, 0.7, 0.8, 0.9)) {
                val k = ps.map { VocabSrsSlice.runLearner(c.copy(forgottenFloor = f), Arm.FULL, it, null).knownWordsDelayed.toDouble() }
                val d = Stats.paired("k", Arm.FULL, Arm.FULL, k, ref)
                sb.append("$tau,$m,$f,%.1f,%.2f,%.2f,%.2f\n".format(loc, k.average(), d.meanDiff, d.ciLow, d.ciHigh))
            }
        }
        File(out, "design_floor_sweep.csv").writeText(sb.toString()); println(sb)
        assertTrue(sb.lines().size > 30)
    }
}
