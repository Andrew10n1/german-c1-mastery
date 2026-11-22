package com.example

import com.example.domain.engine.WritingRevisionAssessment
import com.example.domain.engine.WritingRevisionLoop
import com.example.domain.engine.WritingRevisionOutcome
import com.example.domain.model.AdaptiveProductionAssessment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM coverage of the writing feedback and revision loop (doc 1 §9 P1):
 * deltas, verdicts, the honest round cap and the unchanged-draft guard.
 */
class WritingRevisionLoopTest {

    private val loop = WritingRevisionLoop()

    private fun assessment(
        score: Int,
        grammar: Int,
        lexical: Int,
        coherence: Int,
        task: Int,
        naturalness: Int
    ) = AdaptiveProductionAssessment(
        scorePercent = score,
        dimensionScores = mapOf(
            "grammar" to grammar,
            "lexicalRange" to lexical,
            "coherence" to coherence,
            "taskAchievement" to task,
            "naturalness" to naturalness
        ),
        feedbackDe = "Feedback.",
        nextStepDe = "Naechster Schritt.",
        confidence = 0.9f,
        evaluatorVersion = "test-evaluator"
    )

    @Test
    fun `first draft below target asks for revision and names the weak dimensions`() {
        val step = loop.firstRound(
            draft = "Erster Entwurf.",
            assessment = assessment(score = 72, grammar = 78, lexical = 62, coherence = 80, task = 76, naturalness = 64)
        )

        assertEquals(1, step.round.roundNumber)
        assertEquals(WritingRevisionOutcome.REVISE_AGAIN, step.outcome)
        assertEquals(null, step.round.addressedPreviousFeedback)
        assertTrue(step.round.dimensionDeltas.isEmpty())
        assertEquals(listOf("lexicalRange", "naturalness"), step.focusDimensions)
    }

    @Test
    fun `revision that addresses the feedback and clears the floors reaches the target`() {
        val first = loop.firstRound(
            draft = "Erster Entwurf.",
            assessment = assessment(score = 72, grammar = 78, lexical = 62, coherence = 80, task = 76, naturalness = 64)
        )
        val revised = assessment(score = 83, grammar = 82, lexical = 78, coherence = 84, task = 82, naturalness = 85)

        val step = loop.revisionRound(
            previous = first.round,
            revisedDraft = "Ueberarbeiteter Entwurf.",
            evaluation = WritingRevisionAssessment(revised, addressedPreviousFeedback = true)
        )

        assertEquals(2, step.round.roundNumber)
        assertEquals(WritingRevisionOutcome.TARGET_REACHED, step.outcome)
        assertEquals(11, step.round.overallDelta)
        assertEquals(16, step.round.dimensionDeltas.getValue("lexicalRange"))
        assertEquals(21, step.round.dimensionDeltas.getValue("naturalness"))
        assertTrue(step.focusDimensions.isEmpty())
    }

    @Test
    fun `high-scoring revision that ignored the feedback is not a pass`() {
        val first = loop.firstRound(
            draft = "Erster Entwurf.",
            assessment = assessment(score = 70, grammar = 74, lexical = 60, coherence = 78, task = 74, naturalness = 64)
        )
        val polishedElsewhere = assessment(score = 84, grammar = 86, lexical = 82, coherence = 86, task = 84, naturalness = 82)

        val step = loop.revisionRound(
            previous = first.round,
            revisedDraft = "Ueberarbeitet, aber am Rueckmeldungsziel vorbei.",
            evaluation = WritingRevisionAssessment(polishedElsewhere, addressedPreviousFeedback = false)
        )

        assertEquals(WritingRevisionOutcome.REVISE_AGAIN, step.outcome)
    }

    @Test
    fun `round cap without the target is an honest non-pass`() {
        var step = loop.firstRound(
            draft = "Entwurf eins.",
            assessment = assessment(score = 62, grammar = 64, lexical = 58, coherence = 66, task = 62, naturalness = 60)
        )
        step = loop.revisionRound(
            previous = step.round,
            revisedDraft = "Entwurf zwei.",
            evaluation = WritingRevisionAssessment(
                assessment(score = 70, grammar = 72, lexical = 66, coherence = 72, task = 70, naturalness = 68),
                addressedPreviousFeedback = true
            )
        )
        assertEquals(WritingRevisionOutcome.REVISE_AGAIN, step.outcome)

        step = loop.revisionRound(
            previous = step.round,
            revisedDraft = "Entwurf drei.",
            evaluation = WritingRevisionAssessment(
                assessment(score = 76, grammar = 78, lexical = 72, coherence = 78, task = 76, naturalness = 74),
                addressedPreviousFeedback = true
            )
        )

        assertEquals(3, step.round.roundNumber)
        assertEquals(WritingRevisionOutcome.MAX_ROUNDS_REACHED, step.outcome)
        assertEquals(6, step.round.overallDelta)
    }

    @Test
    fun `unchanged resubmission is detected despite whitespace and case noise`() {
        assertTrue(loop.isUnchanged("  Der   Entwurf steht. ", "der entwurf steht."))
        assertFalse(loop.isUnchanged("Der Entwurf steht.", "Der ueberarbeitete Entwurf steht."))
    }

    @Test
    fun `regressed dimensions join the focus list`() {
        val first = loop.firstRound(
            draft = "Entwurf eins.",
            assessment = assessment(score = 74, grammar = 76, lexical = 74, coherence = 76, task = 74, naturalness = 70)
        )
        val regressed = assessment(score = 73, grammar = 68, lexical = 78, coherence = 76, task = 74, naturalness = 70)

        val step = loop.revisionRound(
            previous = first.round,
            revisedDraft = "Entwurf zwei.",
            evaluation = WritingRevisionAssessment(regressed, addressedPreviousFeedback = true)
        )

        assertEquals(-8, step.round.dimensionDeltas.getValue("grammar"))
        assertEquals(listOf("grammar"), step.focusDimensions)
    }
}
