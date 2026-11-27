package com.example.domain.engine

/**
 * Place-keeping restore for the daily session player (pilot item 22).
 *
 * Pure decision logic, separated from storage so the scoping rules are unit
 * testable: stored progress is honored only for the SAME local day AND the
 * SAME queue identity (ordered beat ids). Yesterday's progress or the ids of
 * a regenerated queue must never skip learning. This carries no mastery or
 * activity evidence: restored beats are only skipped for navigation, the
 * evidence writes stay on the existing beat-completion path.
 *
 * Skipped beats are tracked separately (Task 5): a learner who deliberately
 * skips a beat must not encounter it again after interruption, but the skip
 * must NEVER be recorded as completion or award learning evidence.
 */
object SessionResumePlanner {

    data class StoredProgress(
        val epochDay: Long,
        val queueSignature: String,
        val completedBeatIds: Set<String>,
        val skippedBeatIds: Set<String> = emptySet()
    )

    data class RestorePlan(
        val completedBeatIds: Set<String>,
        val skippedBeatIds: Set<String>,
        val pinnedBeatIndex: Int,
        val allCompleted: Boolean
    )

    fun queueSignature(queue: List<DailySessionBeat>): String =
        queue.joinToString("|") { it.id }

    fun plan(
        stored: StoredProgress?,
        queue: List<DailySessionBeat>,
        todayEpochDay: Long,
        initialBeatIndex: Int = 0
    ): RestorePlan {
        if (queue.isEmpty()) return RestorePlan(emptySet(), emptySet(), pinnedBeatIndex = -1, allCompleted = false)
        val usable = stored != null &&
            stored.epochDay == todayEpochDay &&
            stored.queueSignature == queueSignature(queue)
        if (!usable) {
            val freshIndex = initialBeatIndex.coerceIn(0, queue.size - 1)
            return RestorePlan(emptySet(), emptySet(), freshIndex, allCompleted = false)
        }
        val validIds = queue.map { it.id }.toSet()
        val completed = stored!!.completedBeatIds.intersect(validIds)
        // A skip is honored only if the beat was not later completed; completion
        // always wins so a revisited-and-completed beat never reverts to skipped.
        val skipped = stored.skippedBeatIds.intersect(validIds) - completed
        val resolved = completed + skipped
        val firstRemaining = queue.indexOfFirst { it.id !in resolved }
        return if (firstRemaining == -1) {
            RestorePlan(completed, skipped, pinnedBeatIndex = -1, allCompleted = true)
        } else {
            RestorePlan(completed, skipped, firstRemaining, allCompleted = false)
        }
    }
}
