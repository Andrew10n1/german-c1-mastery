package com.example.domain.engine

import android.content.Context
import android.util.Log
import com.example.ai.GeminiC1Service
import com.example.data.local.AppDatabase
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AiGeneratedQuizEntity
import com.example.data.local.AiGeneratedSlideEntity
import com.example.data.local.AiGeneratedVocabEntity
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.data.local.AdaptiveTaskEvidenceEntity
import com.example.data.local.AdaptiveTaskPromptEntity
import com.example.data.local.AssessmentResultEntity
import com.example.data.local.SpeakingBenchmarkRatingEntity
import com.example.data.local.LearningObservationEntity
import com.example.data.local.SpeakingRecordingEntity
import com.example.data.local.WritingSubmissionEntity
import com.example.data.local.ControllerConfigEntity
import com.example.data.local.ContentGateResultEntity
import com.example.data.local.ControllerDecisionRecordEntity
import com.example.data.local.StoryArcProgressEntity
import com.example.data.local.DiagnosticDao
import com.example.data.local.DiagnosticSessionLogEntity
import com.example.data.local.ErrorPatternEntity
import com.example.data.local.GeneratedContentVersionEntity
import com.example.data.local.DailyActivityEntity
import com.example.data.local.MasteryEventEntity
import com.example.data.local.MistakeLedgerEntity
import com.example.data.local.PillarMasteryEntity
import com.example.data.local.PrunedContentEntity
import com.example.data.local.ReadingMissionStepEntity
import com.example.data.local.OfflineAssessmentQueueEntity
import com.example.data.local.RepoUnitProgressEntity
import com.example.data.local.SavedVocabularyDao
import com.example.data.local.SavedWordReviewItem
import com.example.data.local.SavedWordSenseEntity
import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.ContentGate
import com.example.domain.model.AiMutationReport
import com.example.domain.model.AdaptiveRemediationPlan
import com.example.domain.model.AdaptiveInterventionType
import com.example.domain.model.AdaptiveProductionAssessment
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.C1VocabCard
import com.example.domain.model.CognitiveLoadLevel
import com.example.domain.model.ContextTrack
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.PersonalizationErrorCategory11
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PostSessionAdaptationSummary
import com.example.domain.model.SituationAiFeedback
import com.example.domain.model.SpontaneousCoachingEvaluation
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.model.WritingFeedbackCategory
import com.example.domain.model.WritingOriginalValidity
import com.example.domain.model.LearnerProfileDefaults
import com.example.data.resource.GermanLearningResource
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import java.util.UUID

