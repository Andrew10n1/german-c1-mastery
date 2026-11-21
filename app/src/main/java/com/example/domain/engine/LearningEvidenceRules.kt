package com.example.domain.engine

enum class LearningEvidenceEventType(val id: String) {
    EXPOSURE("EXPOSURE"),
    PRACTICE("PRACTICE"),
    RECOGNITION("RECOGNITION"),
    DELAYED_RECALL("DELAYED_RECALL")
}

object LearningEvidenceRules {
    const val DELAYED_RECALL_GAP_MS = 48L * 60L * 60L * 1000L

    fun classify(
        taskType: String,
        isValid: Boolean,
        scorePercent: Int?,
        assisted: Boolean
    ): LearningEvidenceEventType = when {
        taskType.equals("EXPOSURE", ignoreCase = true) -> LearningEvidenceEventType.EXPOSURE
        assisted || !isValid || scorePercent == null || scorePercent !in 0..100 ->
            LearningEvidenceEventType.PRACTICE
        taskType.equals("DELAYED_RECALL", ignoreCase = true) -> LearningEvidenceEventType.DELAYED_RECALL
        else -> LearningEvidenceEventType.RECOGNITION
    }

    fun contributesToMastery(eventType: LearningEvidenceEventType): Boolean =
        eventType == LearningEvidenceEventType.RECOGNITION ||
            eventType == LearningEvidenceEventType.DELAYED_RECALL

    fun isDelayedRecall(lastReviewedAt: Long?, now: Long): Boolean =
        lastReviewedAt != null &&
            lastReviewedAt > 0L &&
            now >= lastReviewedAt &&
            now - lastReviewedAt >= DELAYED_RECALL_GAP_MS
}
