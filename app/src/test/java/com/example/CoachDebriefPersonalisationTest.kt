package com.example

import com.example.data.resource.FieldErrorFeedback
import com.example.data.resource.FieldScenario
import com.example.data.resource.PersonalisationProfile
import com.example.data.resource.Sprachstil
import com.example.domain.engine.CoachDebriefEngine
import com.example.domain.engine.CoachObservation
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Rule

/**
 * Lane A personalisation (3 Dec 2026, Instinct): the debrief fills field-tagged
 * slots from Lane O banks via pick(), keeps evidence-first behavior and stays
 * byte-identical when the profile is empty.
 */
class CoachDebriefPersonalisationTest {
    @get:Rule(order = 0) val watchdog = HangWatchdogRule(60) // fail fast with HANGDUMP instead of freezing the shard (residual fork freeze, 10 Dec 2026)

    private val automotiveProfile = PersonalisationProfile(
        fields = mapOf("ENGINEERING_AUTOMOTIVE" to 100),
        interests = setOf("Technologie"),
        styles = mapOf(Sprachstil.STANDARD to 100)
    )

    private val fieldErrors = listOf(
        FieldErrorFeedback(
            id = "AUTO_CASE_1",
            fieldId = "ENGINEERING_AUTOMOTIVE",
            pillarId = "P1",
            archetypeId = "CASE_GOVERNMENT",
            skillDomain = "GRAMMAR",
            contextSnippet = "Motorentwicklung",
            situationDe = "Im Entwicklungsbericht",
            typicalErrorDe = "wegen dem Motor",
            correctedDe = "wegen des Motors",
            explanationDe = "Wegen verlangt den Genitiv.",
            explanationDeInformell = "Nach wegen kommt der Genitiv, ehrlich.",
            c1AlternativesDe = listOf("aufgrund des Motors", "infolge des Motors"),
            tags = setOf("ENGINEERING_AUTOMOTIVE", "Technologie")
        )
    )

    private val fieldScenarios = listOf(
        FieldScenario(
            id = "AUTO_SCN_1",
            scenarioFamilyId = "FAM_AUTO",
            title = "Design-Review im Motorenwerk",
            skill = "SPEAKING",
            context = "AUTOMOTIVE_ENGINEERING",
            subRegister = "NEUTRAL",
            difficulty = "C1",
            tags = setOf("ENGINEERING_AUTOMOTIVE", "Technologie")
        )
    )

    @Test fun `picked field error fills the correction slot when no observed note exists`() {
        val d = CoachDebriefEngine.build(
            "Session", 35,
            listOf(
                CoachObservation(C1SkillDomain.SPEAKING, 82, noteDe = ""),
                CoachObservation(C1SkillDomain.LISTENING, 60, noteDe = "")
            ),
            nextSessionTitles = listOf("Hörverstehen vertiefen"),
            profile = automotiveProfile,
            fieldErrors = fieldErrors,
            fieldScenarios = fieldScenarios
        )
        assertTrue(d.feedback.correction!!.contains("wegen des Motors"))
        assertTrue(d.feedback.correction!!.contains("Wegen verlangt den Genitiv."))
    }

    @Test fun `observed mistake note stays the correction source even with a matching field item`() {
        val d = CoachDebriefEngine.build(
            "Session", 35,
            listOf(CoachObservation(C1SkillDomain.GRAMMAR, 55, noteDe = "Artikel verwechselt", recurring = true)),
            profile = automotiveProfile,
            fieldErrors = fieldErrors,
            fieldScenarios = fieldScenarios
        )
        assertEquals("Artikel verwechselt", d.feedback.correction)
    }

    @Test fun `retention names the field and c1 alternatives alongside unresolved expressions`() {
        val d = CoachDebriefEngine.build(
            "Session", 35,
            listOf(CoachObservation(C1SkillDomain.SPEAKING, 82, noteDe = "gut")),
            unresolvedExpressions = listOf("sich einprägen"),
            profile = automotiveProfile,
            fieldErrors = fieldErrors,
            fieldScenarios = fieldScenarios
        )
        assertTrue(d.feedback.retention!!.contains("sich einprägen"))
        assertTrue(d.feedback.retention!!.contains("Ingenieurwesen & Automotive"))
        assertTrue(d.feedback.retention!!.contains("aufgrund des Motors"))
    }

