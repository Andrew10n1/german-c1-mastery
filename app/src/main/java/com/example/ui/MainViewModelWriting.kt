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
                            error.localizedMessage ?: "Die Überarbeitung konnte gerade nicht bewertet werden.",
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
                        error.localizedMessage ?: "Der Text konnte gerade nicht bewertet werden.",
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
                    error.localizedMessage ?: "Der Text konnte gerade nicht bewertet werden.",
                    canRetry = true,
                    retryTopic = topic
                )
            }
        }
    }
