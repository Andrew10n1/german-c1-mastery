package com.example

import com.example.domain.engine.ExerciseStructureAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM coverage of repetitive exercise structure detection (doc 1 §9
 * P2): dominant-shape flagging, variation, skeleton semantics and the
 * honest small-window state.
 */
class ExerciseStructureAnalyzerTest {

    private val analyzer = ExerciseStructureAnalyzer()

    private fun repeatedShape(index: Int) =
        "Formuliere deine These zum Thema Nummer $index und begründe sie mit einem Beleg."

    @Test
    fun `a dominant repeated shape is flagged with its evidence`() {
        val instructions = (1..5).map(::repeatedShape) +
            "Fasse den Text in eigenen Worten zusammen."

        val report = analyzer.analyze(instructions)

        assertTrue(report.isRepetitive)
        assertEquals(6, report.analyzedCount)
        assertTrue(report.dominantShare >= 0.8f)
        assertTrue(report.dominantSkeleton!!.startsWith("formuliere|"))
        assertEquals(repeatedShape(1), report.sampleInstructionDe)
        assertTrue(report.noteDe.contains("wiederholt sich"))
    }

    @Test
    fun `varied structures are not flagged`() {
        val instructions = listOf(
            "Formuliere deine These und begründe sie mit einem Beleg.",
            "Fasse die Kernaussage in zwei Sätzen zusammen.",
            "Widersprich der Behauptung mit einem Gegenbeispiel.",
            "Was würde ein Kritiker an dieser Stelle einwenden?",
            "Beschreibe den Vorgang aus Sicht eines Beteiligten.",
            "Vergleiche beide Positionen und nenne einen Unterschied."
        )

        val report = analyzer.analyze(instructions)

        assertFalse(report.isRepetitive)
        assertTrue(report.noteDe.contains("ausreichend variiert"))
    }

    @Test
    fun `below the minimum window the report says so instead of guessing`() {
        val report = analyzer.analyze((1..3).map(::repeatedShape))

        assertFalse(report.isRepetitive)
        assertNull(report.dominantSkeleton)
        assertEquals(0f, report.dominantShare)
        assertTrue(report.noteDe.contains("Zu wenige Übungen"))
    }

    @Test
    fun `the skeleton is structural not textual`() {
        val a = analyzer.skeletonOf("Formuliere deine These und begründe sie.")
        val b = analyzer.skeletonOf("Formuliere eine klare Antwort und belege sie.")

        assertEquals(a, b)
        assertTrue(a != analyzer.skeletonOf("Fasse die These in eigenen Worten zusammen."))
    }

    @Test
    fun `questions and chained tasks shape the skeleton`() {
        val question = analyzer.skeletonOf("Was würde ein Kritiker einwenden?")
        val chained = analyzer.skeletonOf("Notiere die These und vergleiche sie danach mit dem Text.")

        assertTrue(question.contains("|frage"))
        assertTrue(chained.contains("|kette"))
    }
}
