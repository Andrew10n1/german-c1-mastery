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

internal fun MainViewModel.startSessionWithDurationImpl(minutes: Int, onReady: () -> Unit) {
        val selectedMinutes = minutes.coerceIn(5, 60)
        sessionDurationOverride.value = selectedMinutes
        FunnelLog.log(
            File(getApplication<Application>().filesDir, "diagnostics"),
            FunnelLog.Events.SESSION_STARTED,
            mapOf("minutes" to selectedMinutes)
        )
        viewModelScope.launch {
            // onReady must run on EVERY path out of this launch: the session screen is
            // built to render chrome over not-yet-loaded content, so a slow AI prompt
            // warm-up or its timeout must never swallow the navigation (the dead tap on
            // "Sitzung beginnen"). Failures only skip prompt pre-warming. The whole
            // warm-up lives inside one withTimeout: the first controlState.first { ... }
            // has no deadline of its own, and a stalled flow would otherwise suspend
            // here forever with the tap already dead.
            try {
                withTimeout(8_000L) {
                    diagnosticController.updateDailyGoal(selectedMinutes)
                    val currentState = controlState.first { it?.dailyGoalMinutes == selectedMinutes }
                        ?: return@withTimeout
                    val task = currentState.activeAdaptiveTask
                    val skill = C1SkillDomain.fromId(task?.skillId)
                    if (task != null && (skill == C1SkillDomain.SPEAKING || skill == C1SkillDomain.WRITING)) {
                        try {
                            if (diagnosticController.getAdaptiveTaskPrompts(task.taskId, task.stage, task.cycleNumber).size != 3) {
                                val plan = AdaptiveRemediationPlanner.toPlan(task)
                                    ?: return@withTimeout
                                prepareAdaptiveProductionTask(currentState, task, plan)
                                if (diagnosticController.getAdaptiveTaskPrompts(task.taskId, task.stage, task.cycleNumber).size != 3) {
                                    return@withTimeout
                                }
                            }
                            withTimeout(5_000L) {
                                controlState.first {
                                    it != null &&
                                        it.activeAdaptiveTask?.taskId == task.taskId &&
                                        it.activeAdaptiveProductionPrompts.size == 3
                                }
                            }
                        } catch (cancelled: CancellationException) {
                            if (cancelled is kotlinx.coroutines.TimeoutCancellationException) {
                                // Warm-up timed out — start anyway; prompts generate lazily in-session.
                            } else {
                                throw cancelled
                            }
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                if (cancelled !is kotlinx.coroutines.TimeoutCancellationException) {
                    throw cancelled
                }
                // Outer warm-up timed out — start anyway.
            } catch (warmUpFailure: Throwable) {
                // A warm-up bug must never take the start tap with it: log and
                // open the session; the in-session path regenerates lazily.
                Log.e("MainViewModel", "Session warm-up failed; starting anyway", warmUpFailure)
            } finally {
                prepareNewSession()
                onReady()
            }
        }
    }
