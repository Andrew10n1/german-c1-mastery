package com.example.simlab

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Sensitivity of the level-2 conclusion (production ranking minus flashcard baseline, delayed test) to assumed memory
 * half-life, review pace and the scheduler's target retention. Simulated learners, real app logic. Model-only.
 */
class SensitivitySweepTest {
    private fun cap(p: LearnerProfile) = if (p.capacityMinutes < 20) "casual" else if (p.capacityMinutes < 45) "typical" else "dedicated"

    @Test fun sweep() {
        val base = SliceConfig(experimentId = "sweep", learners = 120, populationSeed = 777L, deckSize = 600, newPerDay = 20)
        val ps = (0 until base.learners).map { LearnerProfile.generate(it, base.populationSeed) }
        val sb = StringBuilder("factor,value,group,n,full_delayed,flashcard_delayed,diff,ci_low,ci_high\n")
        fun cell(factor: String, value: String, cfg: SliceConfig, arm: Arm = Arm.FULL) {
            val a = ps.map { VocabSrsSlice.runLearner(cfg, arm, it, null).delayedTestScore }
            val b = ps.map { VocabSrsSlice.runLearner(cfg, Arm.FLASHCARD, it, null).delayedTestScore }
            for ((g, idx) in listOf("ALL" to ps.indices.toList()) + ps.indices.groupBy { cap(ps[it]) }.toList()) {
                if (idx.size < 10) continue
                val c = Stats.paired("d", Arm.FULL, Arm.FLASHCARD, idx.map { a[it] }, idx.map { b[it] })
                sb.append("$factor,$value,$g,${idx.size},%.4f,%.4f,%.4f,%.4f,%.4f\n".format(java.util.Locale.ROOT, idx.map { a[it] }.average(), idx.map { b[it] }.average(), c.meanDiff, c.ciLow, c.ciHigh))
            }
        }
        for (t in listOf(3.6, 7.2, 14.4)) cell("tau_median_days", t.toString(), base.copy(tauMedianDays = t))
        for (s in listOf(8.0, 12.0, 20.0)) cell("seconds_per_review", s.toString(), base.copy(secondsPerReview = s))
        // Target retention only affects the due rule and stored intervals, so it is swept on the DUE_ONLY arm (FULL ignores due dates).
        for (r in listOf(0.72f, 0.80f, 0.90f, 0.97f)) cell("target_retention_due_only", r.toString(), base.copy(targetRetention = r), Arm.DUE_ONLY)
        val out = File(System.getProperty("shsvl.out") ?: "build/shsvl").apply { mkdirs() }
        File(out, "level2_sensitivity_sweep.csv").writeText(sb.toString())
        println(sb)
        assertTrue(sb.lines().size > 10)
    }
}
