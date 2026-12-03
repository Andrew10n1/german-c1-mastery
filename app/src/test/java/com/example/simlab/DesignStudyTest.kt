package com.example.simlab

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Design study: which scheduling policy, scheduler (production custom vs FSRS) and retention feature to build.
 * Simulated learners, real app logic. MODEL-ONLY outcomes; every effect size rests on assumed parameters.
 */
class DesignStudyTest {
    private val loc = java.util.Locale.ROOT
    private fun cap(p: LearnerProfile) = if (p.capacityMinutes < 20) "casual(<20min)" else if (p.capacityMinutes < 45) "typical" else "dedicated(>=45min)"
    private fun att(p: LearnerProfile) = if (p.attendance < 0.6) "irregular" else "regular"
    private val out get() = File(System.getProperty("shsvl.out") ?: "build/shsvl").apply { mkdirs() }

    private fun groups(ps: List<LearnerProfile>): List<Pair<String, List<Int>>> =
        listOf("ALL" to ps.indices.toList()) + ps.indices.groupBy { cap(ps[it]) }.toList() + ps.indices.groupBy { att(ps[it]) }.toList()

    private class Variant(val name: String, val arm: Arm, val cfgMod: (SliceConfig) -> SliceConfig)

    @Test fun policiesAndSchedulers_byLearnerType() {
        val base = SliceConfig(experimentId = "design-policy", learners = 150, populationSeed = 5150L, deckSize = 600, newPerDay = 20)
        val ps = (0 until base.learners).map { LearnerProfile.generate(it, base.populationSeed) }
        val variants = listOf(
            Variant("custom_urgency(current)", Arm.FULL) { it },
            Variant("custom_lowestR", Arm.FULL) { it.copy(ranker = Ranker.LOWEST_R) },
            Variant("custom_nearlyLostFirst", Arm.FULL) { it.copy(ranker = Ranker.NEARLY_LOST_FIRST) },
            Variant("custom_dueFirst_urgency", Arm.FULL) { it.copy(dueFirst = true) },
            Variant("fsrs_lowestR", Arm.FULL) { it.copy(sched = SchedKind.FSRS, ranker = Ranker.LOWEST_R) },
            Variant("fsrs_nearlyLostFirst", Arm.FULL) { it.copy(sched = SchedKind.FSRS, ranker = Ranker.NEARLY_LOST_FIRST) },
            Variant("fsrs_dueFirst_lowestR", Arm.FULL) { it.copy(sched = SchedKind.FSRS, ranker = Ranker.LOWEST_R, dueFirst = true) },
            Variant("fsrs_dueFirst_nearlyLost", Arm.FULL) { it.copy(sched = SchedKind.FSRS, ranker = Ranker.NEARLY_LOST_FIRST, dueFirst = true) },
            Variant("flashcard_baseline", Arm.FLASHCARD) { it }
        )
        val sb = StringBuilder("tau_median_days,variant,group,n,known_words_mean,retention_introduced,delayed_mean,diff_known_vs_current,known_ci_low,known_ci_high,diff_known_vs_flashcard,fc_known_ci_low,fc_known_ci_high,diff_vs_current,ci_low,ci_high,diff_vs_flashcard,fc_ci_low,fc_ci_high,minutes_mean\n")
        for (tau in listOf(3.6, 7.2, 14.4)) {
            val cfg = base.copy(tauMedianDays = tau)
            val res = variants.associate { v -> v.name to ps.map { VocabSrsSlice.runLearner(v.cfgMod(cfg), v.arm, it, null) } }
            val cur = res.getValue("custom_urgency(current)"); val fc = res.getValue("flashcard_baseline")
            for (v in variants) for ((g, idx) in groups(ps)) {
                if (idx.size < 10) continue
                val o = res.getValue(v.name)
                val a = idx.map { o[it].delayedTestScore }
                val k = idx.map { o[it].knownWordsDelayed.toDouble() }
                val c1 = Stats.paired("d", Arm.FULL, Arm.FULL, a, idx.map { cur[it].delayedTestScore })
                val k1 = Stats.paired("k", Arm.FULL, Arm.FULL, k, idx.map { cur[it].knownWordsDelayed.toDouble() })
                val k2 = Stats.paired("k", Arm.FULL, Arm.FLASHCARD, k, idx.map { fc[it].knownWordsDelayed.toDouble() })
                sb.append("$tau,${v.name},$g,${idx.size},%.1f,%.3f,%.4f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.4f,%.1f\n".format(loc,
                    k.average(), idx.map { o[it].retentionIntroduced }.average(), a.average(),
                    k1.meanDiff, k1.ciLow, k1.ciHigh, k2.meanDiff, k2.ciLow, k2.ciHigh, c1.meanDiff, idx.map { o[it].minutes }.average()))
            }
        }
        File(out, "design_policies_by_type.csv").writeText(sb.toString())
        println(sb)
        assertTrue(sb.lines().size > 20)
    }

