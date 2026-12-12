package com.example

import com.example.domain.engine.DailySessionPlanner
import com.example.domain.engine.LearnerFocus
import com.example.domain.engine.PlanReasonKind
import com.example.domain.engine.PlannerInput
import com.example.domain.engine.SessionPhase
import com.example.domain.engine.SkillAbility
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 12 Dec 2026: stated focus (speaking + fast informal listening) leads ~80/20 until measured at target. */
class LearnerFocusTest {
    private fun ability(skill: C1SkillDomain, mean: Double, se: Double) = SkillAbility(skill, mean, se, 20, 12.0, 0L)

    @Test fun focusStaysUntilPreciselyMeasuredAtTarget() {
        assertEquals(LearnerFocus.STATED, LearnerFocus.active(emptyMap()))
        val strongButVague = mapOf(C1SkillDomain.SPEAKING to ability(C1SkillDomain.SPEAKING, 85.0, 18.0))
        assertTrue(C1SkillDomain.SPEAKING in LearnerFocus.active(strongButVague))
        val released = mapOf(C1SkillDomain.SPEAKING to ability(C1SkillDomain.SPEAKING, 85.0, 5.0))
        assertEquals(setOf(C1SkillDomain.LISTENING), LearnerFocus.active(released))
    }

    @Test fun leadAlternatesByDay() {
        val a = LearnerFocus.bonuses(LearnerFocus.STATED, 100L)
        val b = LearnerFocus.bonuses(LearnerFocus.STATED, 101L)
        assertEquals(a.maxByOrNull { it.value }!!.key == b.maxByOrNull { it.value }!!.key, false)
        assertEquals(mapOf(C1SkillDomain.READING to 1f, C1SkillDomain.SPEAKING to 3.6f),
            LearnerFocus.merge(mapOf(C1SkillDomain.READING to 1f, C1SkillDomain.SPEAKING to 2f), mapOf(C1SkillDomain.SPEAKING to 3.6f)))
    }

    @Test fun fluencyBudgetIsAboutEightyPercentListenAndProduceAndKeepsEveryPhase() {
        for (m in listOf(10, 15, 20, 35, 45, 60)) {
            val b = DailySessionPlanner.fluencyBudgets(m)
            assertEquals(m, b.values.sum())
            SessionPhase.LOOP.forEach { assertTrue("$m $it", (b[it] ?: 0) >= 1) }
            val share = ((b[SessionPhase.LISTEN] ?: 0) + (b[SessionPhase.PRODUCE] ?: 0)).toDouble() / m
            if (m >= 35) assertTrue("$m share $share", share in 0.74..0.86)
        }
    }

    @Test fun focusPrimaryGetsFluencyBudgetAndAnHonestReason() {
        val input = PlannerInput(
            targetMinutes = 35,
            weaknessScores = mapOf(C1SkillDomain.SPEAKING to 0.9f, C1SkillDomain.LISTENING to 0.8f),
            weaknessEvidenceCounts = mapOf(C1SkillDomain.SPEAKING to 2, C1SkillDomain.LISTENING to 2),
            fluencyFocus = LearnerFocus.STATED
        )
        val plan = DailySessionPlanner.build("t", "", "UnanchoredSession", input)
        assertEquals(C1SkillDomain.SPEAKING, plan.primarySkill)
        val minutes = plan.phases.associate { it.phase to it.minutes }
        assertEquals(DailySessionPlanner.fluencyBudgets(35), minutes)
        assertEquals(PlanReasonKind.LEARNER_FOCUS, plan.reasons.first().kind)
        // Without the focus the same input keeps the ordinary speaking budget.
        val plain = DailySessionPlanner.build("t", "", "UnanchoredSession", input.copy(fluencyFocus = emptySet()))
        assertTrue(plain.reasons.none { it.kind == PlanReasonKind.LEARNER_FOCUS })
    }
}
