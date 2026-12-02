package com.example

import com.example.domain.engine.NaturalnessGuidance
import com.example.domain.engine.RepairDrillFactory
import com.example.domain.engine.C1AssessmentRubric
import com.example.domain.model.C1SkillDomain
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeakTabEngineTest {

    private fun coachJson(options: String = """
        [{"register":"casual","labelDe":"locker unter Freunden","textDe":"Ich glaub, der Artikel wurde doppelt gescannt."},
         {"register":"neutral","labelDe":"normal im Alltag","textDe":"Ich glaube, der Artikel wurde zweimal gescannt."},
         {"register":"professional","labelDe":"formell im Beruf","textDe":"Könnten Sie bitte überprüfen, ob der Artikel versehentlich zweimal erfasst wurde?"}]
    """.trimIndent()) = JSONObject("""
        {"understoodIntent": true,
         "unnaturalFormDe": "Das Produkt steht zweimal hier.",
         "whyDe": "Verständlich, aber so formuliert kein Muttersprachler; das Verb passt nicht zum Sachverhalt.",
         "reusePromptDe": "Im Lager fehlt ein Paket. Beschreiben Sie den Fehler in einem Satz an die Hotline.",
         "options": $options}
    """.trimIndent())

    @Test
    fun `coach parse keeps registers distinct and quoted form`() {
        val g = NaturalnessGuidance.fromJson(coachJson(), "test-v1")
        assertEquals(3, g.options.size)
        assertEquals(listOf("casual", "neutral", "professional"), g.options.map { it.register })
        assertEquals("Das Produkt steht zweimal hier.", g.unnaturalFormDe)
        assertTrue(g.reusePromptDe.isNotBlank())
        assertEquals("test-v1", g.evaluatorVersion)
    }

    @Test
    fun `coach parse rejects fewer than two options`() {
        val thin = """
            [{"register":"neutral","labelDe":"normal","textDe":"Ein Vorschlag."}]
        """.trimIndent()
        try {
            NaturalnessGuidance.fromJson(coachJson(thin), "test-v1")
            org.junit.Assert.fail("thin coaching must be rejected")
        } catch (expected: IllegalArgumentException) { }
    }

    @Test
    fun `coach parse rejects duplicate registers`() {
        val dup = """
            [{"register":"neutral","labelDe":"a","textDe":"Eins."},
             {"register":"neutral","labelDe":"b","textDe":"Zwei."}]
        """.trimIndent()
        try {
            NaturalnessGuidance.fromJson(coachJson(dup), "test-v1")
            org.junit.Assert.fail("duplicate registers must be rejected")
        } catch (expected: IllegalArgumentException) { }
    }

    @Test
    fun `coach parse blanks the quoted form when absent`() {
        val json = coachJson().put("unnaturalFormDe", "")
        assertNull(NaturalnessGuidance.fromJson(json, "test-v1").unnaturalFormDe)
    }

    @Test
    fun `coach parse reads strongest sentence and follow-up challenge when present`() {
        val json = coachJson()
            .put("strongestSentenceDe", "Ich bin gestern ins Lager gegangen")
            .put("followUpChallengeDe", "Erkläre den Fehler jetzt in zwei Sätzen.")
        val g = NaturalnessGuidance.fromJson(json, "test-v1")
        assertEquals("Ich bin gestern ins Lager gegangen", g.strongestSentenceDe)
        assertEquals("Erkläre den Fehler jetzt in zwei Sätzen.", g.followUpChallengeDe)
    }

    @Test
    fun `coach parse leaves strongest sentence and challenge null when absent`() {
        val g = NaturalnessGuidance.fromJson(coachJson(), "test-v1")
        assertNull(g.strongestSentenceDe)
        assertNull(g.followUpChallengeDe)
    }

    @Test
    fun `naturalness is a required production dimension for speaking and writing only`() {
        assertEquals(
            listOf("grammar", "lexicalRange", "coherence", "communication", "naturalness"),
            C1AssessmentRubric.productionDimensionsFor(C1SkillDomain.SPEAKING)
        )
        assertTrue(C1AssessmentRubric.productionDimensionsFor(C1SkillDomain.WRITING).contains("naturalness"))
        assertTrue(!C1AssessmentRubric.productionDimensionsFor(C1SkillDomain.READING).contains("naturalness"))
        assertTrue(!C1AssessmentRubric.productionDimensionsFor(C1SkillDomain.LISTENING).contains("naturalness"))
    }

    @Test
    fun `repair drill is deterministic per day and rotates`() {
        val a = RepairDrillFactory.todaysDrill(20780L)
        val aAgain = RepairDrillFactory.todaysDrill(20780L)
        val b = RepairDrillFactory.todaysDrill(20781L)
        assertEquals(a.promptId, aAgain.promptId)
        assertNotEquals(a.promptId, b.promptId)
        assertEquals(C1SkillDomain.SPEAKING, a.skill)
        assertTrue(a.contextDe.isNotBlank())
        assertTrue(a.instructionDe.isNotBlank())
        // Repair drills are curated content, honestly labeled - never AI framing.
        assertEquals("Reparatur-Training (kuratiert)", a.sourceResourceTitle)
    }

    @Test
    fun `repair drill covers a full rotation without collisions`() {
        val ids = (0L until 14).map { RepairDrillFactory.todaysDrill(20780L + it).promptId.removePrefix("repairdrill_") }
        val indices = ids.map { it.substringAfterLast('_').toInt() }.toSet()
        assertTrue("rotation should visit several templates", indices.size >= 5)
    }
}