    @Test fun targetRetentionSweep_fsrsDueFirst() {
        val base = SliceConfig(experimentId = "design-retention", learners = 150, populationSeed = 5150L, deckSize = 600, newPerDay = 20,
            sched = SchedKind.FSRS, ranker = Ranker.LOWEST_R, dueFirst = true)
        val ps = (0 until base.learners).map { LearnerProfile.generate(it, base.populationSeed) }
        val sb = StringBuilder("target_retention,group,n,delayed_mean,minutes_mean\n")
        for (r in listOf(0.72f, 0.80f, 0.85f, 0.90f, 0.95f, 0.97f)) {
            val o = ps.map { VocabSrsSlice.runLearner(base.copy(targetRetention = r), Arm.FULL, it, null) }
            for ((g, idx) in groups(ps)) if (idx.size >= 10)
                sb.append("$r,$g,${idx.size},%.4f,%.1f\n".format(loc, idx.map { o[it].delayedTestScore }.average(), idx.map { o[it].minutes }.average()))
        }
        File(out, "design_target_retention.csv").writeText(sb.toString())
        println(sb)
        assertTrue(sb.lines().size > 10)
    }

    @Test fun targetRetentionSweep_fsrsStopWhenNothingDue() {
        // Anki-style: the session ends when nothing is due, so desired retention changes workload.
        val base = SliceConfig(experimentId = "design-retention-due", learners = 150, populationSeed = 5150L, deckSize = 600, newPerDay = 20, sched = SchedKind.FSRS)
        val ps = (0 until base.learners).map { LearnerProfile.generate(it, base.populationSeed) }
        val sb = StringBuilder("target_retention,group,n,known_words_mean,minutes_mean,words_per_hour\n")
        for (r in listOf(0.72f, 0.80f, 0.85f, 0.90f, 0.95f, 0.97f)) {
            val o = ps.map { VocabSrsSlice.runLearner(base.copy(targetRetention = r), Arm.DUE_ONLY, it, null) }
            for ((g, idx) in groups(ps)) if (idx.size >= 10) {
                val k = idx.map { o[it].knownWordsDelayed.toDouble() }.average(); val m = idx.map { o[it].minutes }.average()
                sb.append("$r,$g,${idx.size},%.1f,%.1f,%.2f\n".format(loc, k, m, k / (m / 60.0)))
            }
        }
        File(out, "design_target_retention_stop_when_done.csv").writeText(sb.toString())
        println(sb)
        assertTrue(sb.lines().size > 10)
    }

