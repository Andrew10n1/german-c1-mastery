package com.example.ui

import com.example.domain.model.userFacingGerman
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.WritingDiagnosticResult
import kotlinx.coroutines.CancellationException

internal suspend fun MainViewModel.runWritingEvaluation(
        requestId: Int,
        topic: String,
        isRevision: Boolean,
        previousDraft: String?,
        normalizedDraft: String
    ) {
        _writingState.value = WritingEvalUiState.Loading
        try {
            val adaptivePrompt = AdaptiveProductionPrompt(
                promptId = "writing-${topic.hashCode()}",
                promptIndex = 0,
                skill = C1SkillDomain.WRITING,
                titleDe = topic,
                contextDe = topic,
                instructionDe = "Schreibe einen C1-Text zum Thema.",
                targetObjectiveDe = "C1-gerechter Text mit klarer Struktur und passendem Register."
            )
            if (isRevision && previousDraft != null) {
                val previousRound = currentWritingRevisionRound
                    ?: com.example.domain.engine.WritingRevisionRound(
                        roundNumber = 1,
                        draft = previousDraft,
                        assessment = com.example.domain.model.AdaptiveProductionAssessment(
                            scorePercent = 0,
                            dimensionScores = emptyMap(),
                            feedbackDe = "",
                            nextStepDe = "",
                            evaluatorVersion = "previous-session",
                            confidence = 0f
                        ),
                        addressedPreviousFeedback = null,
                        dimensionDeltas = emptyMap(),
                        overallDelta = null
                    )
                val result = diagnosticController.submitWritingRevision(adaptivePrompt, previousRound, normalizedDraft)
                if (requestId != writingEvalRequestId) return
                result.fold(
                    onSuccess = { step ->
                        currentWritingRevisionRound = step.round
                        val assessment = step.round.assessment
                        _writingState.value = WritingEvalUiState.Success(
                            result = WritingDiagnosticResult(
                                estimatedLevel = "C1 (Revision ${step.round.roundNumber})",
                                c1Score = assessment.scorePercent,
                                upgradedText = step.round.draft,
                                diagnosticFeedback = assessment.feedbackDe,
                                detectedArchetypes = emptyList(),
                                transformations = emptyList(),
                                dimensionScores = assessment.dimensionScores,
                                confidence = assessment.confidence
                            ),
                            roundNumber = step.round.roundNumber,
                            isRevision = true
                        )
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        diagnosticController.recordInvalidEvaluation(
                            observationId = "writing_revision_failure_${System.currentTimeMillis()}",
                            taskType = "WRITING_REVISION",
                            itemVersion = "writing-c1-v1",
                            pillar = C1Pillar.RHETORIK,
                            promptId = topic,
                            rawFailure = error.localizedMessage ?: "AI revision assessment failed"
                        )
                        _writingState.value = WritingEvalUiState.Error(
                            error.userFacingGerman("Die Überarbeitung konnte gerade nicht bewertet werden."),
                            canRetry = true,
                            retryTopic = topic
                        )
                    }
                )
                return
            }

            val result = diagnosticController.submitWritingDraft(adaptivePrompt, normalizedDraft)
            if (requestId != writingEvalRequestId) return
            result.fold(
                onSuccess = { step ->
                    currentWritingRevisionRound = step.round
                    val assessment = step.round.assessment
                    val diagnostic = WritingDiagnosticResult(
                        estimatedLevel = "C1 (Runde ${step.round.roundNumber})",
                        c1Score = assessment.scorePercent,
                        upgradedText = assessment.feedbackDe.takeIf { it.isNotBlank() } ?: normalizedDraft,
                        diagnosticFeedback = assessment.feedbackDe,
                        detectedArchetypes = emptyList(),
                        transformations = emptyList(),
                        dimensionScores = assessment.dimensionScores,
                        confidence = assessment.confidence
                    )
                    diagnosticController.recordWritingDiagnostic(diagnostic)
                    // Lane H Fehler-Journal write path (3 Dec 2026, Instinct): real phrase pairs only.
                    diagnostic.transformations
                        .filter { it.originalValidity == com.example.domain.model.WritingOriginalValidity.INCORRECT }
                        .forEach { t ->
                            journalMistake(
                                com.example.domain.errorjournal.MistakeCategory.GRAMMAR,
                                com.example.domain.errorjournal.MistakeSkill.WRITING,
                                t.originalPhrase, t.upgradedPhrase, t.explanation,
                            )
                        }
                    _writingState.value = WritingEvalUiState.Success(
                        result = diagnostic,
                        roundNumber = step.round.roundNumber,
                        isRevision = false
                    )
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    diagnosticController.recordInvalidEvaluation(
                        observationId = "writing_failure_${System.currentTimeMillis()}",
                        taskType = "WRITING",
                        itemVersion = "writing-c1-v1",
                        pillar = C1Pillar.RHETORIK,
                        promptId = topic,
                        rawFailure = error.localizedMessage ?: "AI assessment failed"
                    )
                    _writingState.value = WritingEvalUiState.Error(
                        error.userFacingGerman("Der Text konnte gerade nicht bewertet werden."),
                        canRetry = true,
                        retryTopic = topic
                    )
                }
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            if (requestId == writingEvalRequestId) {
                _writingState.value = WritingEvalUiState.Error(
                    error.userFacingGerman("Der Text konnte gerade nicht bewertet werden."),
                    canRetry = true,
                    retryTopic = topic
                )
            }
        }
    }
