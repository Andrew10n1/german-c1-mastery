package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Writing redesign (owner-approved, 4 Dec 2026, Instinct): the same-session
 * rewrite re-check defaults to the FREE local heuristic, never an AI call.
 */
class WritingRevisionLocalCheckTest {

    @Test
    fun `local revision assessment is marked as local heuristic`() {
        val a = WritingFeedbackEngine.localRevisionAssessment(
            taskPrompt = "Schreibe über Stadtentwicklung.",
            essay = "Die Stadt verändert sich. Viele Menschen ziehen um. jedoch bleibt der Kern alt."
        )
        assertEquals("local-heuristic", a.evaluatorVersion)
        assertTrue(a.confidence < 0.5f)
        assertTrue(a.scorePercent in 0..100)
    }

    @Test
    fun `local revision feedback says honestly what was measured`() {
        val a = WritingFeedbackEngine.localRevisionAssessment(
            taskPrompt = "Thema",
            essay = "Ein kurzer Satz."
        )
        assertTrue(a.feedbackDe.contains("Lokale Schnellprüfung"))
        assertTrue(a.nextStepDe.isNotBlank())
    }

    @Test
    fun `connector-rich longer revision scores higher than a bare sentence`() {
        val bare = WritingFeedbackEngine.localRevisionAssessment("t", "Ein Satz.")
        val rich = WritingFeedbackEngine.localRevisionAssessment(
            "t",
            "Die Lage ist komplex, jedoch lösbar. Obwohl viele zweifeln, wobei sie gute Gründe haben, " +
                "bleibt die Richtung klar, indem alle Beteiligten zusammenwirken und dennoch eigene Akzente setzen. " +
                "Zum anderen zeigt die Erfahrung, dass Struktur Vertrauen schafft, dessen Wert nicht hoch genug einzuschätzen ist."
        )
        assertTrue(rich.scorePercent > bare.scorePercent)
    }
}
