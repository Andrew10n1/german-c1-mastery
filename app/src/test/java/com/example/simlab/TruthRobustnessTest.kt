package com.example.simlab

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** How fragile is the forgotten-floor result to the assumed truth model? Simulated learners, real FSRS code. MODEL-ONLY. */
class TruthRobustnessTest {
    private val loc = java.util.Locale.ROOT
    private val out get() = File(System.getProperty("shsvl.out") ?: "build/shsvl").apply { mkdirs() }

    @Test fun floorVsTruthModel() {
        val base = SliceConfig(experimentId = "truth-robust", learners = 120, populationSeed = 5150L, deckSize = 600, newPerDay = 20, sched = SchedKind.FSRS)
        val ps = (0 until base.learners).map { LearnerProfile.generate(it, base.populationSeed) }
        val sb = StringBuilder("fail_factor,gain_slope,minutes_per_day,floor0.7_known,lowestR_known,diff,ci_low,ci_high\n")
        try {
            for (ff in listOf(0.2, 0.4, 0.7, 0.9)) for (gs in listOf(0.8, 1.6, 2.4)) for (m in listOf(10.0, 30.0)) {
                TrueTrace.failFactor = ff; TrueTrace.gainSlope = gs
                val c = base.copy(fixedMinutes = m)
                val a = ps.map { VocabSrsSlice.runLearner(c.copy(ranker = Ranker.NEARLY_LOST_FIRST, forgottenFloor = 0.7), Arm.FULL, it, null).knownWordsDelayed.toDouble() }
                val b = ps.map { VocabSrsSlice.runLearner(c.copy(ranker = Ranker.LOWEST_R), Arm.FULL, it, null).knownWordsDelayed.toDouble() }
                val d = Stats.paired("k", Arm.FULL, Arm.FULL, a, b)
                sb.append("$ff,$gs,$m,%.1f,%.1f,%.2f,%.2f,%.2f\n".format(loc, a.average(), b.average(), d.meanDiff, d.ciLow, d.ciHigh))
            }
        } finally { TrueTrace.failFactor = 0.4; TrueTrace.gainSlope = 1.6 }
        File(out, "floor_truth_robustness.csv").writeText(sb.toString()); println(sb)
        assertTrue(sb.lines().size > 20)
    }
}
