package com.example.ui

import com.example.domain.engine.WritingRevisionAssessment
import com.example.domain.engine.WritingRevisionLoop
import com.example.domain.model.AdaptiveProductionAssessment
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WritingRequestsTest {
    private val loop = WritingRevisionLoop()
    private val draft = WritingSubmissionRequest("prompt-a", "Aufgabe A", "Erster Entwurf")
    private fun mark(score: Int) = AdaptiveProductionAssessment(
        scorePercent = score, dimensionScores = emptyMap(), feedbackDe = "Test", nextStepDe = "Test",
        evaluatorVersion = "local-fixture", confidence = .8f
    )

    @Test fun lateSupersededResultCannotEnterTheEvidenceWriterOrChangeTheBaseline() = runBlocking {
        val coordinator = WritingRequests()
        val first = coordinator.begin(draft)
        assertTrue(coordinator.accept(first, loop.firstRound(draft.draft, mark(65))) {})
        val oldRequest = draft.copy(draft = "Alte Überarbeitung", originalDraft = draft.draft)
        val old = coordinator.begin(oldRequest)
        val done = CompletableDeferred<Unit>()
        val persisted = mutableListOf<Int>()
        val late = async(start = CoroutineStart.UNDISPATCHED) {
            done.await()
            val step = loop.revisionRound(requireNotNull(old.baseline).round, oldRequest.draft, WritingRevisionAssessment(mark(71), true))
            coordinator.accept(old, step) { persisted.add(71) }
        }
        val latest = coordinator.begin(oldRequest.copy(draft = "Aktuelle Überarbeitung"))
        val accepted = loop.revisionRound(requireNotNull(latest.baseline).round, latest.request.draft, WritingRevisionAssessment(mark(83), true))
        assertTrue(coordinator.accept(latest, accepted) { persisted.add(83) })
        done.complete(Unit)
        assertFalse(late.await())
        assertEquals(listOf(83), persisted)
        val next = coordinator.begin(latest.request.copy(draft = "Nächste Überarbeitung"))
        assertEquals(83, next.baseline?.round?.assessment?.scorePercent)
        assertEquals(18, accepted.round.overallDelta)
    }

    @Test fun exactRetryPreservesPhaseAndBaselineButMissingOrWrongDraftDoesNotInventOne() = runBlocking {
        val revision = draft.copy(draft = "Neuer Text", originalDraft = draft.draft)
        assertNull(WritingRequests().begin(revision).baseline)
        val coordinator = WritingRequests()
        val first = coordinator.begin(draft)
        assertTrue(coordinator.accept(first, loop.firstRound(draft.draft, mark(65))) {})
        val failed = coordinator.begin(revision)
        val retry = coordinator.begin(revision)
        assertNotEquals(failed, retry)
        assertFalse(coordinator.isCurrent(failed))
        assertEquals(failed.request, retry.request)
        assertTrue(retry.request.isRevision)
        assertEquals(first.cycleId, retry.cycleId)
        assertEquals(draft.draft, retry.baseline?.round?.draft)
        assertEquals(65, retry.baseline?.round?.assessment?.scorePercent)
        assertNull(coordinator.begin(revision.copy(originalDraft = "Anderer Entwurf")).baseline)
        assertNull(coordinator.begin(revision.copy(promptId = "prompt-b")).baseline)
    }
}
