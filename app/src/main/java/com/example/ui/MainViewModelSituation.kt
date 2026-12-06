package com.example.ui

import androidx.lifecycle.viewModelScope
import com.example.ai.AiCallState
import com.example.ai.AiFailure
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Situation-speaking evaluation; outcome comes from the shared [AiCallState] wrapper (Track F). */
private const val SITUATION_UNAVAILABLE_DE =
    "Das hat gerade nicht geklappt. Versuch es gleich nochmal."

internal fun MainViewModel.evaluateSituationReplyImpl(
        scenarioTitle: String,
        partnerPrompt: String,
        objective: String,
        userReply: String,
        pillar: C1Pillar
    ) {
        if (userReply.isBlank()) {
            _situationEvalState.value =
                SituationEvalUiState.Error(AiFailure.inputRejected("Bitte gib zuerst eine Antwort ein."))
            return
        }
        val requestId = ++situationEvalRequestId
        val normalizedReply = userReply.trim()
        val trackLabel = controlState.value?.selectedContextTrack?.titleDe ?: ContextTrack.GENERAL.titleDe
        launchGuarded {
            _situationEvalState.value = SituationEvalUiState.Loading
            try {
                when (val outcome = geminiService.runCall(SITUATION_UNAVAILABLE_DE) {
                    geminiService.evaluateSituationTurn(
                        scenarioTitle = scenarioTitle,
                        partnerPrompt = partnerPrompt,
                        objective = objective,
                        userReply = normalizedReply,
                        contextTrackLabel = trackLabel
                    )
                }) {
                    is AiCallState.Success -> {
                        diagnosticController.recordSituationEvaluation(
                            scenarioTitle = scenarioTitle,
                            userReply = normalizedReply,
                            feedback = outcome.value,
                            pillar = pillar
                        )
                        if (requestId == situationEvalRequestId) {
                            _situationEvalState.value = SituationEvalUiState.Success(outcome.value)
                        }
                    }

                    is AiCallState.Error -> {
                        diagnosticController.recordInvalidEvaluation(
                            observationId = "situation_failure_${scenarioTitle.hashCode()}_${System.currentTimeMillis()}",
                            taskType = "SITUATION_SPEAKING",
                            itemVersion = scenarioTitle,
                            pillar = pillar,
                            promptId = scenarioTitle,
                            rawFailure = outcome.failure.technicalDetail ?: "AI assessment failed"
                        )
                        if (requestId == situationEvalRequestId) {
                            _situationEvalState.value = SituationEvalUiState.Error(outcome.failure)
                        }
                    }

                    AiCallState.Loading -> Unit
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (requestId == situationEvalRequestId) {
                    _situationEvalState.value =
                        SituationEvalUiState.Error(AiFailure.from(error, SITUATION_UNAVAILABLE_DE))
                }
            }
        }
    }
