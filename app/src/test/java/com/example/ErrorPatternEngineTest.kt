package com.example

import com.example.domain.engine.ErrorPatternEngine
import com.example.domain.engine.PatternMistake
import com.example.domain.engine.PatternObservation
import org.junit.Assert.assertEquals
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
    }

    @Test
    fun constellation_edges_are_explicit_hypotheses() {
        assertTrue(ErrorPatternEngine.skillHypotheses.isNotEmpty())
        assertTrue(ErrorPatternEngine.skillHypotheses.all { it.label.startsWith("Hypothesis:") })
    }
}
