package com.example

import com.example.domain.engine.DailySessionPlanner
import com.example.domain.engine.PlanReasonKind
import com.example.domain.engine.PlannerInput
import com.example.domain.engine.SessionDuration
import com.example.domain.engine.SessionPhase
import com.example.domain.engine.SessionProfile
import com.example.domain.model.C1SkillDomain
import com.example.ui.screens.additionalReasonLabel
import com.example.ui.screens.whyTodayModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 9 Dec 2026 (why-today): structured planner reasons and the Hörbuch day rule. Pure JVM. */
class DailySessionPlannerWhyTest {

    private fun build(input: PlannerInput) =
        DailySessionPlanner.build("Thema", "a1", "C1ReadingPassage", input)

    @Test
    fun weaknessReasonCarriesRealNumbersAndPhase() {
        val plan = build(
            PlannerInput(
                weaknessScores = mapOf(C1SkillDomain.LISTENING to 0.6f),
                weaknessEvidenceCounts = mapOf(C1SkillDomain.LISTENING to 3),
                dueSrsCount = 12, dueSrsRatio = 0.2f
            )
        )
        assertEquals(C1SkillDomain.LISTENING, plan.primarySkill)
        val weak = plan.reasons.first { it.kind == PlanReasonKind.WEAKNESS }
        assertEquals(SessionPhase.LISTEN, weak.phase)
        assertEquals(listOf(60, 3), weak.numbers)
        assertTrue(weak.textDe.contains("60 %") && weak.textDe.contains("3 Beobachtungen"))
        val due = plan.reasons.first { it.kind == PlanReasonKind.DUE_REVIEWS }
        assertEquals(SessionPhase.RETAIN, due.phase)
        assertTrue(due.textDe.startsWith("12 Karten"))
        val budget = plan.reasons.first { it.kind == PlanReasonKind.PHASE_BUDGET }
        assertEquals(plan.phases.first { it.phase == SessionPhase.LISTEN }.minutes, budget.numbers[0])
        assertEquals(plan.totalMinutes, budget.numbers[1])
    }

    @Test
    fun singleObservationIsLabelledAsHalfWeight() {
        val plan = build(
            PlannerInput(
                weeklyProfile = SessionProfile.WRITING,
                weaknessScores = mapOf(C1SkillDomain.WRITING to 0.8f),
                weaknessEvidenceCounts = mapOf(C1SkillDomain.WRITING to 1)
            )
        )
        val weak = plan.reasons.first { it.kind == PlanReasonKind.WEAKNESS }
        assertTrue(weak.textDe.contains("zählt nur halb"))
    }

    @Test
    fun noEvidenceMeansNoInventedReasons() {
        val plan = build(PlannerInput(weeklyProfile = SessionProfile.BALANCED))
        assertTrue(plan.reasons.none { it.kind == PlanReasonKind.WEAKNESS || it.kind == PlanReasonKind.DUE_REVIEWS })
        assertTrue(plan.reasons.none { it.kind == PlanReasonKind.RECENT_PERFORMANCE })
    }

    @Test
    fun interestsNeverAppearAsReason() {
        val plan = build(PlannerInput(interestScores = mapOf("fussball" to 1f)))
        assertTrue(plan.reasons.none { it.textDe.contains("fussball", ignoreCase = true) })
        assertEquals(plan.primarySkill, DailySessionPlanner.primarySkill(PlannerInput()))
    }

    @Test
    fun hoerbuchStintOnlyOnListeningDayAfterGap() {
        val l = SessionProfile.LISTENING
        val skill = C1SkillDomain.LISTENING
        assertNull(DailySessionPlanner.hoerbuchStint(l, skill, 11, 2))
        assertEquals(5, DailySessionPlanner.hoerbuchStint(l, skill, 11, 3)?.minutes)
        assertEquals(4, DailySessionPlanner.hoerbuchStint(l, skill, 4, 9)?.minutes)
        assertNotNull(DailySessionPlanner.hoerbuchStint(l, skill, 6, null))
        assertNull(DailySessionPlanner.hoerbuchStint(l, skill, 2, null))
        assertNull(DailySessionPlanner.hoerbuchStint(SessionProfile.READING, C1SkillDomain.READING, 11, 30))
        assertNull(DailySessionPlanner.hoerbuchStint(l, skill, 11, 30, available = false))
    }

