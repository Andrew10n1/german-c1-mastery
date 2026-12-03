package com.example.simlab

import com.example.notification.NotificationPreferences
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * LEVEL 2: design behaviour across learner types, production scheduler vs a plain flashcard baseline.
 * "Simulated learners, real app logic." Modelled outcomes only. Effect sizes depend on assumed memory and behaviour
 * parameters (ParameterRegistry). Learners are seeded draws from one assumed population, not independent humans.
 */
class LearnerTypeStudyTest {
    private fun capacityClass(p: LearnerProfile) = when {
        p.capacityMinutes < 20 -> "casual(<20min)"
        p.capacityMinutes < 45 -> "typical(20-45min)"
        else -> "dedicated(>=45min)"
    }
    private fun attendanceClass(p: LearnerProfile) = if (p.attendance < 0.6) "irregular(<0.6)" else "regular(>=0.6)"

    @Test fun productionSchedulerVsFlashcard_byLearnerType() {
        val cfg = SliceConfig(experimentId = "level2-types", learners = 300, populationSeed = 424242L)
        val profiles = (0 until cfg.learners).map { LearnerProfile.generate(it, cfg.populationSeed) }
        val full = profiles.map { VocabSrsSlice.runLearner(cfg, Arm.FULL, it, null) }
        val flash = profiles.map { VocabSrsSlice.runLearner(cfg, Arm.FLASHCARD, it, null) }
        val sb = StringBuilder("group,n,metric,full_mean,flashcard_mean,diff,ci_low,ci_high,share_full_strictly_better\n")
        fun add(name: String, idx: List<Int>) {
            if (idx.size < 10) return
            for ((metric, f) in listOf<Pair<String, (LearnerOutcome) -> Double>>("delayed_test" to { it.delayedTestScore }, "true_recall_day30" to { it.immediateTrueRecall })) {
                val a = idx.map { f(full[it]) }; val b = idx.map { f(flash[it]) }
                val c = Stats.paired(metric, Arm.FULL, Arm.FLASHCARD, a, b)
                sb.append("$name,${idx.size},$metric,%.4f,%.4f,%.4f,%.4f,%.4f,%.2f\n".format(java.util.Locale.ROOT, a.average(), b.average(), c.meanDiff, c.ciLow, c.ciHigh, c.shareBaselineBetter))
            }
        }
        add("ALL", profiles.indices.toList())
        for (g in profiles.indices.groupBy { capacityClass(profiles[it]) }) add(g.key, g.value)
        for (g in profiles.indices.groupBy { attendanceClass(profiles[it]) }) add(g.key, g.value)
        for (g in profiles.indices.groupBy { profiles[it].archetypeWeights.maxBy { e -> e.value }.key.name }) add("dominant:" + g.key, g.value)
        val out = File(System.getProperty("shsvl.out") ?: "build/shsvl").apply { mkdirs() }
        File(out, "level2_scheduler_vs_flashcard_by_type.csv").writeText(sb.toString())
        println(sb)
        assertTrue(sb.lines().size > 3)
    }

    @Test fun sensitivity_deckSizeAndNewCardRate() {
        val sb = StringBuilder("deck,new_per_day,n,full_delayed,flashcard_delayed,diff,ci_low,ci_high,share_full_better,share_tied\n")
        for ((deck, newPer) in listOf(200 to 10, 600 to 20, 1500 to 30)) {
            val cfg = SliceConfig(experimentId = "level2-sens", learners = 100, populationSeed = 424242L, deckSize = deck, newPerDay = newPer)
            val ps = (0 until cfg.learners).map { LearnerProfile.generate(it, cfg.populationSeed) }
            val a = ps.map { VocabSrsSlice.runLearner(cfg, Arm.FULL, it, null).delayedTestScore }
            val b = ps.map { VocabSrsSlice.runLearner(cfg, Arm.FLASHCARD, it, null).delayedTestScore }
            val c = Stats.paired("delayed_test", Arm.FULL, Arm.FLASHCARD, a, b)
            val ties = a.indices.count { a[it] == b[it] } / a.size.toDouble()
            sb.append("$deck,$newPer,${a.size},%.4f,%.4f,%.4f,%.4f,%.4f,%.2f,%.2f\n".format(java.util.Locale.ROOT, a.average(), b.average(), c.meanDiff, c.ciLow, c.ciHigh, c.shareBaselineBetter, ties))
        }
        val out = File(System.getProperty("shsvl.out") ?: "build/shsvl").apply { mkdirs() }
        File(out, "level2_sensitivity_deck.csv").writeText(sb.toString())
        println(sb)
        assertTrue(sb.lines().size > 3)
    }

    @Test fun reminderSettings_changeAttendance_realSchedulingCode() {
        val base = SliceConfig(experimentId = "level2-reminders", learners = 200, populationSeed = 99L)
        val configs = mapOf(
            "off" to null,
            "19:00 default" to NotificationPreferences(),
            "03:00 (inside quiet hours, real code moves it)" to NotificationPreferences(reminderHour = 3),
            "22:30 (inside quiet hours, real code moves it)" to NotificationPreferences(reminderHour = 22, reminderMinute = 30)
        )
        val sb = StringBuilder("config,delivery_hour_real_code,mean_active_days,mean_delayed_test\n")
        for ((name, pref) in configs) {
            val o = VocabSrsSlice.run(base.copy(reminder = pref), Arm.FULL, null)
            val hour = pref?.let { Reminders.deliveryHour(it).toString() } ?: "none"
            sb.append("\"$name\",$hour,%.2f,%.4f\n".format(java.util.Locale.ROOT, o.map { it.activeDays }.average(), o.map { it.delayedTestScore }.average()))
        }
        val out = File(System.getProperty("shsvl.out") ?: "build/shsvl").apply { mkdirs() }
        File(out, "level2_reminder_configs.csv").writeText(sb.toString())
        println(sb)
        assertTrue(sb.lines().size > 3)
    }
}
