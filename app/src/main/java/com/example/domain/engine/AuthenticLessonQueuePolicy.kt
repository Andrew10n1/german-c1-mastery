package com.example.domain.engine

/** Selects a coherent ordered lesson, never independent stages mixed into an unrelated session. */
object AuthenticLessonQueuePolicy {
    fun select(
        ordinary: List<DailySessionBeat>,
        lesson: List<DailySessionBeat>,
        minutes: Int,
        maxBeats: Int,
        acuteOverride: Boolean
    ): List<DailySessionBeat>? {
        if (acuteOverride || lesson.isEmpty()) return null
        val ordered = lesson.sortedBy { it.authenticLessonStageOrdinal }
        val unit = if (ordered.sumOf { it.estimatedMinutes } <= minutes && ordered.size <= maxBeats) {
            ordered
        } else {
            // Explicit short mode: one complete next stage, never half a task.
            // Pending later stages remain durable and are resumed next time.
            listOf(ordered.first().copy(
                title = "Kurzlektion: ${ordered.first().title}",
                controllerReason = ordered.first().controllerReason + " · Ein vollständiger Schritt, danach später fortsetzen"
            )).takeIf { it.first().estimatedMinutes <= minutes } ?: return null
        }
        val totalMinutes = unit.sumOf { it.estimatedMinutes }.coerceAtLeast(1)
        val unitScore = unit.sumOf { (it.evPerMinute * it.estimatedMinutes).toDouble() } / totalMinutes + COHERENCE_BONUS
        val competitorScore = ordinary.sortedByDescending { it.evPerMinute }.take(unit.size)
            .map { it.evPerMinute.toDouble() }.average().takeUnless { it.isNaN() } ?: 0.0
        return unit.takeIf { unitScore >= competitorScore }
    }

    // Explicit, testable heuristic for connected practice, not a measured learning-outcome estimate.
    private const val COHERENCE_BONUS = 8.0
}