    /** 12 Dec 2026: the everyday-speech drill takes the Produce minutes shadowing leaves, on speaking days only. */
    @Test
    fun alltagStintUsesTheProduceMinutesShadowingLeaves() {
        val sp = SessionProfile.SPEAKING
        val stint = DailySessionPlanner.alltagStint(sp, C1SkillDomain.SPEAKING, 15, shadowMinutes = 5, dueCount = 4)
        assertEquals(8, stint?.minutes)
        assertEquals(true, stint?.textDe?.contains("4 Wendungen fällig"))
        assertEquals(4, DailySessionPlanner.alltagStint(sp, C1SkillDomain.SPEAKING, 9, shadowMinutes = 5)?.minutes)
        assertNull(DailySessionPlanner.alltagStint(sp, C1SkillDomain.SPEAKING, 6, shadowMinutes = 4))
        assertNull(DailySessionPlanner.alltagStint(SessionProfile.READING, C1SkillDomain.READING, 15))
        assertNull(DailySessionPlanner.alltagStint(sp, C1SkillDomain.SPEAKING, 15, available = false))
    }

    /** 12 Dec 2026 engine wave 2: real-voice shadowing on speaking days only, sized from the Produce budget. */
    @Test
    fun shadowingStintOnlyWhenSpeakingLeads() {
        val sp = SessionProfile.SPEAKING
        assertEquals(5, DailySessionPlanner.shadowingStint(sp, C1SkillDomain.SPEAKING, 13)?.minutes)
        assertEquals(3, DailySessionPlanner.shadowingStint(SessionProfile.BALANCED, C1SkillDomain.SPEAKING, 7)?.minutes)
        assertNull(DailySessionPlanner.shadowingStint(sp, C1SkillDomain.SPEAKING, 3))
        assertNull(DailySessionPlanner.shadowingStint(SessionProfile.READING, C1SkillDomain.READING, 13))
        assertNull(DailySessionPlanner.shadowingStint(sp, C1SkillDomain.SPEAKING, 13, available = false))
        val plan = build(
            PlannerInput(
                duration = SessionDuration.STANDARD_35, targetMinutes = 35,
                weeklyProfile = SessionProfile.SPEAKING,
                weaknessScores = mapOf(C1SkillDomain.SPEAKING to 0.5f),
                weaknessEvidenceCounts = mapOf(C1SkillDomain.SPEAKING to 2)
            )
        )
        val model = whyTodayModel(plan, hoerbuchDaysSince = null)!!
        assertNotNull(model.shadowing)
        assertTrue(model.lines.any { it.second.contains("echter Sprecherstimme") })
    }

    @Test
    fun whyModelCombinesReasonsAndHoerbuchStint() {
        val plan = build(
            PlannerInput(
                duration = SessionDuration.STANDARD_35, targetMinutes = 35,
                weeklyProfile = SessionProfile.LISTENING,
                weaknessScores = mapOf(C1SkillDomain.LISTENING to 0.5f),
                weaknessEvidenceCounts = mapOf(C1SkillDomain.LISTENING to 2)
            )
        )
        val withStint = whyTodayModel(plan, hoerbuchDaysSince = 5)!!
        assertNotNull(withStint.hoerbuch)
        assertTrue(withStint.lines.any { it.second.contains("vor 5 Tagen") })
        val recent = whyTodayModel(plan, hoerbuchDaysSince = 1)!!
        assertNull(recent.hoerbuch)
        assertFalse(recent.lines.any { it.second.contains("Hörbuch") })
        assertNull(whyTodayModel(null, 9))
    }
    @Test fun heuteSeparatesTotalBacklogFromTheCurrentPlayableSelection() {
        val plan = build(PlannerInput(dueSrsCount = 4559))
        val model = whyTodayModel(plan, hoerbuchDaysSince = null, scheduledCardCount = 3)!!
        val (label, review) = model.lines.single { it.second.contains("Vorrat") }
        assertEquals("Wortschatz wiederholen", label)
        assertEquals("4.559 im Vorrat (fällig oder neu). 3 Karten im heutigen Plan.", review)
        assertTrue(whyTodayModel(plan, null, 0)!!.lines.any { it.second.contains("Keine Karte im heutigen Plan.") })
    }

    @Test fun whyTodayReasonDisclosureUsesGermanSingularAndPlural() {
        assertEquals("1 weiterer Grund", additionalReasonLabel(1))
        assertEquals("2 weitere Gründe", additionalReasonLabel(2))
    }

}
