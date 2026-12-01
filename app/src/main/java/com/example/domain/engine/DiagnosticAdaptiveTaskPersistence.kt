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

internal suspend fun DiagnosticController.persistAdaptiveTaskDrills(
        task: AdaptiveLearningTaskEntity,
        items: List<C1QuizItem>
    ): List<C1QuizItem> {
        ensureInitialized()
        require(items.size == 3) { "Adaptive task requires exactly three distinct new probes." }
        val taggedItems = items.mapIndexed { index, item ->
            require(item.qualityGateChecksJson != null && item.qualityGateEvaluatorVersion?.isNotBlank() == true) {
                "Adaptive drill has not passed the content gate."
            }
            val qualityChecks = JSONObject(item.qualityGateChecksJson)
            val requiredChecks = setOf(
                "structure",
                "required_fields",
                "exactly_four_options",
                "non_empty_options",
                "distinct_options",
                "correct_index_range",
                "difficulty_range",
                "length_limits",
                "grammar_correct",
                "idiomatic_german",
                "naturalness",
                "register_appropriate",
                "c1_relevant",
                "plausible_distractors",
                "explanation_quality",
                "answer_index_consistency",
                "difficulty_suitability",
                "c1_relevance_heuristic",
                "duplicate_detection",
                "basic_naturalness",
                "educational_value",
                "answer_validity_deterministic"
            )
            require(
                qualityChecks.length() == requiredChecks.size &&
                    qualityChecks.keys().asSequence().toSet() == requiredChecks &&
                    requiredChecks.all { qualityChecks.optBoolean(it, false) }
            ) {
                "Adaptive drill has a failed or incomplete content-gate report."
            }
            val contentKey = "adaptive-quiz:${task.taskId}:${task.stage}:${task.cycleNumber}:$index"
            item.copy(
                remediationTaskId = task.taskId,
                remediationStage = task.stage,
                remediationCycle = task.cycleNumber,
                assessedSkillId = task.skillId,
                sourceResourceTitle = task.sourceResourceTitle,
                sourceResourceUrl = task.sourceResourceUrl,
                sourceResourceAccessNote = task.sourceResourceAccessNote,
                generatedContentKey = contentKey
            )
        }
        val now = System.currentTimeMillis()
        taggedItems.forEachIndexed { index, item ->
            val contentKey = requireNotNull(item.generatedContentKey)
            val versionNumber = (dao.getLatestGeneratedContentVersionNumber(contentKey) ?: 0) + 1
            val quiz = item.toAiGeneratedQuizEntity(now)
            val gateResult = ContentGateResultEntity(
                resultId = "$contentKey:v$versionNumber",
                contentKey = contentKey,
                versionNumber = versionNumber,
                qualityStatus = "PASS",
                checksJson = requireNotNull(item.qualityGateChecksJson),
                evaluatorVersion = requireNotNull(item.qualityGateEvaluatorVersion),
                createdAt = now + index
            )
            dao.saveGeneratedQuizVersion(
                contentKey = contentKey,
                quiz = quiz,
                version = GeneratedContentVersionEntity(
                    versionId = "${contentKey}:v$versionNumber",
                    contentKey = contentKey,
                    versionNumber = versionNumber,
                    contentType = "ADAPTIVE_QUIZ",
                    payloadJson = quiz.toVersionPayload(),
                    modelVersion = geminiService.modelVersion,
                    promptVersion = if (task.skillId == C1SkillDomain.READING.id) {
                        "adaptive-reading-v2"
                    } else {
                        "adaptive-drill-v2"
                    },
                    sourceResourceTitle = task.sourceResourceTitle,
                    sourceResourceUrl = task.sourceResourceUrl,
                    qualityStatus = "APPROVED",
                    qualityDetails = item.qualityGateChecksJson,
                    isActive = true,
                    createdAt = now + index
                ),
                gateResult = gateResult
            )
            // Register in duplicate detector for future deduplication
            ContentGate.registerApprovedQuiz(item)
        }
        return taggedItems
    }
