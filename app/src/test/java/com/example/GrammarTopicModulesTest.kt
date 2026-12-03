package com.example

import com.example.data.curriculum.C1VisualModulesData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MASTER-SPEC 18.1 (2 Dec 2026, Instinct): each of the sixteen grammar topics has its own
 * module with checkpointed slides. Content is machine-reviewed, no human sign-off.
 */
class GrammarTopicModulesTest {
    private val topicModuleIds = mapOf(
        "Word order" to "mod_wortstellung",
        "Nebensätze" to "mod_nebensaetze",
        "Relativsätze" to "mod_relativsatz",
        "Konjunktiv I" to "mod_konjunktiv_1",
        "Konjunktiv II" to "mod_konjunktiv_2",
        "Passiv" to "mod_passiv",
        "Nominalisierung" to "mod_nominalisierung",
        "Partizipialkonstruktionen" to "mod_partizipialkonstruktionen",
        "Präpositionen" to "mod_praepositionen",
        "Verben mit Präpositionen" to "mod_verben_praepositionen",
        "Adjektivdeklination" to "mod_adjektiv",
        "Konnektoren" to "mod_konnektoren",
        "Temporale Strukturen" to "mod_temporale_strukturen",
        "Kausale Strukturen" to "mod_kausale_strukturen",
        "Modal expressions" to "mod_modale_ausdruecke",
        "Idiomatic constructions" to "mod_idiomatik"
    )

    @Test
    fun everySpecTopicHasItsOwnModule() {
        val ids = C1VisualModulesData.modules.map { it.id }
        val missing = topicModuleIds.filterValues { it !in ids }.keys
        assertTrue("Topics without a module: $missing", missing.isEmpty())
        assertEquals("module ids must be unique", ids.size, ids.toSet().size)
    }

    @Test
    fun newTopicModulesAreCheckpointedAndConsistent() {
        val newIds = setOf(
            "mod_wortstellung", "mod_nebensaetze", "mod_konjunktiv_1", "mod_konjunktiv_2",
            "mod_partizipialkonstruktionen", "mod_praepositionen", "mod_konnektoren",
            "mod_temporale_strukturen", "mod_kausale_strukturen", "mod_modale_ausdruecke", "mod_idiomatik"
        )
        val modules = C1VisualModulesData.modules.filter { it.id in newIds }
        assertEquals(newIds.size, modules.size)
        val slideIds = C1VisualModulesData.modules.flatMap { it.slides }.map { it.id }
        assertEquals("slide ids must be unique", slideIds.size, slideIds.toSet().size)
        modules.forEach { m ->
            assertTrue("${m.id} needs 3 slides", m.slides.size == 3)
            m.slides.forEachIndexed { i, s ->
                assertEquals(i + 1, s.slideIndex)
                assertEquals(m.slides.size, s.totalSlides)
                val cp = s.checkpoint ?: error("${s.id} has no checkpoint")
                assertEquals("${s.id} needs 3 options", 3, cp.options.size)
                assertEquals("${s.id} options must be distinct", 3, cp.options.toSet().size)
                assertTrue("${s.id} correctIndex", cp.correctIndex in cp.options.indices)
                assertTrue("${s.id} feedback", cp.feedback.isNotBlank())
            }
        }
    }
}
