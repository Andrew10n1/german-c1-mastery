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
        val skippedBeatIds: Set<String> = emptySet(),
        val startedAtMs: Long = 0L
    )

    data class RestorePlan(
        val completedBeatIds: Set<String>,
        val skippedBeatIds: Set<String>,
        val pinnedBeatIndex: Int,
        val allCompleted: Boolean,
        val startedAtMs: Long = 0L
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
        val queueIds = queue.map { it.id }.toSet()
        val completed = stored!!.completedBeatIds.intersect(queueIds)
        val skipped = stored.skippedBeatIds.intersect(queueIds) - completed
        val firstRemaining = queue.indexOfFirst { it.id !in completed && it.id !in skipped }
        return if (firstRemaining == -1) {
            RestorePlan(completed, skipped, pinnedBeatIndex = -1, allCompleted = completed.size == queue.size, startedAtMs = stored.startedAtMs)
        } else {
            RestorePlan(completed, skipped, firstRemaining, allCompleted = false, startedAtMs = stored.startedAtMs)
        }
    }

    /**
     * 12 Dec 2026 (owner decision): progress is saved separately for Kurz, Standard and Lang. Each length builds a
     * different queue, so one shared record was overwritten whenever the learner switched length. STANDARD keeps the
     * original unsuffixed storage keys, so progress saved before this change is still found after the update.
     */
    fun storageSuffix(length: SessionLength): String =
        if (length == SessionLength.STANDARD) "" else "_${length.id}"

    private val EMPTY = StoredProgress(epochDay = -1L, queueSignature = "", completedBeatIds = emptySet(), skippedBeatIds = emptySet())

    fun forLength(all: Map<SessionLength, StoredProgress>, length: SessionLength): StoredProgress = all[length] ?: EMPTY

    /** Keep the existing start of the assessment window for this exact day and queue. */
    fun recordAssessmentWindowStart(
        all: Map<SessionLength, StoredProgress>,
        length: SessionLength,
        queue: List<DailySessionBeat>,
        todayEpochDay: Long,
        startedAtMs: Long
    ): Map<SessionLength, StoredProgress> {
        if (queue.isEmpty() || startedAtMs <= 0L) return all
        val signature = queueSignature(queue)
        val stored = forLength(all, length)
        val base = if (stored.epochDay == todayEpochDay && stored.queueSignature == signature) stored
        else StoredProgress(todayEpochDay, signature, emptySet())
        if (base.startedAtMs > 0L) return all
        return all + (length to base.copy(startedAtMs = startedAtMs))
    }

    /** Record a completed (or deliberately skipped) beat for [length] only; the other lengths are left untouched. */
    fun record(
        all: Map<SessionLength, StoredProgress>,
        length: SessionLength,
        queue: List<DailySessionBeat>,
        beatId: String,
        skipped: Boolean,
        todayEpochDay: Long
    ): Map<SessionLength, StoredProgress> {
        if (queue.none { it.id == beatId }) return all
        val signature = queueSignature(queue)
        val stored = forLength(all, length)
        val base = if (stored.epochDay == todayEpochDay && stored.queueSignature == signature) stored
        else StoredProgress(todayEpochDay, signature, emptySet(), emptySet())
        if (skipped && beatId in base.completedBeatIds) return all
        val updated = if (skipped) {
            base.copy(completedBeatIds = base.completedBeatIds - beatId, skippedBeatIds = base.skippedBeatIds + beatId)
        } else {
            base.copy(completedBeatIds = base.completedBeatIds + beatId, skippedBeatIds = base.skippedBeatIds - beatId)
        }
        return all + (length to updated)
    }

    /**
     * Bug sweep 12 Dec 2026: keep today's started queue stable while the learner works through it.
     *
     * The daily queue is rebuilt from live data after every answer (mistake counts, mastery, EVPM ranking, the
     * prioritised exercise at the stint offset). Several beat ids carry that data (for example
     * `beat_probe_repair_<mistake count>`), so finishing one beat could change the ids or order of the queue. The
     * signature then no longer matched the stored progress, the player rebuilt its controller with nothing restored and
     * the learner landed on the first beat (and the cover) again, and the next completion was stored against a new
     * queue, dropping the earlier ones.
     *
     * Returns the stored queue, in its stored order, when today's [stored] record for this length has at least one
     * completed or skipped beat that is still unresolved and every stored id can be resolved: first from [live] (so beat
     * content stays fresh), then from [known] beats seen earlier in this process. Returns null (use the live queue) when
     * there is nothing to keep, the queue is unchanged, the stored session is finished, or any beat cannot be found, so
     * a pin can never invent or drop a beat.
     */
    fun pinnedQueue(
        stored: StoredProgress?,
        live: List<DailySessionBeat>,
        known: Map<String, DailySessionBeat>,
        todayEpochDay: Long
    ): List<DailySessionBeat>? {
        if (stored == null || stored.epochDay != todayEpochDay || stored.queueSignature.isBlank()) return null
        val resolved = stored.completedBeatIds + stored.skippedBeatIds
        if (resolved.isEmpty()) return null
        if (stored.queueSignature == queueSignature(live)) return null
        val ids = stored.queueSignature.split("|")
        if (ids.all { it in resolved }) return null
        val liveById = live.associateBy { it.id }
        val beats = ids.map { id -> liveById[id] ?: known[id] ?: return null }
        return if (queueSignature(beats) == stored.queueSignature) beats else null
    }

    /** A matching saved receipt can be displayed without changing the rebuilt queue or its progress. */
    fun reviewedRepairReceipt(
        stored: StoredProgress?,
        live: List<DailySessionBeat>,
        receipts: List<com.example.data.local.LearningObservationEntity>,
        dayKey: String,
        todayEpochDay: Long,
        stintOffset: Int,
        length: SessionLength
    ): ReviewedDailyRepair.Recovery? {
        if (stored == null || stored.epochDay != todayEpochDay) return null
        val storedIds = stored.queueSignature.split('|').toSet()
        val liveIds = live.map { it.id }.toSet()
        val resolved = stored.completedBeatIds + stored.skippedBeatIds
        return receipts.asSequence()
            .mapNotNull { ReviewedDailyRepair.recoveryReceipt(it, dayKey, stintOffset, length.id) }
            .filter { it.beatId in storedIds && it.beatId !in liveIds && it.beatId !in resolved }
            .maxWithOrNull(compareBy<ReviewedDailyRepair.Recovery> { it.savedAt }.thenBy { it.receiptId })
    }

}
