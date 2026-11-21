package com.example

import com.example.domain.engine.ErrorPatternEngine
import com.example.domain.engine.PatternMistake
import com.example.domain.engine.PatternObservation
import com.example.domain.engine.PersonaRemediationStrategy
import com.example.domain.model.ContextTrack
import com.example.domain.model.ErrorArchetype
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ErrorPatternEngineTest {
    @Test
    fun diagnosis_requires_linked_scored_history_and_changes_when_evidence_changes() {
        val mistake = PatternMistake(
            sourceItemId = "item-1",
            archetypeId = "case_government",
            occurrences = 1,
            isResolved = false
        )
        val isolated = listOf(
            PatternObservation("obs-1", 45, """{"itemId":"item-1"}""", isValid = true)
        )
        assertTrue(ErrorPatternEngine.diagnose(isolated, listOf(mistake)).isEmpty())

        val repeated = isolated + PatternObservation(
            "obs-2",
            52,
            """{"itemId":"item-1"}""",
            isValid = true
        )
        val diagnosis = ErrorPatternEngine.diagnose(repeated, listOf(mistake)).single()
        assertEquals(listOf("obs-1", "obs-2"), diagnosis.evidenceObservationIds)
        assertTrue(diagnosis.statement.contains("2 valid scored observations"))

        val improved = repeated.map { it.copy(scorePercent = 85) }
        assertTrue(ErrorPatternEngine.diagnose(improved, listOf(mistake)).isEmpty())

        val substringCollision = listOf(
            PatternObservation("obs-10", 45, """{"itemId":"item-10"}""", isValid = true),
            PatternObservation("obs-11", 52, """{"itemId":"item-10"}""", isValid = true)
        )
        assertTrue(ErrorPatternEngine.diagnose(substringCollision, listOf(mistake)).isEmpty())
    }

    @Test
    fun constellation_edges_are_explicit_hypotheses() {
        assertTrue(ErrorPatternEngine.skillHypotheses.isNotEmpty())
        assertTrue(ErrorPatternEngine.skillHypotheses.all { it.label.startsWith("Hypothesis:") })
    }

    @Test
    fun persona_remediation_strategies_generated_for_all_tracks() {
        val mistake = PatternMistake(
            sourceItemId = "item-1",
            archetypeId = "case_government",
            occurrences = 3,
            isResolved = false
        )
        val observations = listOf(
            PatternObservation("obs-1", 45, """{"itemId":"item-1"}""", isValid = true),
            PatternObservation("obs-2", 52, """{"itemId":"item-1"}""", isValid = true)
        )
        val diagnoses = ErrorPatternEngine.diagnose(observations, listOf(mistake))
        val diagnosis = diagnoses.single()

        // Check all context tracks have persona remediation
        assertEquals(4, diagnosis.personaRemediationStrategy.size)
        ContextTrack.entries.forEach { track ->
            val strategy = diagnosis.personaRemediationStrategy[track]
            assertNotNull("Missing strategy for $track", strategy)
            assertEquals(track, strategy.contextTrack)
            assertTrue("Empty primary focus for $track", strategy.primaryFocus.isNotBlank())
            assertTrue("Empty intervention type for $track", strategy.interventionType.isNotBlank())
            assertTrue("No scaffolded examples for $track", strategy.scaffoldedExamples.isNotEmpty())
            assertTrue("No transfer situations for $track", strategy.transferSituations.isNotEmpty())
            assertTrue("No red flags for $track", strategy.redFlags.isNotEmpty())
            assertTrue("Empty visual diagram hint for $track", strategy.visualDiagramHint.isNotBlank())
        }
    }

    @Test
    fun engineering_persona_focuses_on_technical_genitiv() {
        val mistake = PatternMistake(
            sourceItemId = "item-1",
            archetypeId = "case_government",
            occurrences = 2,
            isResolved = false
        )
        val observations = listOf(
            PatternObservation("obs-1", 45, """{"itemId":"item-1"}""", isValid = true),
            PatternObservation("obs-2", 52, """{"itemId":"item-1"}""", isValid = true)
        )
        val diagnosis = ErrorPatternEngine.diagnose(observations, listOf(mistake)).single()
        val engStrategy = diagnosis.personaRemediationStrategy[ContextTrack.ENGINEERING]!!

        assertTrue(engStrategy.primaryFocus.contains("technische"))
        assertTrue(engStrategy.scaffoldedExamples.any { it.contains("Toleranzabweichung") || it.contains("FMEA") })
        assertTrue(engStrategy.transferSituations.any { it.contains("Prüfstand") || it.contains("Spezifikation") })
        assertTrue(engStrategy.redFlags.any { it.contains("Genitiv") })
        assertEquals("CASE_GOVERNMENT_MATRIX: Präposition × Kasus × Kontext-Track", engStrategy.visualDiagramHint)
    }

    @Test
    fun coaching_persona_focuses_on_tactical_kasus() {
        val mistake = PatternMistake(
            sourceItemId = "item-1",
            archetypeId = "word_order_klammer",
            occurrences = 2,
            isResolved = false
        )
        val observations = listOf(
            PatternObservation("obs-1", 45, """{"itemId":"item-1"}""", isValid = true),
            PatternObservation("obs-2", 52, """{"itemId":"item-1"}""", isValid = true)
        )
        val diagnosis = ErrorPatternEngine.diagnose(observations, listOf(mistake)).single()
        val coachingStrategy = diagnosis.personaRemediationStrategy[ContextTrack.COACHING]!!

        assertTrue(coachingStrategy.primaryFocus.contains("Taktik") || coachingStrategy.primaryFocus.contains("Pressing"))
        assertTrue(coachingStrategy.scaffoldedExamples.any { it.contains("Pressing") || it.contains("Halbzeit") })
        assertTrue(coachingStrategy.transferSituations.any { it.contains("Spieler") || it.contains("Assistentin") })
        assertEquals("SENTENCE_BRACKET_ARCH: Vorfeld – Mittelfeld (TeKaMoLo) – Nachfeld", coachingStrategy.visualDiagramHint)
    }

    @Test
    fun social_persona_uses_alltagskollokationen() {
        val mistake = PatternMistake(
            sourceItemId = "item-1",
            archetypeId = "register_collocation",
            occurrences = 2,
            isResolved = false
        )
        val observations = listOf(
            PatternObservation("obs-1", 45, """{"itemId":"item-1"}""", isValid = true),
            PatternObservation("obs-2", 52, """{"itemId":"item-1"}""", isValid = true)
        )
        val diagnosis = ErrorPatternEngine.diagnose(observations, listOf(mistake)).single()
        val socialStrategy = diagnosis.personaRemediationStrategy[ContextTrack.SOCIAL]!!

        assertTrue(socialStrategy.primaryFocus.contains("Alltag"))
        assertTrue(socialStrategy.scaffoldedExamples.any { it.contains("Termin wahrnehmen") || it.contains("Entscheidung treffen") })
        assertTrue(socialStrategy.transferSituations.any { it.contains("Telefonat") || it.contains("E-Mail") })
        assertEquals("COLLOCATION_NETWORK: NV-Verbindung × Register × Kontext-Track", socialStrategy.visualDiagramHint)
    }

    @Test
    fun context_insights_generated_for_all_archetypes_and_tracks() {
        val mistake = PatternMistake(
            sourceItemId = "item-1",
            archetypeId = "mood_modality",
            occurrences = 2,
            isResolved = false
        )
        val observations = listOf(
            PatternObservation("obs-1", 45, """{"itemId":"item-1"}""", isValid = true),
            PatternObservation("obs-2", 52, """{"itemId":"item-1"}""", isValid = true)
        )
        val diagnosis = ErrorPatternEngine.diagnose(observations, listOf(mistake)).single()

        assertEquals(4, diagnosis.contextSpecificInsights.size)
        ContextTrack.entries.forEach { track ->
            val insight = diagnosis.contextSpecificInsights[track]
            assertNotNull("Missing insight for $track", insight)
            assertTrue("Empty insight for $track", insight.isNotBlank())
        }
    }
}
