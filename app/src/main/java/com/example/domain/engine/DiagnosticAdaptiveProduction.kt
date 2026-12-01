package com.example.domain.engine

import android.content.Context
import android.util.Log
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.domain.model.AdaptiveProductionAssessment
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import java.util.UUID

internal suspend fun DiagnosticController.recordAdaptiveProductionAssessmentImpl(
        task: AdaptiveLearningTaskEntity,
        prompt: AdaptiveProductionPrompt,
        response: String,
        assessment: AdaptiveProductionAssessment
    ) {
        adaptiveProductionAssessmentMutex.withLock {
            ensureInitialized()
            require(response.isNotBlank())
            require(prompt.skill.id == task.skillId)
            require(assessment.scorePercent in 0..100 && assessment.confidence in 0f..1f)
            val latest = dao.getAdaptiveLearningTask(task.taskId)
                ?: error("Adaptive task no longer exists.")
            require(
                latest.status == ADAPTIVE_TASK_PENDING &&
                    latest.stage == task.stage &&
                    latest.cycleNumber == task.cycleNumber
            ) { "This adaptive task cycle is no longer active." }
            require(latest.dueAt <= System.currentTimeMillis()) { "Adaptive task is not due yet." }
            val savedPrompts = dao.getAdaptiveTaskPrompts(task.taskId, task.stage, task.cycleNumber)
            val savedPrompt = savedPrompts.singleOrNull {
                it.promptId == prompt.promptId && it.promptIndex == prompt.promptIndex
            } ?: error("The production prompt does not belong to the active task cycle.")
            require(
                savedPrompt.skillId == prompt.skill.id &&
                    savedPrompt.titleDe == prompt.titleDe &&
                    savedPrompt.contextDe == prompt.contextDe &&
                    savedPrompt.instructionDe == prompt.instructionDe &&
                    savedPrompt.targetObjectiveDe == prompt.targetObjectiveDe &&
                    savedPrompt.sourceResourceTitle == prompt.sourceResourceTitle &&
                    savedPrompt.sourceResourceUrl == prompt.sourceResourceUrl
            ) { "The submitted production prompt differs from the persisted task." }
            if (dao.getAdaptiveTaskEvidence(task.taskId, task.stage, task.cycleNumber)
                    .any { it.itemId == prompt.promptId }
            ) return@withLock

            val taskType = if (prompt.skill == C1SkillDomain.SPEAKING) "SPONTANEOUS_SPEAKING" else "WRITING"
            val now = System.currentTimeMillis()
            recordLearningObservation(
                observationId = "adaptive_${prompt.promptId}_$now",
                taskType = taskType,
                itemVersion = "${prompt.skill.id.lowercase()}-production-rubric-v1",
                pillar = C1Pillar.entries.firstOrNull { it.id == latest.targetPillarId },
                scorePercent = assessment.scorePercent,
                dimensionsJson = JSONObject(assessment.dimensionScores).toString(),
                rawEvidenceJson = JSONObject(
                    mapOf(
                        "response" to response,
                        "taskTitle" to prompt.titleDe,
                        "taskInstruction" to prompt.instructionDe,
                        "feedbackDe" to assessment.feedbackDe,
                        "nextStepDe" to assessment.nextStepDe,
                        "sourceTitle" to prompt.sourceResourceTitle,
                        "sourceUrl" to prompt.sourceResourceUrl
                    )
                ).toString(),
                evaluatorVersion = assessment.evaluatorVersion,
                confidence = assessment.confidence,
                isValid = true,
                promptId = prompt.promptId,
                skillDomain = prompt.skill
            )
            recordStructuredAssessment(
                assessmentId = "adaptive-production-${prompt.promptId}-$now",
                assessmentType = taskType,
                pillar = C1Pillar.entries.firstOrNull { it.id == latest.targetPillarId },
                scorePercent = assessment.scorePercent,
                durationMs = null,
                structuredPayload = JSONObject(
                    mapOf(
                        "rubricVersion" to C1AssessmentRubric.VERSION,
                        "dimensionScores" to assessment.dimensionScores,
                        "feedbackDe" to assessment.feedbackDe,
                        "nextStepDe" to assessment.nextStepDe
                    )
                ).toString(),
                modelVersion = assessment.evaluatorVersion,
                provenance = "AI rubric assessment of the learner-submitted adaptive production response.",
                rubricVersion = C1AssessmentRubric.VERSION
            )
            if (task.stage == ADAPTIVE_STAGE_TRANSFER || task.stage == ADAPTIVE_STAGE_WEEKLY_TRANSFER) {
                val weeklyTransfer = task.stage == ADAPTIVE_STAGE_WEEKLY_TRANSFER
                recordLearningObservation(
                    observationId = "transfer_${prompt.promptId}_$now",
                    taskType = if (weeklyTransfer) "WEEKLY_TRANSFER" else "DELAYED_TRANSFER",
                    itemVersion = "${prompt.skill.id.lowercase()}-${if (weeklyTransfer) "weekly" else "delayed"}-transfer-rubric-v1",
                    pillar = null,
                    scorePercent = assessment.scorePercent,
                    dimensionsJson = JSONObject(assessment.dimensionScores).toString(),
                    rawEvidenceJson = JSONObject(
                        mapOf(
                            "sourceSkill" to prompt.skill.id,
                            "response" to response,
                            "taskTitle" to prompt.titleDe,
                            "taskInstruction" to prompt.instructionDe,
                            "feedbackDe" to assessment.feedbackDe,
                            "sourceTitle" to prompt.sourceResourceTitle,
                            "sourceUrl" to prompt.sourceResourceUrl
                        )
                    ).toString(),
                    evaluatorVersion = assessment.evaluatorVersion,
                    confidence = assessment.confidence,
                    isValid = true,
                    promptId = prompt.promptId,
                    skillDomain = C1SkillDomain.TRANSFER
                )
            }
            recordAdaptiveTaskResponse(
                taskId = task.taskId,
                stage = task.stage,
                cycle = task.cycleNumber,
                itemId = prompt.promptId,
                scorePercent = assessment.scorePercent,
                isLastInBurst = prompt.promptIndex == 2,
                now = now
            )
        }
    }
