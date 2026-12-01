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

internal fun MainViewModel.runVocabularyAssessment(
        card: C1VocabCard,
        contextId: String,
        response: String,
        recall: Boolean,
        delayedRecall: Boolean,
        onResult: (Result<com.example.domain.model.AdaptiveProductionAssessment>) -> Unit
    ) {
        val contexts = mapOf(
            "vocab-context-0" to "Erkläre einem Kollegen eine begründete Entscheidung im Arbeitsalltag.",
            "vocab-context-1" to "Widersprich in einer öffentlichen Diskussion höflich einer verallgemeinerten Behauptung.",
            "vocab-context-2" to "Erkläre einem Freund eine unerwartete Änderung eines gemeinsamen Plans."
        )
        val context = if (recall) "Verdeckter Abruf aus der Bedeutung: " + card.meaningEn else contexts[contextId]
        if (context == null || response.isBlank()) {
            onResult(Result.failure(IllegalArgumentException("Keine bewertbare Antwort oder ungültiger Kontext.")))
            return
        }
        viewModelScope.launch {
            try {
                val prompt = AdaptiveProductionPrompt(
                    card.id, 0, C1SkillDomain.SPEAKING, "Ausdruck eigenständig verwenden",
                    context,
                    if (recall) "Recall the German expression for the displayed meaning without seeing the target. Expected expression: " + card.expression
                    else "Verwende den Ausdruck in zwei eigenen Sätzen im angegebenen Kontext: " + card.expression,
                    (if (recall) "Assess whether the learner independently recalled the expected expression; accept inflection and orthographic variation but not a different expression. " else "Evaluate semantic and grammatical use of the specified expression, register and naturalness. ") +
                        "A missing, misused or merely copied expression must not pass. Accept valid inflection. " +
                        "This is written language-production evidence only, never pronunciation evidence."
                )
                val assessment = geminiService.evaluateProductionPrompt(prompt, response.trim(), currentLearnerProfile()).getOrThrow()
                diagnosticController.recordLearningObservation(
                    observationId = "vocab-production-" + java.util.UUID.randomUUID(),
                    taskType = if (delayedRecall) "VOCABULARY_RECALL" else if (recall) "VOCABULARY_CUED_RECALL" else "VOCABULARY_PRODUCTION", itemVersion = card.id, pillar = null,
                    scorePercent = assessment.scorePercent,
                    dimensionsJson = org.json.JSONObject(assessment.dimensionScores).put("assisted", recall && !delayedRecall).toString(),
                    rawEvidenceJson = org.json.JSONObject().put("response", response.trim()).put("contextId", contextId)
                        .put("assisted", recall && !delayedRecall).put("naturalnessScore", assessment.dimensionScores["naturalness"] ?: 0)
                        .put("expression", card.expression).put("context", context).toString(),
                    evaluatorVersion = assessment.evaluatorVersion,
                    confidence = assessment.confidence, isValid = !recall || delayedRecall,
                    validityReason = if (recall && !delayedRecall) "Cued practice after visible word card, not independent recall evidence" else null, promptId = card.id,
                    skillDomain = C1SkillDomain.VOCABULARY
                )
                if (recall) {
                    // An AI-assessed recall must reschedule the card: otherwise
                    // measured performance changes the learner model but the
                    // same card is served again at the old interval.
                    val quality = when {
                        assessment.scorePercent >= 85 -> 4
                        assessment.scorePercent >= 70 -> 3
                        assessment.scorePercent >= 45 -> 2
                        else -> 1
                    }
                    diagnosticController.recordSrsReview(card, quality)
                    // The SRS review timestamp already blocks an immediate
                    // delayed-recall claim. Failure to refresh the auxiliary
                    // exposure marker must not turn a saved score into a failed
                    // assessment or prompt the learner to submit it again.
                    try {
                        draftsDataStore.edit { it[DraftPrefs.seen(card.id)] = System.currentTimeMillis() }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        Log.w("MainViewModel", "Could not refresh vocabulary exposure timestamp", error)
                    }
                }
                onResult(Result.success(assessment))
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) { onResult(Result.failure(error)) }
        }
    }
