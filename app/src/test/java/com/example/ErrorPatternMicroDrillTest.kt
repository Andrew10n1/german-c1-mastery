package com.example

import com.example.domain.engine.ErrorPatternDiagnosis
import com.example.domain.engine.ErrorPatternEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ErrorPatternMicroDrillTest {
    @Test
    fun generatesOneTargetedDrillPerDiagnosedArchetype() {
        val diagnoses = listOf(
            ErrorPatternDiagnosis(
                archetypeId = "CASE_GOVERNMENT",
                observationCount = 3,
                ledgerOccurrenceCount = 5,
                evidenceObservationIds = listOf("a", "b", "c"),
                statement = "test"
            ),
            ErrorPatternDiagnosis(
                archetypeId = "WORD_ORDER_KLAMMER",
                observationCount = 2,
                ledgerOccurrenceCount = 4,
                evidenceObservationIds = listOf("d", "e"),
                statement = "test"
            )
        )
        val drills = ErrorPatternEngine.generateMicroDrills(diagnoses)
        assertEquals(2, drills.size)
        // higher occurrence count first
        assertEquals("CASE_GOVERNMENT", drills.first().archetypeId)
        drills.forEach { drill ->
            assertTrue(drill.instructionDe.isNotBlank())
            assertTrue(drill.exampleWrong.isNotBlank())
            assertTrue(drill.exampleRight.isNotBlank())
            assertTrue(drill.retrievalPromptDe.isNotBlank())
            assertTrue(drill.exampleWrong != drill.exampleRight)
        }
    }

    @Test
    fun wrongExampleDiffersFromRightExampleOnceAnnotationIsRemoved() {
        // Regression (5 Dec 2026 audit): the case-government drill showed the same
        // sentence as "wrong" and "right"; only the "(... + Akkusativ)" note differed,
        // so the old wrong != right check passed.
        val diagnoses = listOf("CASE_GOVERNMENT", "WORD_ORDER_KLAMMER", "REGISTER_COLLOCATION", "MOOD_MODALITY", "PARTICIPLE_AGREEMENT")
            .map { ErrorPatternDiagnosis(it, 2, 2, listOf("a", "b"), "test") }
        val drills = ErrorPatternEngine.generateMicroDrills(diagnoses)
        assertEquals(5, drills.size)
        drills.forEach { drill ->
            val rightCore = drill.exampleRight.substringBefore(" (").trim()
            assertTrue(drill.archetypeId, drill.exampleWrong.trim() != rightCore)
        }
    }

    @Test
    fun unknownArchetypeDoesNotCrash() {
        val diagnoses = listOf(
            ErrorPatternDiagnosis("UNKNOWN", 1, 1, listOf("x"), "test")
        )
        assertTrue(ErrorPatternEngine.generateMicroDrills(diagnoses).isEmpty())
    }
}
