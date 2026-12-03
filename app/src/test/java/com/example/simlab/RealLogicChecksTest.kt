package com.example.simlab

import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.DailySessionPlanner
import com.example.domain.engine.PlannerInput
import com.example.domain.engine.PsychometricMathEngine
import com.example.domain.engine.SessionDuration
import com.example.domain.engine.SessionProfile
import com.example.domain.model.C1SkillDomain
import com.example.notification.NotificationPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import java.util.TimeZone

/**
 * LEVEL 1: correctness checks of REAL app logic (SRS, daily planner, reminder scheduling) over many generated inputs.
 * These are software-behaviour checks. They say nothing about learning outcomes.
 */
class RealLogicChecksTest {
    private val DAY = 86_400_000L
    private fun state(s: Float, d: Float, lastMs: Long, reps: Int = 3, lapses: Int = 0) =
        SrsCardStateEntity("c", s, d, reps, lapses, lastMs + (s * DAY).toLong(), 3, lastMs)

    @Test fun srs_retrievabilityNeverIncreasesWithTimeAndStaysInBounds() {
        val rnd = Random(1)
        repeat(2000) {
            val st = state(0.2f + rnd.nextFloat() * 100f, 1f + rnd.nextFloat() * 9f, 0L)
            var prev = 2f
            for (h in 0..400) {
                val r = PsychometricMathEngine.computeCustomSrsRetrievability(st, h * 3_600_000L * 3)
                assertTrue("r=$r out of bounds", r in 0.05f..1.0f)
                assertTrue("retrievability rose: $prev -> $r for $st", r <= prev + 1e-6f)
                prev = r
            }
        }
    }

    @Test fun srs_gradeOrderingAndLapseBookkeeping() {
        val rnd = Random(2)
        repeat(2000) {
            val s = 0.5f + rnd.nextFloat() * 60f
            val st = state(s, 1f + rnd.nextFloat() * 9f, 0L, lapses = rnd.nextInt(3))
            val now = (rnd.nextFloat() * s * 2f * DAY).toLong()
            val n = (1..4).map { PsychometricMathEngine.computeCustomSrsNextState(st, it, now) }
            // Again must not grow stability; better grades never give lower stability than worse grades.
            assertTrue("Again grew stability: ${n[0].stabilityDays} vs $s", n[0].stabilityDays <= s + 1e-4f)
            for (g in 1..3) assertTrue("grade order broken at $g: $n", n[g].stabilityDays >= n[g - 1].stabilityDays - 1e-4f)
            assertEquals(st.lapses + 1, n[0].lapses)
            for (g in 1..3) assertEquals(st.lapses, n[g].lapses)
            for (x in n) {
                assertTrue(x.optimalIntervalDays in 0.2f..120f)
                assertTrue(x.stabilityDays.isFinite() && x.difficulty in 1f..10f)
            }
        }
    }

    @Test fun srs_urgencyIsContinuousInRetrievability() {
        // The code comments claim D-07 removed jumps. Check: no step above 3.0 per 0.001 of retrievability.
        val st = state(5f, 5f, 0L)
        var worst = 0f
        var r = 0.05f
        var prev = PsychometricMathEngine.computeCustomSrsUrgency(st, r)
        while (r < 1.0f) {
            r += 0.001f
            val u = PsychometricMathEngine.computeCustomSrsUrgency(st, r)
            worst = maxOf(worst, kotlin.math.abs(u - prev)); prev = u
        }
        println("SHSVL worst urgency step per 0.001 r = $worst")
        assertTrue("urgency jump $worst", worst < 3.0f)
    }

    @Test fun planner_budgetsAlwaysSumToTargetForEveryProfileAndMinute() {
        for (profile in SessionProfile.entries) for (m in 1..60) {
            val b = DailySessionPlanner.phaseBudgets(profile, SessionDuration.fromMinutes(m), m)
            assertEquals("profile=$profile minutes=$m budgets=$b", m, b.values.sum())
            assertTrue(b.values.all { it >= 0 })
        }
    }

    @Test fun planner_weakestEvidencedSkillBecomesPrimary() {
        for (skill in listOf(C1SkillDomain.LISTENING, C1SkillDomain.SPEAKING, C1SkillDomain.WRITING)) {
            val input = PlannerInput(
                weaknessScores = mapOf(skill to 0.9f), weaknessEvidenceCounts = mapOf(skill to 3),
                weeklyProfile = SessionProfile.BALANCED
            )
            assertEquals(skill, DailySessionPlanner.primarySkill(input))
        }
        // A single observation is halved (do-not-overcorrect rule): 0.6 backed by n=1 must not beat 0.7 backed by n=3.
        // (The weekly-profile bonus gives one other skill +0.15, so the margin is chosen to clear it.)
        val a = PlannerInput(
            weaknessScores = mapOf(C1SkillDomain.LISTENING to 0.6f, C1SkillDomain.WRITING to 0.7f),
            weaknessEvidenceCounts = mapOf(C1SkillDomain.LISTENING to 1, C1SkillDomain.WRITING to 3))
        assertEquals(C1SkillDomain.WRITING, DailySessionPlanner.primarySkill(a))
    }

    @Test fun reminder_scheduledHourIsNeverInQuietHoursAndWithinOneDay() {
        val saved = TimeZone.getDefault()
        try {
            for (tz in listOf("UTC", "Europe/Berlin", "America/New_York")) {
                TimeZone.setDefault(TimeZone.getTimeZone(tz))
                for (start in 0..23) for (end in 0..23) for (h in 0..23) {
                    val p = NotificationPreferences(true, h, 0, start, end)
                    val now = 1_800_000_000_000L + (h * 977L + start * 31L + end) * 60_000L
                    val delay = p.calculateInitialDelayMillis(now)
                    assertTrue("delay $delay tz=$tz $p", delay in 0..(25L * 3_600_000L))
                    val fireHour = java.util.Calendar.getInstance().apply { timeInMillis = now + delay }.get(java.util.Calendar.HOUR_OF_DAY)
                    // If quiet hours cover the whole day (start==end is empty by the code's rule) skip the check.
                    val allQuiet = (0..23).all { p.isQuietHour(it) }
                    if (!allQuiet) assertTrue("fires in quiet hour $fireHour tz=$tz $p", !p.isQuietHour(fireHour))
                }
            }
        } finally { TimeZone.setDefault(saved) }
    }
}
