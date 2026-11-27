package com.example

import com.example.domain.engine.DailySessionPlanner
import com.example.domain.engine.StintSequenceOptimizer
import com.example.domain.engine.SessionDuration
import com.example.domain.engine.SessionPhase
import com.example.domain.engine.SessionProfile
import com.example.domain.engine.PlannerInput
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailySessionPlannerTest {

    @Test fun `seven-phase loop order is correct`() {
        assertEquals(
            listOf(
                SessionPhase.DISCOVER, SessionPhase.INPUT, SessionPhase.LANGUAGE,
                SessionPhase.LISTEN, SessionPhase.PRODUCE, SessionPhase.REFINE, SessionPhase.RETAIN
            ),
            SessionPhase.LOOP
        )
    }

    @Test fun `standard 35 minute session budgets sum to 35`() {
        val budgets = DailySessionPlanner.phaseBudgets(SessionProfile.BALANCED, SessionDuration.STANDARD_35)
        assertEquals(35, budgets.values.sum())
        assertEquals(3, budgets[SessionPhase.DISCOVER])
        assertEquals(7, budgets[SessionPhase.INPUT])
        assertEquals(5, budgets[SessionPhase.LANGUAGE])
        assertEquals(6, budgets[SessionPhase.LISTEN])
        assertEquals(8, budgets[SessionPhase.PRODUCE])
        assertEquals(3, budgets[SessionPhase.REFINE])
        assertEquals(3, budgets[SessionPhase.RETAIN])
    }

    @Test fun `every standard profile reserves retrieval time`() {
        SessionProfile.entries.forEach { profile ->
            val budgets = DailySessionPlanner.phaseBudgets(profile, SessionDuration.STANDARD_35)
            assertEquals("$profile retrieval allocation", 3, budgets[SessionPhase.RETAIN])
            assertEquals(35, budgets.values.sum())
        }
        val quick = DailySessionPlanner.phaseBudgets(SessionProfile.BALANCED, SessionDuration.QUICK_15)
        assertEquals(1, quick[SessionPhase.RETAIN])

        SessionProfile.entries.forEach { profile ->
            val tenMinute = DailySessionPlanner.phaseBudgets(
                profile, SessionDuration.fromMinutes(10), 10
            )
            assertTrue("$profile keeps a retrieval allocation at 10 minutes",
                (tenMinute[SessionPhase.RETAIN] ?: 0) > 0)
        }
        SessionProfile.entries.forEach { profile ->
            (7..14).forEach { target ->
                val short = DailySessionPlanner.phaseBudgets(
                    profile, SessionDuration.fromMinutes(target), target
                )
                assertTrue("$profile @ $target includes every phase when seven minutes are available",
                    SessionPhase.LOOP.all { (short[it] ?: 0) > 0 })
                assertEquals(target, short.values.sum())
            }
        }
    }

    @Test fun `twenty minute session uses its chosen focus profile rather than quick loop`() {
        val duration = SessionDuration.fromMinutes(20)
        val listening = DailySessionPlanner.phaseBudgets(
            SessionProfile.LISTENING, duration, 20
        )
        assertTrue((listening[SessionPhase.LISTEN] ?: 0) > 0)
        assertEquals(20, listening.values.sum())
    }

    @Test fun `phase budgets honor exact target minutes between presets`() {
        SessionProfile.entries.forEach { profile ->
            listOf(5, 10, 12, 15, 20, 25, 35, 42, 45, 60).forEach { target ->
                val duration = SessionDuration.fromMinutes(target)
                val budgets = DailySessionPlanner.phaseBudgets(profile, duration, target)
                assertEquals("$profile @ $target minutes", target, budgets.values.sum())
                assertTrue(budgets.values.all { it >= 0 })
            }
        }
    }

    @Test fun `optimizer respects 60-minute requests and coach adjustments within supported bounds`() {
        assertEquals(60, StintSequenceOptimizer.resolveGoalMinutes(60, 0))
        assertEquals(60, StintSequenceOptimizer.resolveGoalMinutes(55, 10))
        assertEquals(45, StintSequenceOptimizer.resolveGoalMinutes(35, 10))
        assertEquals(5, StintSequenceOptimizer.resolveGoalMinutes(10, -20))
    }

    @Test fun `every profile at every duration sums exactly to its minutes`() {
        SessionProfile.entries.forEach { profile ->
            SessionDuration.entries.forEach { duration ->
                val sum = DailySessionPlanner.phaseBudgets(profile, duration).values.sum()
                assertEquals("$profile @ $duration should sum to ${duration.minutes}", duration.minutes, sum)
            }
        }
    }

    @Test fun `listening focused profile gives listening more time than reading`() {
        val b = DailySessionPlanner.phaseBudgets(SessionProfile.LISTENING, SessionDuration.STANDARD_35)
        assertTrue("listen ${b[SessionPhase.LISTEN]} > read ${b[SessionPhase.INPUT]}", (b[SessionPhase.LISTEN] ?: 0) > (b[SessionPhase.INPUT] ?: 0))
    }

    @Test fun `speaking focused profile gives production the most time`() {
        val b = DailySessionPlanner.phaseBudgets(SessionProfile.SPEAKING, SessionDuration.STANDARD_35)
        assertEquals(35, b.values.sum())
        val produce = b[SessionPhase.PRODUCE] ?: 0
        val rest = b.filterKeys { it != SessionPhase.PRODUCE }.values.maxOrNull() ?: 0
        assertTrue("produce $produce must exceed every other phase (max $rest)", produce > rest)
    }

    @Test fun `quick 15 minute session has a complete loop`() {
        val b = DailySessionPlanner.phaseBudgets(SessionProfile.BALANCED, SessionDuration.QUICK_15)
        assertEquals(15, b.values.sum())
        assertTrue("has input", (b[SessionPhase.INPUT] ?: 0) > 0)
        assertTrue("has language", (b[SessionPhase.LANGUAGE] ?: 0) > 0)
        assertTrue("has produce", (b[SessionPhase.PRODUCE] ?: 0) > 0)
        assertTrue("has refine", (b[SessionPhase.REFINE] ?: 0) > 0)
        assertTrue("has retain", (b[SessionPhase.RETAIN] ?: 0) > 0)
    }

    @Test fun `single poor listening result does not overcorrect`() {
        // One weak observation vs recurring weak observation: recurring must win.
        val once = PlannerInput(
            weaknessScores = mapOf(C1SkillDomain.LISTENING to 0.4f),
            weaknessEvidenceCounts = mapOf(C1SkillDomain.LISTENING to 1)
        )
        val recurring = PlannerInput(
            weaknessScores = mapOf(C1SkillDomain.LISTENING to 1f),
            weaknessEvidenceCounts = mapOf(C1SkillDomain.LISTENING to 3)
        )
        val weekly = PlannerInput(weeklyProfile = SessionProfile.SPEAKING)
        // With one observation listening loses to a weekly speaking emphasis; with
        // three recurring observations the adaptive override kicks in.
        assertEquals(C1SkillDomain.SPEAKING, DailySessionPlanner.primarySkill(once.copy(weeklyProfile = SessionProfile.SPEAKING)))
        assertEquals(C1SkillDomain.LISTENING, DailySessionPlanner.primarySkill(recurring.copy(weeklyProfile = SessionProfile.SPEAKING)))
        // weekly variable kept for readability of the scenario
        assertEquals(SessionProfile.SPEAKING, weekly.weeklyProfile)
    }

    @Test fun `build produces one connected blueprint with anchor`() {
        val bp = DailySessionPlanner.build(
            topic = "Warum vergeht die Zeit im Alter schneller?",
            anchorId = "rp_psychology_07",
            anchorType = "C1ReadingPassage",
            input = PlannerInput(duration = SessionDuration.STANDARD_35),
            reviewItemIds = listOf("w1", "w2")
        )
        assertEquals(7, bp.phases.size)
        assertEquals(35, bp.totalMinutes)
        assertEquals("rp_psychology_07", bp.anchorId)
        assertEquals(listOf("w1", "w2"), bp.reviewItemIds)
        assertTrue(bp.phases.any { it.anchorRef == "rp_psychology_07" })
        assertTrue(bp.objectiveDe.contains("Zeit"))
    }

    @Test fun `declared topic interests do not masquerade as reading or listening skill evidence`() {
        assertEquals(emptyMap<String, Float>(), DailySessionPlanner.interestScoresFor(emptySet()))
        // Any declared topic is a content preference. It must not create generic
        // Reading/Listening skill scores; those are measured from learner evidence.
        assertEquals(
            emptyMap<String, Float>(),
            DailySessionPlanner.interestScoresFor(setOf("Technologie", "Kultur", "Motorsport"))
        )
        val input = PlannerInput(
            weaknessScores = mapOf(C1SkillDomain.SPEAKING to 1f),
            weaknessEvidenceCounts = mapOf(C1SkillDomain.SPEAKING to 3),
            interestScores = DailySessionPlanner.interestScoresFor(setOf("Technologie"))
        )
        assertEquals(C1SkillDomain.SPEAKING, DailySessionPlanner.primarySkill(input))
    }

    @Test fun `unanchored blueprint does not claim authentic source material`() {
        val bp = DailySessionPlanner.build(
            topic = "Verfügbare C1-Materialien",
            anchorId = "session_anchor",
            anchorType = "UnanchoredSession",
            input = PlannerInput(duration = SessionDuration.STANDARD_35)
        )
        assertTrue(bp.phases.all { it.anchorRef == null })
        assertTrue(bp.objectiveDe.contains("verfügbaren C1-Materialien"))
        assertTrue(bp.phases.first { it.phase == SessionPhase.INPUT }.objectiveDe.contains("Verfügbares C1-Material"))
        assertTrue(bp.phases.first { it.phase == SessionPhase.LISTEN }.objectiveDe.contains("Verfügbare Hörmaterialien"))
    }

    @Test fun `weekly rhythm maps to the right profiles`() {
        assertEquals(SessionProfile.SPRACHGEFUEHL, SessionProfile.forWeekday(java.util.Calendar.MONDAY))
        assertEquals(SessionProfile.LISTENING, SessionProfile.forWeekday(java.util.Calendar.TUESDAY))
        assertEquals(SessionProfile.SPEAKING, SessionProfile.forWeekday(java.util.Calendar.WEDNESDAY))
        assertEquals(SessionProfile.WRITING, SessionProfile.forWeekday(java.util.Calendar.FRIDAY))
    }
}
