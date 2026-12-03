package com.example.simlab

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Comeback after a forced absence. Simulated learners, real scheduler code. MODEL-ONLY. */
class BacklogTest {
    private val loc = java.util.Locale.ROOT
    private val out get() = File(System.getProperty("shsvl.out") ?: "build/shsvl").apply { mkdirs() }
    private class V(val name: String, val arm: Arm, val mod: (SliceConfig) -> SliceConfig)

    @Test fun backlogAfterAbsence() {
        val base = SliceConfig(experimentId = "backlog", learners = 150, populationSeed = 5150L, deckSize = 600, newPerDay = 20, days = 60, blackoutStart = 20)
        val ps = (0 until base.learners).map { LearnerProfile.generate(it, base.populationSeed) }
        val vs = listOf(
            V("custom_urgency(current)", Arm.FULL) { it },
            V("fsrs_lowestR", Arm.FULL) { it.copy(sched = SchedKind.FSRS, ranker = Ranker.LOWEST_R) },
            V("fsrs_floor0.7", Arm.FULL) { it.copy(sched = SchedKind.FSRS, ranker = Ranker.NEARLY_LOST_FIRST, forgottenFloor = 0.7) },
            V("fsrs_floor0.7_noNew3d", Arm.FULL) { it.copy(sched = SchedKind.FSRS, ranker = Ranker.NEARLY_LOST_FIRST, forgottenFloor = 0.7, noNewAfterReturnDays = 3) },
            V("fsrs_lowestR_noNew3d", Arm.FULL) { it.copy(sched = SchedKind.FSRS, ranker = Ranker.LOWEST_R, noNewAfterReturnDays = 3) },
            V("flashcard_baseline", Arm.FLASHCARD) { it }
        )
        val sb = StringBuilder("absence_days,variant,n,known_words_mean,diff_vs_current,ci_low,ci_high,quit_share\n")
        for (len in listOf(3, 7, 14, 30)) {
            val res = vs.associate { v -> v.name to ps.map { VocabSrsSlice.runLearner(v.mod(base.copy(blackoutLen = len)), v.arm, it, null) } }
            val cur = res.getValue("custom_urgency(current)")
            for (v in vs) {
                val o = res.getValue(v.name)
                val k = o.map { it.knownWordsDelayed.toDouble() }
                val d = Stats.paired("k", Arm.FULL, Arm.FULL, k, cur.map { it.knownWordsDelayed.toDouble() })
                sb.append("$len,${v.name},${ps.size},%.1f,%.2f,%.2f,%.2f,%.3f\n".format(loc, k.average(), d.meanDiff, d.ciLow, d.ciHigh, o.count { it.activeDays < base.days * 0.3 }.toDouble() / o.size))
            }
        }
        File(out, "backlog_after_absence.csv").writeText(sb.toString()); println(sb)
        assertTrue(sb.lines().size > 20)
    }
}
