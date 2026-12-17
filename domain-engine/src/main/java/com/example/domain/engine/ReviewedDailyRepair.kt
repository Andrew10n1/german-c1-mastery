package com.example.domain.engine

import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain

/** A targeted quiz must carry approval for this specific text operation, not an optimistic quality flag. */
object ReviewedDailyRepair {
    const val OBSERVATION_TYPE = "REVIEWED_REPAIR_SELECTION"

    fun select(task: AdaptiveLearningTaskEntity, candidates: List<C1QuizItem>): C1QuizItem? =
        candidates.firstOrNull {
            it.remediationTaskId == task.taskId && it.remediationStage == task.stage &&
                it.remediationCycle == task.cycleNumber && it.assessedSkillId == task.skillId &&
                it.pillar.id == task.targetPillarId && isEligible(it)
        }

    fun isEligible(item: C1QuizItem): Boolean {
        val review = item.repairReview ?: return false
        return review.revision.isNotBlank() && item.assessedSkillId == review.operation.skill.id &&
            !item.remediationTaskId.isNullOrBlank() && !item.remediationStage.isNullOrBlank() &&
            item.remediationCycle != null && item.id.isNotBlank() && item.promptDe.isNotBlank() &&
            item.correctIndex in item.options.indices && item.options.size >= 2 &&
            item.options.all(String::isNotBlank) && item.options.toSet().size == item.options.size &&
            item.explanationDe.isNotBlank() && item.spokenAudioText == null &&
            !item.id.startsWith("cloze_") && review.operation.skill != C1SkillDomain.LISTENING
    }

    fun observationId(item: C1QuizItem): String {
        val id = listOf(item.remediationTaskId, item.remediationStage, item.remediationCycle, item.id, item.repairReview?.revision)
            .joinToString("|") { field -> field.toString().let { "${it.length}:$it" } }
        val hash = java.security.MessageDigest.getInstance("SHA-256").digest(id.toByteArray(Charsets.UTF_8))
        return "reviewed_repair_" + hash.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
}
