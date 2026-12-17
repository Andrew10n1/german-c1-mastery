package com.example.ui

import com.example.domain.engine.WritingRevisionRound
import com.example.domain.engine.WritingRevisionStep
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.model.userFacingGerman
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Owned by the main-thread ViewModel. An identical re-submission is still a new ticket. */
internal class WritingRequests {
    data class Baseline(val round: WritingRevisionRound, val cycleId: String)
    private data class Accepted(val request: WritingSubmissionRequest, val baseline: Baseline)
    class Ticket(val request: WritingSubmissionRequest, val baseline: Baseline?, val cycleId: String)

    private var active: Ticket? = null
    private var accepted: Accepted? = null

    fun begin(raw: WritingSubmissionRequest): Ticket {
        val request = raw.normalized()
        val baseline = accepted?.takeIf {
            request.isRevision && request.promptId == it.request.promptId && request.task == it.request.task &&
                request.originalDraft == (it.request.originalDraft ?: it.request.draft)
        }?.baseline
        return Ticket(request, baseline, baseline?.cycleId ?: UUID.randomUUID().toString()).also { active = it }
    }

    fun isCurrent(ticket: Ticket): Boolean = active === ticket

    fun invalidate(promptId: String? = null) {
        if (promptId == null || active?.request?.promptId == promptId) active = null
    }

    fun clear() {
        active = null
        accepted = null
    }

    suspend fun accept(ticket: Ticket, step: WritingRevisionStep, persist: suspend () -> Unit): Boolean {
        currentCoroutineContext().ensureActive()
        if (!isCurrent(ticket)) return false
        check(step.round.draft == ticket.request.draft)
        check(step.round.roundNumber == (ticket.baseline?.round?.roundNumber ?: 0) + 1)
        persist()
        currentCoroutineContext().ensureActive()
        if (!isCurrent(ticket)) return false
        accepted = Accepted(ticket.request, Baseline(step.round, ticket.cycleId))
        return true
    }
}

internal suspend fun MainViewModel.runWritingEvaluation(ticket: WritingRequests.Ticket) {
    val request = ticket.request
    val adaptivePrompt = AdaptiveProductionPrompt(
        promptId = "writing-${request.promptId}",
        promptIndex = 0,
        skill = C1SkillDomain.WRITING,
        titleDe = request.task,
        contextDe = request.task,
        instructionDe = "Schreibe einen C1-Text zum Thema.",
        targetObjectiveDe = "C1-gerechter Text mit klarer Struktur und passendem Register."
    )
    val baseline = ticket.baseline
    if (request.isRevision && baseline == null) {
        _writingState.value = WritingEvalUiState.Error(
            request,
            "Zu diesem Entwurf fehlt eine passende Bewertung. Geh zurück und lass den ersten Entwurf bewerten. Deine Überarbeitung bleibt erhalten."
        )
        return
    }
    if (baseline != null && request.draft == baseline.round.draft) {
        _writingState.value = WritingEvalUiState.Error(request, "Dieser Text wurde schon bewertet. Überarbeite ihn, bevor du ihn erneut bewertest.")
        return
    }
    if (baseline != null && baseline.round.roundNumber >= com.example.domain.engine.WritingRevisionLoop.DEFAULT_MAX_ROUNDS) {
        _writingState.value = WritingEvalUiState.Error(request, "Die Bewertungsrunde ist abgeschlossen. Bewerte den ersten Entwurf erneut, wenn du mit einem neuen Schreibzyklus fortfahren willst.")
        return
    }
    try {
        val evaluated = if (baseline == null) diagnosticController.evaluateWritingDraft(adaptivePrompt, request.draft)
            else diagnosticController.evaluateWritingRevision(adaptivePrompt, baseline.round, request.draft)
        currentCoroutineContext().ensureActive()
        if (!writingRequests.isCurrent(ticket)) return
        val step = evaluated.getOrThrow()
        val assessment = step.round.assessment
        val diagnostic = WritingDiagnosticResult(
            estimatedLevel = if (request.isRevision) "C1 (Revision ${step.round.roundNumber})" else "C1 (Runde ${step.round.roundNumber})",
            c1Score = assessment.scorePercent,
            upgradedText = if (request.isRevision) step.round.draft else assessment.feedbackDe.ifBlank { request.draft },
            diagnosticFeedback = assessment.feedbackDe,
            detectedArchetypes = emptyList(),
            transformations = emptyList(),
            dimensionScores = assessment.dimensionScores,
            confidence = assessment.confidence
        )
        if (!writingRequests.accept(ticket, step) {
                diagnosticController.recordAcceptedWritingRound(adaptivePrompt, step, ticket.cycleId)
            }) return
        if (!request.isRevision) diagnosticController.recordWritingDiagnostic(diagnostic)
        currentCoroutineContext().ensureActive()
        if (writingRequests.isCurrent(ticket)) {
            _writingState.value = WritingEvalUiState.Success(request, diagnostic, step.round.roundNumber, step.round.overallDelta)
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        currentCoroutineContext().ensureActive()
        if (!writingRequests.isCurrent(ticket)) return
        diagnosticController.recordInvalidEvaluation(
            observationId = "writing_failure_${UUID.randomUUID()}",
            taskType = if (request.isRevision) "WRITING_REVISION" else "WRITING",
            itemVersion = "writing-c1-v1",
            pillar = C1Pillar.RHETORIK,
            promptId = request.promptId,
            rawFailure = error.localizedMessage ?: "Writing assessment failed"
        )
        if (writingRequests.isCurrent(ticket)) {
            val fallback = if (request.isRevision) "Die Überarbeitung konnte gerade nicht bewertet werden."
                else "Der Text konnte gerade nicht bewertet werden."
            _writingState.value = WritingEvalUiState.Error(request, error.userFacingGerman(fallback), canRetry = true)
        }
    }
}
