package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for DiscussionFeedback.kt (worker B, completion run).
 *
 * Replies are test German written for the engine's own starters
 * (DiscussionEngine.moveStems) — they exercise detection, never certify
 * German. The score assertions pin the documented formula (concession 30
 * + counter 30 + other moves 10 each, max 30 + ≥2 perspectives 10).
 */
class DiscussionFeedbackTest {

    private val topic = DiscussionEngine.topics.first() // "ai"
    private val efficiency = topic.perspectives[0].id
    private val risk = topic.perspectives[1].id

    @Test
    fun `concession stem is detected with its verbatim excerpt`() {
        val evidence = DiscussionFeedbackEvaluator.detectMoves(
            "Zugegebenermaßen hat die Gegenseite einen Punkt. Trotzdem bleibt mein Einwand bestehen."
        )
        assertEquals(listOf(ArgumentMove.CONCEDE), evidence.map { it.move })
        assertEquals("zugegebenermaßen", evidence.first().matchedPhrase)
        assertTrue(evidence.first().replyExcerpt.contains("Zugegebenermaßen"))
    }

    @Test
    fun `counter stem is detected and plain opinion is not`() {
        val counter = DiscussionFeedbackEvaluator.detectMoves(
            "Da würde ich widersprechen, weil die Zahlen das Gegenteil zeigen."
        )
        assertEquals(listOf(ArgumentMove.COUNTER), counter.map { it.move })
        assertTrue(
            "a reply without any starter detects nothing — absence is reported, not filled in",
            DiscussionFeedbackEvaluator.detectMoves("Ich finde das gut und wichtig.").isEmpty()
        )
    }

    @Test
    fun `several moves in one reply are all detected`() {
        val evidence = DiscussionFeedbackEvaluator.detectMoves(
            "Meiner Ansicht nach spart KI Zeit. Ein Grund dafür ist die Automatisierung. " +
                "Ich bin mir nicht sicher, ob das für alle Berufe gilt."
        )
        assertEquals(
            setOf(
                ArgumentMove.EXPRESS_OPINION,
                ArgumentMove.SUPPORT,
                ArgumentMove.UNCERTAINTY
            ),
            evidence.map { it.move }.toSet()
        )
    }

    @Test
    fun `evaluation scores concession counter moves and perspectives by the documented formula`() {
        val turns = listOf(
            DiscussionTurn(topic.id, efficiency, "Meiner Ansicht nach spart KI Zeit im Alltag."),
            DiscussionTurn(topic.id, risk, "Zugegebenermaßen entlastet KI viele Teams."),
            DiscussionTurn(topic.id, risk, "Da würde ich widersprechen, weil Verantwortung verlagert wird.")
        )
        val feedback = DiscussionFeedbackEvaluator.evaluate(topic, turns)
        assertEquals(3, feedback.turnsEvaluated)
        assertTrue(feedback.concessionUsed)
        assertTrue(feedback.counterUsed)
        assertEquals(listOf(efficiency, risk), feedback.perspectivesAddressed.sorted())
        // 30 (concede) + 30 (counter) + 10 (one other move: opinion) + 10 (2 perspectives)
        assertEquals(80, feedback.scorePercent)
        assertTrue("next step moves on once concede/counter/perspectives are covered",
            feedback.nextStepDe.contains("weitere Moves"))
        assertTrue(feedback.limitationDe.contains("nur nachgewiesene Moves"))
    }

    @Test
    fun `evaluation without concession asks for it first`() {
        val turns = listOf(
            DiscussionTurn(topic.id, efficiency, "Meiner Ansicht nach spart KI Zeit."),
            DiscussionTurn(topic.id, efficiency, "Ein Grund dafür ist die Automatisierung.")
        )
        val feedback = DiscussionFeedbackEvaluator.evaluate(topic, turns)
        assertFalse(feedback.concessionUsed)
        assertFalse(feedback.counterUsed)
        // 0 + 0 + 20 (two other moves) + 0 (one perspective) = 20
        assertEquals(20, feedback.scorePercent)
        assertTrue(feedback.nextStepDe.contains("Zugeständnis"))
    }

    @Test
    fun `foreign perspective ids do not count toward perspective coverage`() {
        // D-57: the old code counted any distinct perspectiveId on the turns,
        // including ids from other topics — two foreign ids earned the
        // "≥2 perspectives" 10 points.
        val turns = listOf(
            DiscussionTurn(topic.id, "foreign_a", "Ich finde das gut und wichtig."),
            DiscussionTurn(topic.id, "foreign_b", "Ich finde das gut und wichtig.")
        )
        val feedback = DiscussionFeedbackEvaluator.evaluate(topic, turns)
        assertEquals(emptyList<String>(), feedback.perspectivesAddressed)
        assertEquals(0, feedback.scorePercent)
    }

    @Test
    fun `evaluation with no turns scores zero and asks for a first move`() {
        val feedback = DiscussionFeedbackEvaluator.evaluate(topic, emptyList())
        assertEquals(0, feedback.turnsEvaluated)
        assertEquals(0, feedback.scorePercent)
        assertTrue(feedback.nextStepDe.contains("Zugeständnis"))
    }

    @Test
    fun `a topic is complete only after three argued turns with a concession or counter`() {
        val incomplete = DiscussionProgress.EMPTY
            .recordTurn(DiscussionTurn(topic.id, efficiency, "Meiner Ansicht nach spart KI Zeit."))
            .recordTurn(DiscussionTurn(topic.id, risk, "Ein Grund dafür ist die Automatisierung."))
        assertFalse(incomplete.isTopicComplete(topic.id))
        val argued = incomplete.recordTurn(
            DiscussionTurn(topic.id, risk, "Zugegebenermaßen gibt es auch Risiken.")
        )
        assertTrue(argued.isTopicComplete(topic.id))
        assertEquals(1, argued.completedTopicCount)
        val merelyTalkative = DiscussionProgress.EMPTY
            .recordTurn(DiscussionTurn(topic.id, efficiency, "Meiner Ansicht nach spart KI Zeit."))
            .recordTurn(DiscussionTurn(topic.id, efficiency, "Ein Grund dafür ist die Automatisierung."))
            .recordTurn(DiscussionTurn(topic.id, risk, "Um zusammenzufassen: KI verändert Arbeit."))
        assertFalse(
            "three turns without concession or counter do not complete a topic",
            merelyTalkative.isTopicComplete(topic.id)
        )
    }

    @Test
    fun `progress records turns per topic without mixing topics`() {
        val other = DiscussionEngine.topics[1]
        val progress = DiscussionProgress.EMPTY
            .recordTurn(DiscussionTurn(topic.id, efficiency, "Meiner Ansicht nach spart KI Zeit."))
            .recordTurn(DiscussionTurn(other.id, null, "Meiner Ansicht nach ist Mobilität wichtig."))
        assertEquals(1, progress.turnsFor(topic.id).size)
        assertEquals(1, progress.turnsFor(other.id).size)
        assertEquals(2, progress.discussedTopicCount)
        assertEquals(0, progress.completedTopicCount)
    }
}
