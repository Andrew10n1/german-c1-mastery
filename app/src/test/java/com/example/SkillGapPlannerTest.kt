package com.example

import com.example.domain.engine.SkillGapPlanner
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.SkillEvidenceSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkillGapPlannerTest {
    private val now = 1_000_000_000_000L

    private fun ev(skill: C1SkillDomain, avg: Int?, n: Int, last: Long? = now, change: Int? = null) =
        SkillEvidenceSnapshot(skill, n, avg, avg, change, null, last, null, null, null)

    @Test
    fun weakSkillGetsLargerBonusThanStrongSkill() {
        val b = SkillGapPlanner.bonuses(
            listOf(ev(C1SkillDomain.LISTENING, 40, 8), ev(C1SkillDomain.READING, 85, 8)), now
        )
        assertTrue(b.getValue(C1SkillDomain.LISTENING) > 3f)
        assertNull(b[C1SkillDomain.READING])
    }

    @Test
    fun unmeasuredCoreSkillsGetExplorationBonusButNonCoreDoNot() {
        val b = SkillGapPlanner.bonuses(emptyList(), now)
        assertEquals(SkillGapPlanner.UNMEASURED_BONUS, b.getValue(C1SkillDomain.SPEAKING), 0.001f)
        assertNull(b[C1SkillDomain.VOCABULARY])
    }

    @Test
    fun fewAssessmentsShrinkTheBonus() {
        val one = SkillGapPlanner.bonuses(listOf(ev(C1SkillDomain.WRITING, 30, 1)), now).getValue(C1SkillDomain.WRITING)
        val many = SkillGapPlanner.bonuses(listOf(ev(C1SkillDomain.WRITING, 30, 12)), now).getValue(C1SkillDomain.WRITING)
        assertTrue(one < many)
    }

    @Test
    fun bonusIsCappedBelowMistakeRepairWeight() {
        val b = SkillGapPlanner.bonuses(
            listOf(ev(C1SkillDomain.LISTENING, 0, 50, last = 0L, change = -30)), now
        )
        assertTrue(b.getValue(C1SkillDomain.LISTENING) <= SkillGapPlanner.MAX_BONUS)
    }
}
