package com.example.ui

import com.example.ai.GeminiApiKeyStore
import com.example.domain.model.userFacingGerman
import androidx.lifecycle.viewModelScope
import com.example.domain.model.PersonalizedExercise
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Spontaneous-speaking and naturalness coaching flows cut out of MainViewModel (behavior-preserving). */

internal fun MainViewModel.evaluateSpontaneousExerciseImpl(exercise: PersonalizedExercise, userReply: String) {
    if (userReply.isBlank()) {
        _spontaneousEvalState.value = SpontaneousEvalUiState.Error("Bitte gib zuerst eine Antwort ein.")
        return
    }
    val requestId = ++spontaneousEvalRequestId
    val normalizedReply = userReply.trim()
    viewModelScope.launch {
        _spontaneousEvalState.value = SpontaneousEvalUiState.Loading
        try {
            val result = geminiService.evaluateSpontaneousCounterpart(
                exerciseTitle = exercise.title,
                subRegister = exercise.subRegister,
                speakingPrompt = exercise.speakingTask,
                interactionTwist = exercise.interactionTask,
                userReply = normalizedReply
            )
            result.fold(
                onSuccess = { evaluation ->
                    diagnosticController.recordSpontaneousCoachingEval(
                        exercise = exercise,
                        userReply = normalizedReply,
                        eval = evaluation
                    )
                    if (requestId == spontaneousEvalRequestId) {
                        _spontaneousEvalState.value = SpontaneousEvalUiState.Success(evaluation)
                    }
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    diagnosticController.recordInvalidEvaluation(
                        observationId = "spontaneous_failure_${exercise.id}_${System.currentTimeMillis()}",
                        taskType = "SPONTANEOUS_SPEAKING",
                        itemVersion = exercise.id,
                        pillar = exercise.mappedPillar,
                        promptId = exercise.id,
                        rawFailure = error.localizedMessage ?: "AI assessment failed"
                    )
                    if (requestId == spontaneousEvalRequestId) {
                        _spontaneousEvalState.value = SpontaneousEvalUiState.Error(
                            error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
                        )
                    }
                }
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            if (requestId == spontaneousEvalRequestId) {
                _spontaneousEvalState.value = SpontaneousEvalUiState.Error(
                    error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
                )
            }
        }
    }
}

internal fun MainViewModel.resetSpontaneousEvalImpl() {
    spontaneousEvalRequestId++
    _spontaneousEvalState.value = SpontaneousEvalUiState.Idle
}

internal fun MainViewModel.coachNaturalnessImpl(utterance: String, contextDe: String) {
    if (utterance.isBlank()) {
        naturalnessCoachRequestId++
        naturalnessSaveRequestId++
        _naturalnessCoachState.value = NaturalnessCoachUiState.Error("Schreib oder sprich zuerst einen deutschen Satz.")
        return
    }
    if (!GeminiApiKeyStore.hasApiKey()) {
        naturalnessCoachRequestId++
        naturalnessSaveRequestId++
        _naturalnessCoachState.value = NaturalnessCoachUiState.Error(GEMINI_NO_KEY_MESSAGE_DE, needsApiKey = true)
        return
    }
    val requestId = ++naturalnessCoachRequestId
    naturalnessSaveRequestId++
    val normalizedUtterance = utterance.trim()
    val normalizedContext = contextDe.trim()
    val state = controlState.value ?: return
    viewModelScope.launch {
        _naturalnessCoachState.value = NaturalnessCoachUiState.Loading
        try {
            val result = geminiService.coachNaturalness(
                utterance = normalizedUtterance,
                contextDe = normalizedContext,
                diagnosticBriefing = state.aiDiagnosticBriefing
            )
            result.fold(
                onSuccess = { guidance ->
                    if (requestId == naturalnessCoachRequestId) {
                        _naturalnessCoachState.value = NaturalnessCoachUiState.Success(
                            guidance = guidance,
                            utterance = normalizedUtterance,
                            contextDe = normalizedContext
                        )
                    }
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    if (requestId == naturalnessCoachRequestId) {
                        _naturalnessCoachState.value = NaturalnessCoachUiState.Error(
                            error.userFacingGerman("Der KI-Coach ist gerade nicht erreichbar. Versuch es gleich nochmal.")
                        )
                    }
                }
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            if (requestId == naturalnessCoachRequestId) {
                _naturalnessCoachState.value = NaturalnessCoachUiState.Error(
                    error.userFacingGerman("Der KI-Coach ist gerade nicht erreichbar. Versuch es gleich nochmal.")
                )
            }
        }
    }
}
