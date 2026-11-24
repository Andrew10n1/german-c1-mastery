package com.example.domain.engine

/**
 * FlowController owns validated session transitions: deciding the next beat,
 * enforcing that completion is idempotent, and computing the session's
 * end-of-stint condition. It has no UI or Compose dependencies.
 */
object FlowController {

    /**
     * Given the queue and the set of completed/skipped beat ids, returns the
     * id of the next beat to render, or null when the stint is finished.
     */
    fun nextBeatId(
        queue: List<DailySessionBeat>,
        completedIds: Set<String>,
        skippedIds: Set<String>
    ): String? {
        if (queue.isEmpty()) return null
        if (completedIds.size + skippedIds.size >= queue.size) return null
        return queue.firstOrNull { it.id !in completedIds && it.id !in skippedIds }?.id
    }

    /** Whether the stint is fully done (every beat completed or skipped). */
    fun isStintDone(
        queue: List<DailySessionBeat>,
        completedIds: Set<String>,
        skippedIds: Set<String>
    ): Boolean = queue.isNotEmpty() && completedIds.size + skippedIds.size == queue.size

    /**
     * Validates a transition: the target beat must exist in the queue and must
     * not already be completed or skipped. Returns the validated beat or null.
     */
    fun validateTransition(
        queue: List<DailySessionBeat>,
        targetBeatId: String,
        completedIds: Set<String>,
        skippedIds: Set<String>
    ): DailySessionBeat? =
        queue.firstOrNull { it.id == targetBeatId }
            ?.takeIf { it.id !in completedIds && it.id !in skippedIds }

    /** Estimated remaining minutes across uncompleted, unskipped beats. */
    fun etaMinutes(
        queue: List<DailySessionBeat>,
        completedIds: Set<String>,
        skippedIds: Set<String>
    ): Int = queue
        .filter { it.id !in completedIds && it.id !in skippedIds }
        .sumOf { it.estimatedMinutes }
}
