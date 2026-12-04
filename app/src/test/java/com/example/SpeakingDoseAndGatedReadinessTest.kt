package com.example

import com.example.domain.engine.DailySessionPlanner
import com.example.domain.engine.PlannerInput
import com.example.domain.engine.projectReadiness
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.SkillEvidenceSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeakingDoseAndGatedReadinessTest {
    private fun ev(skill: C1SkillDomain, avg: Int?, n: Int = 3) = SkillEvidenceSnapshot(
        skill, n, avg, avg, null, null, null, null, null, null
    )

    @Test fun `deficit is zero when unknown or met, one when nothing done`() {
        assertEquals(0f, DailySessionPlanner.speakingDoseDeficit(null), 0f)
        assertEquals(0f, DailySessionPlanner.speakingDoseDeficit(30), 0f)
        assertEquals(0f, DailySessionPlanner.speakingDoseDeficit(90), 0f)
        assertEquals(1f, DailySessionPlanner.speakingDoseDeficit(0), 0f)
        assertEquals(1f, DailySessionPlanner.speakingDoseDeficit(-5), 0f)
        assertEquals(0.5f, DailySessionPlanner.speakingDoseDeficit(15), 0.001f)
    }

    @Test fun `unknown speaking minutes leave the primary skill unchanged`() {
        val base = PlannerInput(
            weaknessScores = mapOf(C1SkillDomain.READING to 0.5f),
            weaknessEvidenceCounts = mapOf(C1SkillDomain.READING to 3)
        )
        assertEquals(C1SkillDomain.READING, DailySessionPlanner.primarySkill(base))
        assertEquals(C1SkillDomain.READING, DailySessionPlanner.primarySkill(base.copy(speakingMinutesThisWeek = 45)))
    }

    @Test fun `no speaking this week nudges Sprechen on a near tie but not over a big weakness`() {
        val tie = PlannerInput(
            weeklyProfile = com.example.domain.engine.SessionProfile.WRITING,
            weaknessScores = mapOf(C1SkillDomain.SPEAKING to 0.2f),
            weaknessEvidenceCounts = mapOf(C1SkillDomain.SPEAKING to 3),
            speakingMinutesThisWeek = 0
        )
        assertEquals(C1SkillDomain.SPEAKING, DailySessionPlanner.primarySkill(tie))
        assertEquals(C1SkillDomain.WRITING, DailySessionPlanner.primarySkill(tie.copy(speakingMinutesThisWeek = 30)))
        val big = tie.copy(weaknessScores = mapOf(C1SkillDomain.WRITING to 0.9f, C1SkillDomain.SPEAKING to 0.2f),
            weaknessEvidenceCounts = mapOf(C1SkillDomain.WRITING to 3, C1SkillDomain.SPEAKING to 3))
        assertEquals(C1SkillDomain.WRITING, DailySessionPlanner.primarySkill(big))
    }

    @Test fun `gated readiness is the weakest skill, not the average`() {
        val r = projectReadiness(
            listOf(
                ev(C1SkillDomain.READING, 90), ev(C1SkillDomain.LISTENING, 85),
                ev(C1SkillDomain.WRITING, 80), ev(C1SkillDomain.SPEAKING, 40)
            ),
            emptyMap()
        )
        assertEquals(40, r.gatedReadiness)
        assertEquals(C1SkillDomain.SPEAKING, r.gatingSkill)
        assertTrue(r.skillsWithoutEvidence.isEmpty())
    }

    @Test fun `missing skills are listed and no evidence gives zero with no gating skill`() {
        val none = projectReadiness(emptyList(), emptyMap())
        assertEquals(0, none.gatedReadiness)
        assertNull(none.gatingSkill)
        assertEquals(4, none.skillsWithoutEvidence.size)
        val partial = projectReadiness(
            listOf(ev(C1SkillDomain.READING, 70), ev(C1SkillDomain.SPEAKING, 55, n = 0)), emptyMap()
        )
        assertEquals(70, partial.gatedReadiness)
        assertTrue(C1SkillDomain.SPEAKING in partial.skillsWithoutEvidence)
    }
}
