package com.example.ui

import com.example.domain.model.userFacingGerman
import androidx.lifecycle.viewModelScope
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal fun MainViewModel.evaluateSituationReplyImpl(
        scenarioTitle: String,
        partnerPrompt: String,
        objective: String,
        userReply: String,
        pillar: C1Pillar
    ) {
        if (userReply.isBlank()) {
            _situationEvalState.value = SituationEvalUiState.Error("Bitte gib zuerst eine Antwort ein.")
            return
        }
        val requestId = ++situationEvalRequestId
        val normalizedReply = userReply.trim()
        val trackLabel = controlState.value?.selectedContextTrack?.titleDe ?: ContextTrack.GENERAL.titleDe
        viewModelScope.launch {
            _situationEvalState.value = SituationEvalUiState.Loading
            try {
                val result = geminiService.evaluateSituationTurn(
                    scenarioTitle = scenarioTitle,
                    partnerPrompt = partnerPrompt,
                    objective = objective,
                    userReply = normalizedReply,
                    contextTrackLabel = trackLabel
                )
                result.fold(
                    onSuccess = { feedback ->
                        diagnosticController.recordSituationEvaluation(
                            scenarioTitle = scenarioTitle,
                            userReply = normalizedReply,
                            feedback = feedback,
                            pillar = pillar
                        )
                        if (requestId == situationEvalRequestId) {
                            _situationEvalState.value = SituationEvalUiState.Success(feedback)
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        diagnosticController.recordInvalidEvaluation(
                            observationId = "situation_failure_${scenarioTitle.hashCode()}_${System.currentTimeMillis()}",
                            taskType = "SITUATION_SPEAKING",
                            itemVersion = scenarioTitle,
                            pillar = pillar,
                            promptId = scenarioTitle,
                            rawFailure = error.localizedMessage ?: "AI assessment failed"
                        )
                        if (requestId == situationEvalRequestId) {
                            _situationEvalState.value = SituationEvalUiState.Error(
                                error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
                            )
                        }
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (requestId == situationEvalRequestId) {
                    _situationEvalState.value = SituationEvalUiState.Error(
                        error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
                    )
                }
            }
        }
    }
