package com.example.ui

import android.app.Application
import android.content.Context
import android.util.Log
import java.io.File
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import com.example.ai.GeminiC1Service
import com.example.diagnostics.FunnelLog
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.data.local.ControllerDecisionRecordEntity
import com.example.data.local.AdaptiveTaskPromptEntity
import com.example.data.local.GeneratedContentVersionEntity
import com.example.data.local.OfflineAssessmentQueueEntity
import com.example.data.local.SavedWordReviewItem
import com.example.data.local.SpeakingRecordingEntity
import com.example.data.local.WritingSubmissionEntity
import com.example.data.local.LearningObservationEntity
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceDiscoveryReport
import com.example.domain.engine.AdaptiveRemediationPlanner
import com.example.domain.engine.CommanderOverrideConfig
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.CoachDebrief
import com.example.domain.engine.CoachDebriefCodec
import com.example.domain.engine.CoachFeedbackRequest
import com.example.domain.engine.LearningInsightEngine
import com.example.domain.engine.MasterControlState
import com.example.domain.engine.PlacementEngine
import com.example.domain.engine.ProgressionReportEngine
import com.example.domain.engine.ProgressionReportMapper
import com.example.domain.engine.SessionQueueEditor
import com.example.domain.engine.SessionResumePlanner
import com.example.domain.engine.ControllerDecisionEvent
import com.example.domain.model.AiMutationReport
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.GoetheSpeakingScenario
import com.example.domain.model.MediationScenarioItem
import com.example.domain.model.C1VocabCard
import com.example.domain.model.ContextTrack
import com.example.domain.model.LearnerProfileDefaults
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PostSessionAdaptationSummary
import com.example.domain.model.RepoCurriculumUnit
import com.example.domain.model.SituationAiFeedback
import com.example.domain.model.SpontaneousCoachingEvaluation
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.VisualSlide
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.engine.WeeklyProgressReport
import com.example.domain.engine.DiscussionTopic
import com.example.domain.engine.SimulationTurn
import com.example.ui.theme.AccentStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.example.data.settings.CommanderPrefs
import com.example.data.settings.ContentPrefs
import com.example.data.settings.DraftPrefs
import com.example.data.settings.OnboardingPrefs
import com.example.data.settings.SessionProgressPrefs
import com.example.data.settings.commanderDataStore
import com.example.data.settings.clearPodcastData
import com.example.data.settings.clearReaderData
import com.example.data.settings.contentDataStore
import com.example.data.settings.draftsDataStore
import com.example.data.settings.onboardingDataStore
import com.example.data.settings.sessionProgressDataStore
import com.example.data.settings.videoPlaybackDataStore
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