    @Test fun `next-session summary names the picked field scenario`() {
        val d = CoachDebriefEngine.build(
            "Session", 35,
            listOf(CoachObservation(C1SkillDomain.SPEAKING, 82, noteDe = "gut")),
            nextSessionTitles = listOf("Sprechen"),
            profile = automotiveProfile,
            fieldErrors = fieldErrors,
            fieldScenarios = fieldScenarios
        )
        assertTrue(d.nextSessionSummaryDe.contains("Design-Review im Motorenwerk"))
    }

    @Test fun `empty profile keeps every text byte-identical to the neutral build`() {
        val obs = listOf(
            CoachObservation(C1SkillDomain.SPEAKING, 82, noteDe = "gute Struktur"),
            CoachObservation(C1SkillDomain.LISTENING, 58, noteDe = "Details verpasst", recurring = true)
        )
        val neutral = CoachDebriefEngine.build(
            "Session", 35, obs,
            unresolvedExpressions = listOf("sich einprägen"),
            nextSessionTitles = listOf("Hörverstehen vertiefen")
        )
        val explicitEmpty = CoachDebriefEngine.build(
            "Session", 35, obs,
            unresolvedExpressions = listOf("sich einprägen"),
            nextSessionTitles = listOf("Hörverstehen vertiefen"),
            profile = PersonalisationProfile(),
            fieldErrors = fieldErrors,
            fieldScenarios = fieldScenarios
        )
        assertEquals(neutral.feedback, explicitEmpty.feedback)
        assertEquals(neutral.plan, explicitEmpty.plan)
        assertEquals(neutral.nextSessionSummaryDe, explicitEmpty.nextSessionSummaryDe)
    }

    @Test fun `bank parser reads the Lane O envelope and field key`() {
        val envelope = """
            {"version": 1, "provenance": "lane-o",
             "errorFeedback": [{"id": "fe_auto_01", "field": "ENGINEERING_AUTOMOTIVE",
               "typicalErrorDe": "wegen dem Motor", "correctedDe": "wegen des Motors",
               "explanationDe": "Genitiv.", "c1AlternativesDe": ["aufgrund des Motors"],
               "tags": ["ENGINEERING_AUTOMOTIVE", "Technologie"]}]}
        """.trimIndent()
        val parsed = FieldErrorFeedback.fromJsonArray(envelope)
        assertEquals(1, parsed.size)
        assertEquals("ENGINEERING_AUTOMOTIVE", parsed[0].fieldId)
        assertTrue("ENGINEERING_AUTOMOTIVE" in parsed[0].tags)
        val scenariosEnvelope = """
            {"version": 1, "scenarios": [{"id": "fs_auto_01", "title": "Abstimmungsrunde",
              "skill": "ENGINEERING_COMMUNICATION", "context": "ENGINEERING_AUTOMOTIVE",
              "tags": ["ENGINEERING_AUTOMOTIVE"]}]}
        """.trimIndent()
        val scenarios = FieldScenario.fromJsonArray(scenariosEnvelope)
        assertEquals("Abstimmungsrunde", scenarios[0].title)
    }

    @Test fun `informell register picks the informell explanation`() {
        val informellProfile = PersonalisationProfile(
            fields = mapOf("ENGINEERING_AUTOMOTIVE" to 100),
            styles = mapOf(Sprachstil.UMGANGSSPRACHE to 100)
        )
        val d = CoachDebriefEngine.build(
            "Session", 35,
            listOf(CoachObservation(C1SkillDomain.SPEAKING, 82, noteDe = "")),
            profile = informellProfile,
            fieldErrors = fieldErrors
        )
        assertTrue(d.feedback.correction!!.contains("ehrlich."))
    }
}