    @Test fun lowTimeBudgets() {
        val base = SliceConfig(experimentId = "design-lowtime", learners = 150, populationSeed = 5150L, deckSize = 600, newPerDay = 20)
        val ps = (0 until base.learners).map { LearnerProfile.generate(it, base.populationSeed) }
        val variants = listOf(
            Variant("custom_urgency(current)", Arm.FULL) { it },
            Variant("custom_lowestR", Arm.FULL) { it.copy(ranker = Ranker.LOWEST_R) },
            Variant("fsrs_lowestR", Arm.FULL) { it.copy(sched = SchedKind.FSRS, ranker = Ranker.LOWEST_R) },
            Variant("fsrs_nearlyLost_floor0.2", Arm.FULL) { it.copy(sched = SchedKind.FSRS, ranker = Ranker.NEARLY_LOST_FIRST, forgottenFloor = 0.2) },
            Variant("fsrs_nearlyLost_floor0.4", Arm.FULL) { it.copy(sched = SchedKind.FSRS, ranker = Ranker.NEARLY_LOST_FIRST, forgottenFloor = 0.4) },
            Variant("fsrs_nearlyLost_floor0.6", Arm.FULL) { it.copy(sched = SchedKind.FSRS, ranker = Ranker.NEARLY_LOST_FIRST, forgottenFloor = 0.6) },
            Variant("flashcard_baseline", Arm.FLASHCARD) { it }
        )
        val sb = StringBuilder("minutes_per_day,variant,n,known_words_mean,diff_vs_current,ci_low,ci_high\n")
        for (m in listOf(5.0, 10.0, 15.0, 30.0)) {
            val res = variants.associate { v -> v.name to ps.map { VocabSrsSlice.runLearner(v.cfgMod(base.copy(fixedMinutes = m)), v.arm, it, null) } }
            val cur = res.getValue("custom_urgency(current)")
            for (v in variants) {
                val k = res.getValue(v.name).map { it.knownWordsDelayed.toDouble() }
                val d = Stats.paired("k", Arm.FULL, Arm.FULL, k, cur.map { it.knownWordsDelayed.toDouble() })
                sb.append("$m,${v.name},${ps.size},%.1f,%.2f,%.2f,%.2f\n".format(loc, k.average(), d.meanDiff, d.ciLow, d.ciHigh))
            }
        }
        File(out, "design_low_time.csv").writeText(sb.toString()); println(sb)
        assertTrue(sb.lines().size > 20)
    }

    @Test fun retentionFeatures_60days() {
        val base = SliceConfig(experimentId = "design-features", learners = 300, populationSeed = 8080L, days = 60, deckSize = 800, newPerDay = 15,
            sched = SchedKind.FSRS, ranker = Ranker.LOWEST_R, dueFirst = true)
        val ps = (0 until base.learners).map { LearnerProfile.generate(it, base.populationSeed) }
        val sets = linkedMapOf(
            "none" to emptySet<Feature>(),
            "daily_appointment" to setOf(Feature.DAILY_APPOINTMENT),
            "min_5_session" to setOf(Feature.MIN_5_SESSION),
            "streak_freeze" to setOf(Feature.STREAK_FREEZE),
            "commit_time_slot" to setOf(Feature.COMMIT_SLOT),
            "appointment+min5" to setOf(Feature.DAILY_APPOINTMENT, Feature.MIN_5_SESSION),
            "min5+freeze" to setOf(Feature.MIN_5_SESSION, Feature.STREAK_FREEZE),
            "all_four" to Feature.entries.toSet()
        )
        val res = sets.mapValues { (_, f) -> ps.map { VocabSrsSlice.runLearner(base.copy(features = f), Arm.FULL, it, null) } }
        val none = res.getValue("none")
        val sb = StringBuilder("features,group,n,active_days,d_active,delayed_mean,d_delayed,d_delayed_ci_low,d_delayed_ci_high,quit_share,minutes_mean\n")
        for ((name, o) in res) for ((g, idx) in groups(ps)) {
            if (idx.size < 10) continue
            val dl = Stats.paired("d", Arm.FULL, Arm.FULL, idx.map { o[it].delayedTestScore }, idx.map { none[it].delayedTestScore })
            sb.append("$name,$g,${idx.size},%.1f,%.1f,%.4f,%.4f,%.4f,%.4f,%.2f,%.0f\n".format(loc,
                idx.map { o[it].activeDays }.average(), idx.map { o[it].activeDays - none[it].activeDays }.average(),
                idx.map { o[it].delayedTestScore }.average(), dl.meanDiff, dl.ciLow, dl.ciHigh,
                idx.count { o[it].quit } / idx.size.toDouble(), idx.map { o[it].minutes }.average()))
        }
        File(out, "design_retention_features.csv").writeText(sb.toString())
        println(sb)
        assertTrue(sb.lines().size > 20)
    }
}
