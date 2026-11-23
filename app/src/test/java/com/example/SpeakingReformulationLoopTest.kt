package com.example

import com.example.domain.engine.NaturalnessGuidance
import com.example.domain.engine.RegisterOption
import com.example.domain.engine.SpeakingReformulationLoop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeakingReformulationLoopTest {
    private val guidance = NaturalnessGuidance(
        understoodIntent = true,
        unnaturalFormDe = "Ich mache eine Entscheidung",
        options = listOf(
            RegisterOption("neutral", "neutral", "Ich entscheide mich."),
            RegisterOption("professional", "professionell", "Ich treffe eine Entscheidung."),
        ),
        whyDe = "Das Verb 'machen' wirkt hier unbeholfen.",
        reusePromptDe = "Wie würdest du im Büro sagen, dass du dich entschieden hast?",
        evaluatorVersion = "test"
    )

    @Test
    fun `prioritize returns at most two issues with naturalness first`() {
        val issues = SpeakingReformulationLoop.prioritize(guidance)
        assertEquals(2, issues.size)
        assertEquals("Natürlichkeit", issues.first().labelDe)
        assertTrue(issues.first().detailDe.contains("mache eine Entscheidung"))
        assertEquals("Register", issues[1].labelDe)
    }

    @Test
    fun `prioritize falls back to reason when no unnatural form`() {
        assertTrue(SpeakingReformulationLoop.prioritize(guidance.copy(unnaturalFormDe = null)).any { it.labelDe == "Ausdruck" })
    }

    @Test
    fun `unchanged reformulation is rejected`() {
        assertTrue(SpeakingReformulationLoop.isUnchanged("Ich mache das.", "  ich mache das.  "))
        assertFalse(SpeakingReformulationLoop.canSubmit("Ich mache das.", "ich mache das."))
    }

    @Test
    fun `genuine reformulation is accepted, blank is not`() {
        assertFalse(SpeakingReformulationLoop.isUnchanged("Ich mache das.", "Ich entscheide mich."))
        assertTrue(SpeakingReformulationLoop.canSubmit("Ich mache das.", "Ich entscheide mich."))
        assertFalse(SpeakingReformulationLoop.canSubmit("Ich mache das.", ""))
    }
}
