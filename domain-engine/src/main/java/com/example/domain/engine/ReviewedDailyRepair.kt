package com.example.domain.engine

import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.data.local.LearningObservationEntity
import com.example.domain.model.C1QuizItem
import org.json.JSONObject

/** A targeted quiz must carry approval for this specific text operation, not an optimistic quality flag. */
object ReviewedDailyRepair {
    const val OBSERVATION_TYPE = "REVIEWED_REPAIR_SELECTION"

    fun select(task: AdaptiveLearningTaskEntity, candidates: List<C1QuizItem>): List<C1QuizItem> =
        candidates.filter {
            it.remediationTaskId == task.taskId && it.remediationStage == task.stage &&
                it.remediationCycle == task.cycleNumber && it.assessedSkillId == task.skillId &&
                it.pillar.id == task.targetPillarId && isEligible(it)
        }.distinctBy { it.id }.take(3)

    fun isEligible(item: C1QuizItem): Boolean {
        val review = item.repairReview ?: return false
        return review.revision.isNotBlank() && item.assessedSkillId == review.operation.skill.id &&
            !item.remediationTaskId.isNullOrBlank() && !item.remediationStage.isNullOrBlank() &&
            item.remediationCycle != null && item.id.isNotBlank() && item.promptDe.isNotBlank() &&
            item.correctIndex in item.options.indices && item.options.size >= 2 &&
            item.options.all(String::isNotBlank) && item.options.toSet().size == item.options.size &&
            item.explanationDe.isNotBlank() && item.spokenAudioText == null &&
            !item.originalWordingOnly && !item.id.startsWith("cloze_")
    }

    fun observationId(item: C1QuizItem): String {
        val id = listOf(item.remediationTaskId, item.remediationStage, item.remediationCycle, item.id, item.repairReview?.revision)
            .joinToString("|") { field -> field.toString().let { "${it.length}:$it" } }
        val hash = java.security.MessageDigest.getInstance("SHA-256").digest(id.toByteArray(Charsets.UTF_8))
        return "reviewed_repair_" + hash.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
}

/** The same persisted first choice survives recreating the owner and never moves unrelated pillar mastery. */
suspend fun DiagnosticController.reviewedRepairChoice(item: C1QuizItem): Int? {
    if (!ReviewedDailyRepair.isEligible(item)) return null
    return dao.getLearningObservationById(ReviewedDailyRepair.observationId(item))?.let {
        runCatching { JSONObject(it.rawEvidenceJson).getInt("selectedIndex") }.getOrNull()
    }?.takeIf { it in item.options.indices }
}

suspend fun DiagnosticController.submitReviewedRepairChoice(
    item: C1QuizItem,
    selected: Int,
    responseMs: Long,
    lastInBurst: Boolean,
    now: Long = System.currentTimeMillis()
): Int? {
    if (!ReviewedDailyRepair.isEligible(item) || selected !in item.options.indices) return null
    val taskId = requireNotNull(item.remediationTaskId)
    val stage = requireNotNull(item.remediationStage)
    val cycle = requireNotNull(item.remediationCycle)
    val review = requireNotNull(item.repairReview)
    val receipt = ReviewedDailyRepair.observationId(item)
    val known = reviewedRepairChoice(item)
    if (known == null) {
        val task = dao.getAdaptiveLearningTask(taskId) ?: return null
        if (task.dueAt > now || task.status != ADAPTIVE_TASK_PENDING ||
            ReviewedDailyRepair.select(task, listOf(item)).isEmpty()) return null
        dao.insertLearningObservationOnce(
            LearningObservationEntity(
                observationId = receipt, sessionId = null, taskType = ReviewedDailyRepair.OBSERVATION_TYPE,
                itemVersion = "${review.operation.name}:${review.revision}", pillarId = null,
                scorePercent = if (selected == item.correctIndex) 100 else 0,
                dimensionsJson = JSONObject(mapOf("operation" to review.operation.name)).toString(),
                rawEvidenceJson = JSONObject(mapOf("itemId" to item.id, "selectedIndex" to selected,
                    "remediationTaskId" to taskId, "responseMs" to responseMs.coerceIn(0L, 60_000L))).toString(),
                evaluatorVersion = "reviewed-first-choice-v1", confidence = 0.55f,
                isValid = true, validityReason = null, promptId = item.id, recordingUri = null,
                createdAt = now, skillId = review.operation.skill.id
            )
        )
    }
    val first = reviewedRepairChoice(item) ?: return null
    val created = dao.getLearningObservationById(receipt)?.createdAt ?: return null
    recordAdaptiveTaskResponse(taskId, stage, cycle, item.id, if (first == item.correctIndex) 100 else 0, lastInBurst, created)
    return first
}
