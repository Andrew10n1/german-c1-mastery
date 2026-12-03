package com.example.ui

import com.example.domain.model.userFacingGerman
import androidx.lifecycle.viewModelScope
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.domain.engine.AdaptiveRemediationPlanner
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.AdaptiveProductionPrompt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import com.example.domain.engine.persistAdaptiveTaskDrills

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
                    "Diese Aufgabe ist nicht mehr aktuell. Mach mit dem nächsten Schritt weiter."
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
                        error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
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
                        error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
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
                            error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
                        )
                    }
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _drillGenState.value = DrillGenUiState.Error(
                    error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
                )
            }
        }
    }
