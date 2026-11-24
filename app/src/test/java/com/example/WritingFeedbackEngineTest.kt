package com.example

import com.example.domain.engine.WritingFeedbackEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WritingFeedbackEngineTest {

    @Test
    fun `prompt includes task, essay and rubric dimensions`() {
        val prompt = WritingFeedbackEngine.buildPrompt("Erörtern Sie…", "Mein Text.")
        assertTrue(prompt.contains("Erörtern Sie…"))
        assertTrue(prompt.contains("Mein Text."))
        WritingFeedbackEngine.writingDimensions.forEach { assertTrue(prompt.contains(it)) }
    }

    @Test
    fun `parses a well-formed model response`() {
        val raw = """
            Here is the JSON:
            {"dimensions":[{"dimension":"grammar","score":78,"commentDe":"Gut."},
             {"dimension":"coherence","score":64,"commentDe":" Mehr Konnektoren."}],
             "errorLabels":["KASUS_FALSCH","KONJUNKTION_FEHLT"],
             "improvedVersion":"Bessere Version."}
        """.trimIndent()
        val fb = WritingFeedbackEngine.parse(raw)
        assertEquals(2, fb.dimensions.size)
        assertEquals(71, fb.overallPercent) // (78+64)/2
        assertEquals(listOf("KASUS_FALSCH", "KONJUNKTION_FEHLT"), fb.errorLabels)
        assertEquals("Bessere Version.", fb.improvedVersion)
        assertEquals("gemini", fb.source)
    }

    @Test
    fun `local fallback scores length and connectors deterministically`() {
        val short = WritingFeedbackEngine.localFallback("t", "Kurzer Text.")
        val long = WritingFeedbackEngine.localFallback(
            "t",
            "Obwohl es teuer ist, " + "reist man dennoch gern, indem man plant, wobei Zeit hilft. ".repeat(8)
        )
        assertTrue(long.overallPercent > short.overallPercent)
        assertEquals("local-heuristic", short.source)
    }

    @Test
    fun `writing dimensions are the rubric's written-production subset`() {
        assertTrue(WritingFeedbackEngine.writingDimensions.all { it in C1_WRITING_ALLOWED })
    }

    private val C1_WRITING_ALLOWED = setOf(
        "task_achievement", "coherence", "lexical_range", "grammar"
    )
}
