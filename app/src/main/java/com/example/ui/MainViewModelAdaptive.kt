package com.example.ui

import android.app.Application
import android.content.Context
import android.util.Log
import java.io.File
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.domain.engine.AdaptiveRemediationPlanner
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.AdaptiveProductionPrompt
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

internal fun MainViewModel.evaluateAdaptiveProductionResponseImpl(
        task: AdaptiveLearningTaskEntity,
        prompt: AdaptiveProductionPrompt,
        response: String
    ) {
        if (response.isBlank()) {
            adaptiveProductionEvalRequestId++
            _adaptiveProductionEval.value = AdaptiveProductionEvalUiState.Error(
                prompt.promptId,
                "Bitte gib zuerst eine bewertbare Antwort ab."
            )
            return
        }
        val state = controlState.value ?: return
        val plan = AdaptiveRemediationPlanner.toPlan(task)
            ?: run {
                adaptiveProductionEvalRequestId++
                _adaptiveProductionEval.value = AdaptiveProductionEvalUiState.Error(
                    prompt.promptId,
                    "Die adaptive Aufgabe ist nicht mehr verfügbar."
                )
                return
            }
        val requestId = ++adaptiveProductionEvalRequestId
        val normalizedResponse = response.trim()
        viewModelScope.launch {
            _adaptiveProductionEval.value = AdaptiveProductionEvalUiState.Loading(prompt.promptId)
            try {
                val result = geminiService.evaluateAdaptiveProductionResponse(
                    plan = plan,
                    prompt = prompt,
                    response = normalizedResponse,
                    diagnosticBriefing = state.aiDiagnosticBriefing
                )
                result.fold(
                    onSuccess = { assessment ->
                        diagnosticController.recordAdaptiveProductionAssessment(
                            task = task,
                            prompt = prompt,
                            response = normalizedResponse,
                            assessment = assessment
                        )
                        if (requestId == adaptiveProductionEvalRequestId) {
                            _adaptiveProductionEval.value = AdaptiveProductionEvalUiState.Success(
                                prompt.promptId,
                                assessment
                            )
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        diagnosticController.enqueueOfflineProductionResponse(
                            task = task,
                            prompt = prompt,
                            response = normalizedResponse
                        )
                        if (requestId == adaptiveProductionEvalRequestId) {
                            _adaptiveProductionEval.value = AdaptiveProductionEvalUiState.Error(
                                prompt.promptId,
                                "Lokal gespeichert. Du kannst die KI-Bewertung später im Profil erneut versuchen."
                            )
                        }
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (requestId == adaptiveProductionEvalRequestId) {
                    _adaptiveProductionEval.value = AdaptiveProductionEvalUiState.Error(
                        prompt.promptId,
                        error.localizedMessage ?: "Die Antwort konnte nicht bewertet oder lokal gespeichert werden."
                    )
                }
            }
        }
    }

internal suspend fun MainViewModel.observeRemediationPlansForAdaptiveTasks() {
        controlState.filterNotNull().collect { state ->
            val plan = state.remediationPlan ?: return@collect
            val activeTask = state.activeAdaptiveTask
            if (activeTask == null) {
                if (creatingAdaptivePlanKey == plan.planId) return@collect
                if (diagnosticController.getPendingAdaptiveTaskForSkill(plan.skill.id) != null) return@collect
                creatingAdaptivePlanKey = plan.planId
                try {
                    val resource = discoverResource(plan)
                    diagnosticController.createAdaptiveLearningTask(plan, resource)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    _drillGenState.value = DrillGenUiState.Error(
                        error.localizedMessage ?: "Adaptive Aufgabe konnte nicht vorbereitet werden."
                    )
                } finally {
                    creatingAdaptivePlanKey = null
                }
                return@collect
            }

            val taskKey = "${activeTask.taskId}:${activeTask.stage}:${activeTask.cycleNumber}"
            if (preparedAdaptiveTaskKey == taskKey) return@collect
            preparedAdaptiveTaskKey = taskKey
            try {
                val taskPlan = AdaptiveRemediationPlanner.toPlan(activeTask) ?: return@collect
                if (taskPlan.skill == C1SkillDomain.SPEAKING || taskPlan.skill == C1SkillDomain.WRITING) {
                    prepareAdaptiveProductionTask(state, activeTask, taskPlan)
                    return@collect
                }
                val storedItems = diagnosticController.getAiQuizOnce().filter {
                    it.remediationTaskId == activeTask.taskId &&
                        it.remediationStage == activeTask.stage &&
                        it.remediationCycle == activeTask.cycleNumber
                }
                if (storedItems.size >= 3) return@collect
                val resource = discoverResource(taskPlan, activeTask)
                _drillGenState.value = DrillGenUiState.Loading
                var generationResult: Result<List<C1QuizItem>>? = null
                for (attempt in 0..1) {
                    val result = geminiService.generateAdaptiveDrills(
                        diagnosticBriefing = state.aiDiagnosticBriefing,
                        targetPillar = taskPlan.targetPillar,
                        targetArchetype = state.dominantErrorArchetype,
                        remediationPlan = taskPlan,
                        sourceResource = resource
                    )
                    generationResult = result
                    if (result.isSuccess || attempt == 1) break
                    delay(1_500L)
                }
                requireNotNull(generationResult).fold(
                    onSuccess = { generated ->
                        val tagged = diagnosticController.persistAdaptiveTaskDrills(activeTask, generated)
                        activeAiDrills = tagged
                        _drillGenState.value = DrillGenUiState.Success(tagged)
                    },
                    onFailure = { error ->
                        _drillGenState.value = DrillGenUiState.Error(
                            error.localizedMessage ?: "Adaptive Aufgaben konnten nicht erstellt werden."
                        )
                    }
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _drillGenState.value = DrillGenUiState.Error(
                    error.localizedMessage ?: "Adaptive Aufgabe konnte nicht vorbereitet werden."
                )
            }
        }
    }
