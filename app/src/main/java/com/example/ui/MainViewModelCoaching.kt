package com.example.ui

import androidx.lifecycle.viewModelScope
import com.example.ai.AiCallState
import com.example.ai.AiFailure
import com.example.domain.model.PersonalizedExercise
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Spontaneous-speaking and naturalness coaching flows cut out of MainViewModel (behavior-preserving). */

/*
 * Track F (6 Dec 2026): both flows below take their outcome from the one
 * shared [AiCallState] wrapper, so a failed Gemini call always reaches the
 * learner as honest error text instead of a spinner, a silent idle state or
 * invented feedback.
 */
private const val SPONTANEOUS_UNAVAILABLE_DE =
    "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
private const val COACH_UNAVAILABLE_DE =
    "Der KI-Coach ist gerade nicht erreichbar. Versuch es gleich nochmal."

internal fun MainViewModel.evaluateSpontaneousExerciseImpl(exercise: PersonalizedExercise, userReply: String) {
    if (userReply.isBlank()) {
        _spontaneousEvalState.value =
            SpontaneousEvalUiState.Error(AiFailure.inputRejected("Bitte gib zuerst eine Antwort ein."))
        return
    }
    val requestId = ++spontaneousEvalRequestId
    val normalizedReply = userReply.trim()
    launchGuarded {
        _spontaneousEvalState.value = SpontaneousEvalUiState.Loading
        try {
            when (val outcome = geminiService.runCall(SPONTANEOUS_UNAVAILABLE_DE) {
                geminiService.evaluateSpontaneousCounterpart(
                    exerciseTitle = exercise.title,
                    subRegister = exercise.subRegister,
                    speakingPrompt = exercise.speakingTask,
                    interactionTwist = exercise.interactionTask,
                    userReply = normalizedReply
                )
            }) {
                is AiCallState.Success -> {
                    diagnosticController.recordSpontaneousCoachingEval(
                        exercise = exercise,
                        userReply = normalizedReply,
                        eval = outcome.value
                    )
                    if (requestId == spontaneousEvalRequestId) {
                        _spontaneousEvalState.value = SpontaneousEvalUiState.Success(outcome.value)
                    }
                }

                is AiCallState.Error -> {
                    diagnosticController.recordInvalidEvaluation(
                        observationId = "spontaneous_failure_${exercise.id}_${System.currentTimeMillis()}",
                        taskType = "SPONTANEOUS_SPEAKING",
                        itemVersion = exercise.id,
                        pillar = exercise.mappedPillar,
                        promptId = exercise.id,
                        rawFailure = outcome.failure.technicalDetail ?: "AI assessment failed"
                    )
                    if (requestId == spontaneousEvalRequestId) {
                        _spontaneousEvalState.value = SpontaneousEvalUiState.Error(outcome.failure)
                    }
                }

                AiCallState.Loading -> Unit
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            if (requestId == spontaneousEvalRequestId) {
                _spontaneousEvalState.value =
                    SpontaneousEvalUiState.Error(AiFailure.from(error, SPONTANEOUS_UNAVAILABLE_DE))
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
        _naturalnessCoachState.value =
            NaturalnessCoachUiState.Error(AiFailure.inputRejected("Schreib oder sprich zuerst einen deutschen Satz."))
        return
    }
    val requestId = ++naturalnessCoachRequestId
    naturalnessSaveRequestId++
    val normalizedUtterance = utterance.trim()
    val normalizedContext = contextDe.trim()
    val state = controlState.value ?: return
    launchGuarded {
        _naturalnessCoachState.value = NaturalnessCoachUiState.Loading
        try {
            when (val outcome = geminiService.runCall(COACH_UNAVAILABLE_DE) {
                geminiService.coachNaturalness(
                    utterance = normalizedUtterance,
                    contextDe = normalizedContext,
                    diagnosticBriefing = state.aiDiagnosticBriefing
                )
            }) {
                is AiCallState.Success -> {
                    if (requestId == naturalnessCoachRequestId) {
                        _naturalnessCoachState.value = NaturalnessCoachUiState.Success(
                            guidance = outcome.value,
                            utterance = normalizedUtterance,
                            contextDe = normalizedContext
                        )
                    }
                }

                is AiCallState.Error -> {
                    if (requestId == naturalnessCoachRequestId) {
                        _naturalnessCoachState.value = NaturalnessCoachUiState.Error(outcome.failure)
                    }
                }

                AiCallState.Loading -> Unit
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            if (requestId == naturalnessCoachRequestId) {
                _naturalnessCoachState.value =
                    NaturalnessCoachUiState.Error(AiFailure.from(error, COACH_UNAVAILABLE_DE))
            }
        }
    }
}