internal fun DiagnosticController.projectAuthenticLesson(
        lesson: com.example.data.local.AuthenticLessonEntity?,
        stages: List<com.example.data.local.AuthenticLessonStageEntity>,
        weakPillars: Set<C1Pillar>,
        day: Long,
        requestedMinutes: Int,
        learningObservations: List<LearningObservationEntity>,
        orderedSrs: List<PrioritizedSrsCard>
    ): List<DailySessionBeat> {
        if (lesson?.provenance == "AUTHENTIC_ARTICLE") {
            return projectAuthenticArticleLesson(lesson, stages, learningObservations, orderedSrs)
        }
        val mission = lesson?.let { stored ->
            curriculum.getAuthenticListeningMissions().firstOrNull { it.id == stored.resourceId }
        }
        // Never project transient stage ids that have no durable Room owner.
        // The persisted lesson flow will publish the queue once its seven stage
        // records exist; without an eligible source, the ordinary queue stays honest.
        if (lesson == null || mission == null ||
            AuthenticLessonEngine.eligibleMissions(listOf(mission)).isEmpty()
        ) return emptyList()
        val storedConfig = runCatching { JSONObject(lesson.validatedPayloadJson) }.getOrNull()
        val frozenDuration = storedConfig?.optInt("requestedMinutes", requestedMinutes)
            ?.takeIf { it in 5..60 } ?: requestedMinutes
        val templates = AuthenticLessonEngine.assembleFromMission(mission, lesson.epochDay, frozenDuration).beats
        val persistedProduceStageId = stages.firstOrNull {
            it.lessonId == lesson.lessonId && it.ordinal == SessionPhase.PRODUCE.ordinal
        }?.stageId ?: lesson.lessonId + "_stage_4"
        val produceEvidence = learningObservations.firstOrNull {
            it.observationId == "lesson-evidence:" + persistedProduceStageId && it.isValid
        }?.let { observation ->
            runCatching { JSONObject(observation.rawEvidenceJson) }.getOrNull()
        }
        val originalResponse = produceEvidence?.optString("response").orEmpty()
        val originalFeedback = produceEvidence?.optString("feedbackDe").orEmpty()
        val originalNextStep = produceEvidence?.optString("nextStepDe").orEmpty()

        return stages.filter { it.lessonId == lesson.lessonId && it.status != "COMPLETED" }
            .sortedBy { it.ordinal }.mapNotNull { stage ->
                val template = templates.getOrNull(stage.ordinal) ?: return@mapNotNull null
                val payload = runCatching { JSONObject(stage.payloadJson) }.getOrNull() ?: return@mapNotNull null
                val skill = C1SkillDomain.fromId(stage.skillId) ?: return@mapNotNull null
                val isListen = stage.ordinal == SessionPhase.LISTEN.ordinal
                val isRefine = stage.ordinal == SessionPhase.REFINE.ordinal
                val isRetain = stage.ordinal == SessionPhase.RETAIN.ordinal
                if (isRefine && originalResponse.isBlank()) return@mapNotNull null
                val templatePrompt = template.adaptiveProductionPrompts.first()
                val context = when {
                    isRetain -> ""
                    isRefine -> buildString {
                        append("DEINE ERSTFASSUNG AUS DEM PRODUKTIONS-SCHRITT:\\n")
                        append(originalResponse.take(4000))
                        if (originalFeedback.isNotBlank()) {
                            append("\\n\\nBEWERTUNG DES COACHS:\\n")
                            append(originalFeedback.take(2000))
                        }
                        if (originalNextStep.isNotBlank()) {
                            append("\\n\\nKONKRETER NÄCHSTER SCHRITT:\\n")
                            append(originalNextStep.take(1000))
                        }
                    }
                    stage.ordinal == SessionPhase.DISCOVER.ordinal ||
                        stage.ordinal == SessionPhase.LISTEN.ordinal -> templatePrompt.contextDe
                    stage.ordinal == SessionPhase.INPUT.ordinal ||
                        stage.ordinal == SessionPhase.LANGUAGE.ordinal ||
                        stage.ordinal == SessionPhase.PRODUCE.ordinal -> templatePrompt.contextDe
                    else -> payload.optString("contextDe").ifBlank { templatePrompt.contextDe }
                }
                val instruction = when {
                    stage.ordinal == SessionPhase.DISCOVER.ordinal ||
                        stage.ordinal == SessionPhase.LISTEN.ordinal ||
                        stage.ordinal == SessionPhase.PRODUCE.ordinal ||
                        isRefine || isRetain -> templatePrompt.instructionDe
                    else -> payload.getString("instructionDe")
                }
                val displayTitle = if (isRetain || isRefine ||
                    stage.ordinal == SessionPhase.DISCOVER.ordinal ||
                    stage.ordinal == SessionPhase.LISTEN.ordinal ||
                    stage.ordinal == SessionPhase.PRODUCE.ordinal
                ) template.title else payload.optString("titleDe", template.title)
                template.copy(
                    title = displayTitle,
                    controllerReason = when {
                        isRetain -> "Geschlossener Abruf ohne vorherige Antworten oder Quellmaterial"
                        else -> "Geordnete, bewertete Lernaufgabe aus einer gemeinsamen authentischen Audioquelle"
                    },
                    authenticListeningMission = if (isListen) mission else null,
                    quizProbes = if (isListen) template.quizProbes else emptyList(),
                    playableDurationSeconds = template.playableDurationSeconds,
                    estimatedMinutes = template.estimatedMinutes,
                    adaptation = template.adaptation?.copy(
                        modifiedConstraintDe = instruction,
                        adaptationBadge = if (lesson.generationState == "READY") "KI · GEPRÜFTE LERNAUFGABE" else "ORIGINALE LERNAUFGABE"
                    ),
                    authenticLessonId = lesson.lessonId, authenticLessonStageId = stage.stageId,
                    authenticLessonStageOrdinal = stage.ordinal,
                    adaptiveProductionPrompts = listOf(AdaptiveProductionPrompt(
                        stage.stageId, stage.ordinal, skill, displayTitle,
                        context, instruction,
                        payload.optString("objectiveDe", templatePrompt.targetObjectiveDe), lesson.sourceTitle, lesson.sourceUrl,
                        sourceResourceAccessNote = "Lernaufgabe: " + payload.optString("provenance") + ". Externe Medienquelle separat prüfen."
                    ))
                )
            }
    }
