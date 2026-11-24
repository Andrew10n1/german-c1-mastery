package com.example

import com.example.domain.engine.CoachDebriefEngine
import com.example.domain.engine.CoachObservation
import com.example.domain.engine.LearnerResponse
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoachDebriefEngineTest {

    @Test fun `no evidence yields honest no-data debrief`() {
        val d = CoachDebriefEngine.build("Session", 35, emptyList())
        assertTrue(d.feedback.strength.contains("dabei"))
        assertTrue(d.assessedSkills.isEmpty())
        assertTrue(d.feedback.action.isNotBlank())
    }

    @Test fun `debrief only assesses skills with evidence`() {
        val obs = listOf(
            CoachObservation(C1SkillDomain.SPEAKING, 82, noteDe = "gute Struktur"),
            CoachObservation(C1SkillDomain.LISTENING, 58, noteDe = "Details verpasst", recurring = true)
        )
        val d = CoachDebriefEngine.build("Session", 35, obs)
        assertEquals(listOf(C1SkillDomain.SPEAKING, C1SkillDomain.LISTENING), d.assessedSkills)
        assertTrue(d.feedback.strength.contains("Sprechen"))
        assertTrue(d.feedback.weakness!!.contains("Hörverstehen"))
        assertTrue(d.feedback.pattern.contains("Wiederkehrend"))
    }

    @Test fun `plan includes deepen listening and retrain expressions when evidenced`() {
        val obs = listOf(CoachObservation(C1SkillDomain.LISTENING, 55, noteDe = "Hauptidee verpasst"))
        val d = CoachDebriefEngine.build("Session", 35, obs, unresolvedExpressions = listOf("sich einprägen", "den Eindruck haben"))
        assertTrue(d.plan.any { it.headlineDe.contains("Hörverstehen") })
        assertTrue(d.plan.any { it.headlineDe.contains("Ausdrücke") })
    }

    @Test fun `mastered skill is not re-drilled`() {
        val obs = listOf(CoachObservation(C1SkillDomain.GRAMMAR, 92, noteDe = "sicher"))
        val d = CoachDebriefEngine.build("Session", 35, obs)
        assertTrue(d.plan.any { it.headlineDe.contains("nicht unnötig wiederholen") })
    }

    @Test fun `learner response adjusts plan without losing data`() {
        val obs = listOf(CoachObservation(C1SkillDomain.LISTENING, 55))
        val d = CoachDebriefEngine.build("Session", 35, obs)
        val adjusted = CoachDebriefEngine.applyResponse(d, LearnerResponse(false, listOf("mehr Sprechen")))
        assertTrue(adjusted.plan.any { it.headlineDe.contains("Mehr Sprechen") })
        assertTrue(adjusted.nextSessionSummaryDe.contains("angepasst"))
        assertEquals(d.assessedSkills, adjusted.assessedSkills)
        assertFalse(adjusted.feedback.strength != d.feedback.strength)
    }

    @Test fun `disagreement reframes retrieval failure`() {
        val obs = listOf(CoachObservation(C1SkillDomain.VOCABULARY, 60))
        val d = CoachDebriefEngine.build("Session", 35, obs, unresolvedExpressions = listOf("etwas"))
        val adjusted = CoachDebriefEngine.applyResponse(d, LearnerResponse(false, disagreementDe = "Ich kenne es, konnte es nur nicht abrufen"))
        assertTrue(adjusted.feedback.pattern.contains("berücksichtigt"))
        assertTrue(adjusted.plan.any { it.headlineDe.contains("Abruf") })
    }
}
