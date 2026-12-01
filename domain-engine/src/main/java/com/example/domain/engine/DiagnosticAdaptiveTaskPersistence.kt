package com.example.domain.engine

import android.content.Context
import android.util.Log
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.data.local.ContentGateResultEntity
import com.example.data.local.GeneratedContentVersionEntity
import com.example.domain.engine.ContentGate
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import java.util.UUID

suspend fun DiagnosticController.persistAdaptiveTaskDrills(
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
                    qualityDetails = requireNotNull(item.qualityGateChecksJson),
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
