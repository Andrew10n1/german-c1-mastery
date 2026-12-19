package com.example.ui

import com.example.domain.engine.WritingRevisionAssessment
import com.example.domain.engine.WritingRevisionLoop
import com.example.domain.model.AdaptiveProductionAssessment
import org.junit.Assert.*
import org.junit.Test

class WritingAttemptLifecycleTest {
    private val cycle = WritingAttemptLifecycle()
    private val original = WritingAssessmentTarget("Aufgabe A", "Das ist der erste Entwurf.", false)
    private val revision = original.copy(draft = "Meine Überarbeitung ist präziser.", isRevision = true, originalDraft = original.draft)
    private val loop = WritingRevisionLoop()
    private fun score(value: Int) = AdaptiveProductionAssessment(value, mapOf("structure" to value), "Hinweis", "Nächster Schritt", .8f, "fixture")
    private fun start(target: WritingAssessmentTarget) = (cycle.start(target) as WritingAttemptLifecycle.Start.Ready).attempt
    private fun firstRound() = loop.firstRound(original.draft, score(52)).round.also { cycle.succeed(start(original), it) }

    @Test fun failedRevisionRetriesTheSameTextAndPreviousAssessmentExactlyOnce() {
        val first = firstRound()
        val pending = start(revision)
        assertEquals(first, pending.previous)
        assertEquals(WritingAttemptLifecycle.Start.Ignored, cycle.start(revision))
        assertNull(cycle.retry(revision.topic))
        assertTrue(cycle.fail(pending))
        assertNull(cycle.retry("Aufgabe B"))
        val retry = requireNotNull(cycle.retry(revision.topic))
        assertNotEquals(pending.id, retry.id)
        assertEquals(pending.target, retry.target)
        assertSame(first, retry.previous)
        assertFalse(cycle.fail(pending))
        assertNull(cycle.retry(revision.topic))
        val round = loop.revisionRound(requireNotNull(retry.previous), retry.target.draft,
            WritingRevisionAssessment(score(73), true)).round
        assertTrue(cycle.succeed(retry, round))
        assertEquals(2, round.roundNumber)
        assertEquals(21, round.overallDelta)
    }

    @Test fun restartingOrChangingTheOriginalCannotReuseOldEvidence() {
        firstRound()
        assertTrue(cycle.start(revision.copy(topic = "Aufgabe B")) is WritingAttemptLifecycle.Start.Refused)
        assertTrue(cycle.start(revision.copy(originalDraft = "Anderer Entwurf.")) is WritingAttemptLifecycle.Start.Refused)
        val pending = start(revision)
        cycle.reset()
        assertFalse(cycle.accepts(pending))
        assertFalse(cycle.fail(pending))
        assertNull(cycle.retry(revision.topic))
        assertTrue(cycle.start(revision) is WritingAttemptLifecycle.Start.Refused)
    }

    @Test fun staleResponseCannotSetNewRoundAndRevisionsUseImmediatelyPreviousResult() {
        firstRound()
        val a = start(revision)
        val second = loop.revisionRound(requireNotNull(a.previous), revision.draft, WritingRevisionAssessment(score(73), true)).round
        assertTrue(cycle.succeed(a, second))
        assertEquals(WritingAttemptLifecycle.Start.Ignored, cycle.start(revision))
        val b = start(revision.copy(draft = "Meine dritte Fassung hat ein neues Beispiel."))
        assertFalse(cycle.succeed(a, second))
        assertSame(second, b.previous)
        val third = loop.revisionRound(requireNotNull(b.previous), b.target.draft, WritingRevisionAssessment(score(75), true)).round
        assertEquals(2, third.overallDelta)
        assertTrue(cycle.succeed(b, third))
        assertTrue(cycle.start(revision.copy(draft = "Noch eine vierte Fassung.")) is WritingAttemptLifecycle.Start.Refused)
    }
}
