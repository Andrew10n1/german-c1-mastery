package com.example.domain.engine

import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.data.local.AdaptiveTaskEvidenceEntity
import com.example.data.local.LearningObservationEntity
import com.example.domain.model.C1QuizItem
import org.json.JSONObject
import kotlinx.coroutines.sync.withLock

/** A targeted quiz must carry approval for this specific text operation, not an optimistic quality flag. */
object ReviewedDailyRepair {
    const val OBSERVATION_TYPE = "REVIEWED_REPAIR_SELECTION"
    internal const val EVALUATOR = "reviewed-first-choice-v1"
    const val BEAT_PREFIX = "beat_reviewed_"

    data class SessionScope(val dayKey: String, val stintOffset: Int, val sessionLengthId: String, val beatId: String)

    /** Recovery only reports a saved response, never a restored prompt, actual score or stage result. */
    data class Recovery(val receiptId: String, val beatId: String, val savedAt: Long)

    private val receiptIdShape = Regex("reviewed_repair_[0-9a-f]{64}")

    fun recoveryReceipt(
        observation: LearningObservationEntity,
        dayKey: String,
        stintOffset: Int,
        sessionLengthId: String
    ): Recovery? {
        if (observation.taskType != OBSERVATION_TYPE || !observation.isValid ||
            observation.evaluatorVersion != EVALUATOR || !receiptIdShape.matches(observation.observationId) ||
            observation.pillarId != null || observation.scorePercent !in listOf(0, 100)) return null
        val operation = observation.itemVersion.substringBefore(':')
        val review = observation.itemVersion.substringAfter(':', "")
        if (review.isBlank() || com.example.domain.model.RepairProbeOperation.entries.none {
            it.name == operation && it.skill.id == observation.skillId
        }) return null
        val raw = runCatching { JSONObject(observation.rawEvidenceJson) }.getOrNull() ?: return null
        val scope = raw.optJSONObject("sessionScope") ?: return null
        val itemId = raw.optString("itemId")
        if (!raw.optBoolean("lastInBurst") || raw.optInt("selectedIndex", -1) < 0 ||
            raw.optString("remediationTaskId").isBlank() || itemId.isBlank() || itemId != observation.promptId ||
            scope.optString("dayKey") != dayKey || scope.optInt("stintOffset", -1) != stintOffset ||
            scope.optString("sessionLengthId") != sessionLengthId) return null
        val beatId = scope.optString("beatId")
        if (!beatId.startsWith(BEAT_PREFIX) || !receiptIdShape.matches(beatId.removePrefix(BEAT_PREFIX))) return null
        return Recovery(observation.observationId, beatId, observation.createdAt)
    }


    const val REQUIRED_BURST_SIZE = 3

    fun select(task: AdaptiveLearningTaskEntity, candidates: List<C1QuizItem>): List<C1QuizItem> =
        candidates.filter { matches(task, it) }.distinctBy { it.id }
            .distinctBy { it.contextSnippet.trim() to it.promptDe.trim() }.take(REQUIRED_BURST_SIZE)
            .takeIf { it.size == REQUIRED_BURST_SIZE }.orEmpty()

    fun matches(task: AdaptiveLearningTaskEntity, item: C1QuizItem): Boolean =
        item.remediationTaskId == task.taskId && item.remediationStage == task.stage &&
            item.remediationCycle == task.cycleNumber && item.assessedSkillId == task.skillId &&
            item.pillar.id == task.targetPillarId && isEligible(item)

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

/** Restore the choice, and replay only the stage transition if a process stopped before it landed. */
suspend fun DiagnosticController.reviewedRepairChoice(item: C1QuizItem): Int? = reviewedRepairMutex.withLock {
    restoreReviewedRepairChoice(item)
}

private suspend fun DiagnosticController.restoreReviewedRepairChoice(item: C1QuizItem): Int? {
    if (!ReviewedDailyRepair.isEligible(item)) return null
    val receipt = dao.getLearningObservationById(ReviewedDailyRepair.observationId(item)) ?: return null
    val raw = runCatching { JSONObject(receipt.rawEvidenceJson) }.getOrNull() ?: return null
    val selected = raw.optInt("selectedIndex", -1).takeIf { it in item.options.indices } ?: return null
    val score = receipt.scorePercent ?: return null
    // The receipt and item evidence are atomic. Stage advancement is retryable and gated by the old task stage/cycle.
    if (raw.optBoolean("lastInBurst", false)) {
        recordAdaptiveTaskResponse(requireNotNull(item.remediationTaskId), requireNotNull(item.remediationStage),
            requireNotNull(item.remediationCycle), item.id, score, true, receipt.createdAt)
    }
    return selected
}

suspend fun DiagnosticController.submitReviewedRepairChoice(
    item: C1QuizItem,
    selected: Int,
    responseMs: Long,
    lastInBurst: Boolean,
    now: Long = System.currentTimeMillis(),
    sessionScope: ReviewedDailyRepair.SessionScope? = null
): Int? = reviewedRepairMutex.withLock {
    if (!ReviewedDailyRepair.isEligible(item) || selected !in item.options.indices) return@withLock null
    restoreReviewedRepairChoice(item)?.let { return@withLock it }
    val taskId = requireNotNull(item.remediationTaskId)
    val stage = requireNotNull(item.remediationStage)
    val cycle = requireNotNull(item.remediationCycle)
    val review = requireNotNull(item.repairReview)
    val task = dao.getAdaptiveLearningTask(taskId) ?: return@withLock null
    if (task.dueAt > now || task.status != ADAPTIVE_TASK_PENDING || !ReviewedDailyRepair.matches(task, item)) return@withLock null
    val score = if (selected == item.correctIndex) 100 else 0
    val raw = JSONObject(mapOf("itemId" to item.id, "selectedIndex" to selected, "lastInBurst" to lastInBurst,
        "remediationTaskId" to taskId, "responseMs" to responseMs.coerceIn(0L, 60_000L)))
    sessionScope?.let { scope ->
        raw.put("sessionScope", JSONObject(mapOf("dayKey" to scope.dayKey, "stintOffset" to scope.stintOffset,
            "sessionLengthId" to scope.sessionLengthId, "beatId" to scope.beatId)))
    }
    dao.commitReviewedRepairFirstChoice(
        LearningObservationEntity(
            observationId = ReviewedDailyRepair.observationId(item), sessionId = null, taskType = ReviewedDailyRepair.OBSERVATION_TYPE,
            itemVersion = "${review.operation.name}:${review.revision}", pillarId = null, scorePercent = score,
            dimensionsJson = JSONObject(mapOf("operation" to review.operation.name)).toString(),
            rawEvidenceJson = raw.toString(),
            evaluatorVersion = ReviewedDailyRepair.EVALUATOR, confidence = 0.55f,
            isValid = true, validityReason = null, promptId = item.id, recordingUri = null,
            createdAt = now, skillId = review.operation.skill.id
        ),
        AdaptiveTaskEvidenceEntity(taskId, stage, cycle, item.id, score >= task.minimumScorePercent, score, now)
    )
    restoreReviewedRepairChoice(item)
}
