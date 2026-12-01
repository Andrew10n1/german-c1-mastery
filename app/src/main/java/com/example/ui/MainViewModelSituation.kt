package com.example.ui

import android.app.Application
import android.content.Context
import android.util.Log
import java.io.File
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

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
                                error.localizedMessage ?: "AI-Bewertung der Situation fehlgeschlagen."
                            )
                        }
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (requestId == situationEvalRequestId) {
                    _situationEvalState.value = SituationEvalUiState.Error(
                        error.localizedMessage ?: "AI-Bewertung der Situation fehlgeschlagen."
                    )
                }
            }
        }
    }
