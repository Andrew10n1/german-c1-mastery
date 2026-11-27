package com.example.domain.engine

import com.example.domain.model.C1Pillar

/**
 * SessionController owns the mutable session-state machine that previously
 * lived inside SessionPlayerScreen: which beat is active, which beats are
 * completed or skipped, pause/hint state, and idempotent completion.
 *
 * It is a plain Kotlin class (no Compose dependencies) so it can be unit
 * tested independently of the UI. SessionPlayerScreen holds an instance via
 * `remember` and delegates UI events to it.
 */
class SessionController(
    private val queue: List<DailySessionBeat>,
    private val initialBeatIndex: Int = 0,
    private val restoredCompletedBeatIds: Set<String> = emptySet(),
    /** Restored deliberate skips — never converted into completion/evidence. */
    private val restoredSkippedBeatIds: Set<String> = emptySet()
) {
    /** Beats already completed in this session (restored + newly completed). */
    private val completedIds = mutableSetOf<String>()
    /** Beats skipped (moved past without recording completion evidence). */
    private val skippedIds = mutableSetOf<String>()

    init {
        val validIds = queue.map { it.id }.toSet()
        val validCompleted = restoredCompletedBeatIds.intersect(validIds)
        completedIds.addAll(validCompleted)
        val restoredSkipped = restoredSkippedBeatIds.intersect(validIds)
        // Defensive consistency: if the persisted completed and skipped sets
        // overlap, the skip snapshot is stale (a beat was revisited and
        // completed). Completion always wins and the entire skip snapshot is
        // discarded rather than silently skipping other learning.
        if (restoredSkipped.none { it in validCompleted }) {
            skippedIds.addAll(restoredSkipped)
        }
    }

    /** The beat that should be active right now, or null if none. */
    val activeBeat: DailySessionBeat?
        get() {
            if (queue.isEmpty()) return null
            if (completedIds.size == queue.size) return null
            return queue.firstOrNull { it.id !in completedIds && it.id !in skippedIds }
        }

    /** Whether the full stint is complete. */
    val isStintCompleted: Boolean
        get() = queue.isNotEmpty() && completedIds.size + skippedIds.size == queue.size

    /** Number of beats completed (evidence recorded). */
    val completedCount: Int get() = completedIds.size

    /** Beats deliberately skipped (exposed for persistence; never counted as completed). */
    val skippedBeatIds: Set<String> get() = skippedIds.toSet()

    /** Total beats in the queue. */
    val totalCount: Int get() = queue.size

    /** Estimated remaining minutes (uncompleted, unskipped beats only). */
    val etaMinutes: Int
        get() = queue
            .filter { it.id !in completedIds && it.id !in skippedIds }
            .sumOf { it.estimatedMinutes }

    /** Whether the hint overlay is currently shown. */
    var showHint: Boolean = false
        private set

    /** Whether the session is paused. */
    var paused: Boolean = false
        private set

    /** Toggle pause state. Returns the new state. */
    fun togglePause(): Boolean {
        paused = !paused
        return paused
    }

    /** Show or hide the hint card. */
    fun setHint(show: Boolean) {
        showHint = show
    }

    /**
     * Advance to the next sector after the current beat is completed.
     * Idempotent: completing an already-completed beat is a no-op.
     * Returns the newly completed beat, or null if none was completed.
     */
    fun completeBeat(beat: DailySessionBeat): DailySessionBeat? {
        if (beat.id in completedIds || beat.id in skippedIds) return null
        completedIds.add(beat.id)
        return beat
    }

    /**
     * Skip the current beat without recording completion evidence.
     * Skipped beats are excluded from progress (§8.2).
     * Returns the skipped beat, or null if there is none to skip.
     */
    fun skipBeat(): DailySessionBeat? {
        val current = activeBeat ?: return null
        skippedIds.add(current.id)
        return current
    }

    /**
     * Intentionally revisit a skipped beat so the learner can choose to do it
     * later. Returns true when the beat was skipped and is now eligible again.
     */
    fun revisitSkippedBeat(id: String): Boolean = skippedIds.remove(id)

    /** The controller reason (hint text) for the active beat, if any. */
    fun activeBeatHint(): String? = activeBeat?.controllerReason?.takeIf { it.isNotBlank() }
}
