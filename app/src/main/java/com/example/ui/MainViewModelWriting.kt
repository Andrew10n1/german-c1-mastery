package com.example.ui

import com.example.domain.model.userFacingGerman
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.WritingDiagnosticResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal suspend fun MainViewModel.runWritingEvaluation(attempt: WritingAttemptLifecycle.Attempt) {
    val target = attempt.target
    if (!writingAttempts.accepts(attempt)) return
    try {
        val prompt = AdaptiveProductionPrompt(
            promptId = "writing-${target.topic.hashCode()}",
            promptIndex = 0,
            skill = C1SkillDomain.WRITING,
            titleDe = target.topic,
            contextDe = target.topic,
            instructionDe = "Schreibe einen C1-Text zum Thema.",
            targetObjectiveDe = "C1-gerechter Text mit klarer Struktur und passendem Register."
        )
        val result = if (attempt.previous != null) {
            diagnosticController.submitWritingRevision(prompt, attempt.previous, target.draft)
        } else {
            diagnosticController.submitWritingDraft(prompt, target.draft)
        }
        currentCoroutineContext().ensureActive()
        if (!writingAttempts.accepts(attempt)) return
        val step = result.getOrThrow()
        val round = step.round
        val assessment = round.assessment
        val diagnostic = WritingDiagnosticResult(
            estimatedLevel = if (target.isRevision) "C1 (Revision ${round.roundNumber})" else "C1 (Runde ${round.roundNumber})",
            c1Score = assessment.scorePercent,
            upgradedText = if (target.isRevision) round.draft else assessment.feedbackDe.ifBlank { target.draft },
            diagnosticFeedback = assessment.feedbackDe,
            detectedArchetypes = emptyList(),
            transformations = emptyList(),
            dimensionScores = assessment.dimensionScores,
            confidence = assessment.confidence
        )
        if (writingAttempts.succeed(attempt, round)) {
            val feedback = WritingEvalUiState.Success(
                diagnostic, round.roundNumber, target.isRevision, target, round.overallDelta
            )
            lastWritingSuccess = feedback
            _writingState.value = feedback
            if (!target.isRevision) diagnosticController.recordWritingDiagnostic(diagnostic)
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        if (!writingAttempts.fail(attempt)) throw error
        val fallback = if (target.isRevision) "Die Überarbeitung konnte gerade nicht bewertet werden."
            else "Der Text konnte gerade nicht bewertet werden."
        _writingState.value = WritingEvalUiState.Error(
            error.userFacingGerman(fallback), canRetry = true, target = target
        )
        diagnosticController.recordInvalidEvaluation(
            observationId = "writing_failure_${System.currentTimeMillis()}",
            taskType = if (target.isRevision) "WRITING_REVISION" else "WRITING",
            itemVersion = "writing-c1-v1",
            pillar = C1Pillar.RHETORIK,
            promptId = target.topic,
            rawFailure = error.localizedMessage ?: "Writing assessment failed"
        )
    }
}