internal fun MainViewModel.startArenaSessionImpl(
        mode: ArenaMode = ArenaMode.ADAPTIVE_CAT,
        pinnedPillar: C1Pillar? = null,
        customAiItems: List<C1QuizItem> = emptyList()
    ) {
        val state = controlState.value ?: return
        val requestId = ++arenaSessionRequestId
        FunnelLog.log(
            File(getApplication<Application>().filesDir, "diagnostics"),
            FunnelLog.Events.SESSION_STARTED,
            mapOf("pillar" to pinnedPillar?.id, "mode" to mode.name)
        )
        if (customAiItems.isNotEmpty()) activeAiDrills = customAiItems
        viewModelScope.launch {
            try {
                val activePool = diagnosticController.getActiveQuizPool()
                val activeTask = state.activeAdaptiveTask
                val taskPool = activeTask?.let { task ->
                    val completedItemIds = diagnosticController.getAdaptiveTaskEvidence(
                        task.taskId, task.stage, task.cycleNumber
                    ).map { it.itemId }.toSet()
                    activePool.filter {
                        it.remediationTaskId == task.taskId &&
                            it.remediationStage == task.stage &&
                            it.remediationCycle == task.cycleNumber &&
                            it.id !in completedItemIds
                    }
                }.orEmpty()
                val taskSession = mode == ArenaMode.ADAPTIVE_CAT && taskPool.isNotEmpty()
                val pool = if (mode == ArenaMode.AI_CUSTOM_DRILLS && activeAiDrills.isNotEmpty()) {
                    activeAiDrills
                } else if (taskSession) {
                    taskPool
                } else {
                    activePool
                }
                val total = when (mode) {
                    ArenaMode.CALIBRATION_SWEEP -> 8
                    ArenaMode.MISTAKE_REPAIR -> state.unresolvedMistakes.size.coerceIn(4, 6)
                    ArenaMode.AI_CUSTOM_DRILLS -> pool.size.coerceAtMost(6)
                    ArenaMode.ADAPTIVE_CAT -> if (taskSession) taskPool.size else 6
                    else -> 6
                }
                val firstItem = diagnosticController.selectNextAdaptiveItem(
                    pool = pool,
                    state = state,
                    alreadyAskedIds = emptySet(),
                    recentConsecutiveErrors = 0,
                    calibrationMode = mode == ArenaMode.CALIBRATION_SWEEP,
                    coveredPillarsInSession = emptySet(),
                    pinnedPillar = pinnedPillar,
                    mistakeRepairMode = mode == ArenaMode.MISTAKE_REPAIR
                )
                if (requestId != arenaSessionRequestId) return@launch
                arenaAnswerRequestId++
                arenaAdvanceRequestId++
                _arenaState.value = ArenaUiState(
                    mode = mode,
                    currentItem = firstItem,
                    totalQuestions = if (firstItem == null) 0 else total,
                    questionNumber = 1,
                    pinnedPillar = pinnedPillar,
                    adaptiveTaskSession = taskSession,
                    sessionFinished = firstItem == null,
                    questionStartMs = System.currentTimeMillis()
                )
                if (firstItem == null && mode == ArenaMode.AI_CUSTOM_DRILLS) {
                    _drillGenState.value = DrillGenUiState.Error(
                        "Es wurden keine verfügbaren Übungsfragen gefunden. Bitte erstelle neue Drills."
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (requestId == arenaSessionRequestId && mode == ArenaMode.AI_CUSTOM_DRILLS) {
                    _arenaState.value = ArenaUiState(mode = mode, totalQuestions = 0, sessionFinished = true)
                    _drillGenState.value = DrillGenUiState.Error(
                        error.localizedMessage ?: "Die Übungen konnten nicht geladen werden. Bitte erneut versuchen."
                    )
                }
            }
        }
    }

internal fun MainViewModel.selectArenaOptionImpl(index: Int) {
        if (_arenaState.value.isSubmitted || _arenaState.value.isRecording) return
        _arenaState.update { it.copy(selectedOptionIndex = index) }
    }

internal fun MainViewModel.submitArenaAnswerImpl() {
        val current = _arenaState.value
        val item = current.currentItem ?: return
        val selected = current.selectedOptionIndex ?: return
        if (current.isSubmitted || current.isRecording) return

        val isCorrect = selected == item.correctIndex
        val elapsedMs = (System.currentTimeMillis() - current.questionStartMs).coerceIn(500L, 60_000L)
        val newConsecutiveErrors = if (isCorrect) 0 else current.consecutiveErrors + 1
        val enrichedModule = controlState.value?.orderedModules
            ?.firstOrNull { it.module.pillar == item.pillar }?.module
            ?: diagnosticController.getModuleForPillar(item.pillar)
        val intervention = if (!isCorrect && newConsecutiveErrors >= 2) {
            enrichedModule.slides.lastOrNull { it.isAiSynthesized } ?: enrichedModule.slides.firstOrNull()
        } else null

        val requestId = ++arenaAnswerRequestId
        _arenaState.update { state ->
            if (state.currentItem?.id == item.id && !state.isSubmitted) {
                state.copy(isRecording = true, submissionError = null)
            } else state
        }

        viewModelScope.launch {
            try {
                val isLastCalibration = current.mode == ArenaMode.CALIBRATION_SWEEP &&
                    current.questionNumber >= current.totalQuestions
                val shouldMutate = diagnosticController.recordQuizAnswer(
                    item = item,
                    selectedIndex = selected,
                    isCorrect = isCorrect,
                    responseTimeMs = elapsedMs,
                    markCalibrated = isLastCalibration || current.coveredPillars.size >= 4,
                    isLastInBurst = current.adaptiveTaskSession &&
                        current.questionNumber >= current.totalQuestions
                )
                if (requestId != arenaAnswerRequestId) return@launch
                _arenaState.update { state ->
                    if (state.currentItem?.id != item.id || !state.isRecording) state
                    else state.copy(
                        isSubmitted = true,
                        isRecording = false,
                        submissionError = null,
                        correctInSession = state.correctInSession + if (isCorrect) 1 else 0,
                        consecutiveErrors = newConsecutiveErrors,
                        askedIds = state.askedIds + item.id,
                        coveredPillars = state.coveredPillars + item.pillar,
                        interventionSlide = intervention
                    )
                }
                if (shouldMutate) maybeTriggerAutonomousAiMutation()
            } catch (cancelled: CancellationException) {
                if (requestId == arenaAnswerRequestId) {
                    _arenaState.update { state ->
                        if (state.currentItem?.id == item.id) state.copy(isRecording = false) else state
                    }
                }
                throw cancelled
            } catch (error: Exception) {
                if (requestId == arenaAnswerRequestId) {
                    _arenaState.update { state ->
                        if (state.currentItem?.id == item.id && state.isRecording) {
                            // Keep the response visible and prevent accidental duplicate evidence.
                            state.copy(
                                isSubmitted = true,
                                isRecording = false,
                                submissionError = "Die Antwort wurde angezeigt, aber der Lernfortschritt konnte nicht sicher gespeichert werden. Diese Antwort wird nicht erneut gewertet."
                            )
                        } else state
                    }
                }
            }
        }
    }

internal fun MainViewModel.advanceArenaQuestionImpl() {
        val current = _arenaState.value
        val state = controlState.value ?: return
        if (!current.isSubmitted || current.isRecording || current.isAdvancing) return
        if (current.questionNumber >= current.totalQuestions) {
            _arenaState.update { it.copy(sessionFinished = true, isAdvancing = false) }
            return
        }
        val currentItemId = current.currentItem?.id ?: return
        val requestId = ++arenaAdvanceRequestId
        _arenaState.update { active ->
            if (active.currentItem?.id == currentItemId && active.isSubmitted) {
                active.copy(isAdvancing = true, submissionError = null)
            } else active
        }
        viewModelScope.launch {
            try {
                val activePool = diagnosticController.getActiveQuizPool()
                val customPool = activeAiDrills
                val pool = if (current.mode == ArenaMode.AI_CUSTOM_DRILLS && customPool.isNotEmpty()) customPool else activePool
                val nextItem = diagnosticController.selectNextAdaptiveItem(
                    pool = pool,
                    state = state,
                    alreadyAskedIds = current.askedIds,
                    recentConsecutiveErrors = current.consecutiveErrors,
                    calibrationMode = current.mode == ArenaMode.CALIBRATION_SWEEP,
                    coveredPillarsInSession = current.coveredPillars,
                    pinnedPillar = current.pinnedPillar,
                    mistakeRepairMode = current.mode == ArenaMode.MISTAKE_REPAIR
                )
                if (requestId != arenaAdvanceRequestId) return@launch
                _arenaState.update { active ->
                    if (active.currentItem?.id != currentItemId || !active.isAdvancing) active
                    else active.copy(
                        currentItem = nextItem,
                        selectedOptionIndex = null,
                        isSubmitted = false,
                        isRecording = false,
                        isAdvancing = false,
                        submissionError = null,
                        questionNumber = if (nextItem == null) active.questionNumber else active.questionNumber + 1,
                        interventionSlide = null,
                        questionStartMs = System.currentTimeMillis(),
                        sessionFinished = nextItem == null
                    )
                }
            } catch (cancelled: CancellationException) {
                if (requestId == arenaAdvanceRequestId) {
                    _arenaState.update { active ->
                        if (active.currentItem?.id == currentItemId) active.copy(isAdvancing = false) else active
                    }
                }
                throw cancelled
            } catch (error: Exception) {
                if (requestId == arenaAdvanceRequestId) {
                    _arenaState.update { active ->
                        if (active.currentItem?.id == currentItemId) active.copy(
                            isAdvancing = false,
                            submissionError = error.localizedMessage
                                ?: "Die nächste Aufgabe konnte nicht geladen werden. Bitte erneut versuchen."
                        ) else active
                    }
                }
            }
        }
    }
