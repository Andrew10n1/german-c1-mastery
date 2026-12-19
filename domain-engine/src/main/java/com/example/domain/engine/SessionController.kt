package com.example.domain.engine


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

    /**
     * D-36 (29 Nov 2026): distinct beat ids in the queue. Duplicates count
     * once — the resolved sets are sets, so comparing their size against
     * the raw list size could never reach equality with a duplicate id.
     */
    private val distinctBeatCount: Int = queue.distinctBy { it.id }.size

    init {
        val validIds = queue.map { it.id }.toSet()
        val validCompleted = restoredCompletedBeatIds.intersect(validIds)
        completedIds.addAll(validCompleted)
        // Mixed restoration contract: completion wins for a beat that appears
        // in BOTH restored sets (it was revisited and done — never re-presented
        // as a skip, and no evidence is awarded twice). Unrelated restored
        // skips remain navigation-only and are preserved. The two sets are
        // therefore disjoint after restore and must stay disjoint at runtime.
        skippedIds.addAll(restoredSkippedBeatIds.intersect(validIds) - validCompleted)
        // D-35 (29 Nov 2026): honour initialBeatIndex — the resume position
        // from SessionResumePlanner.plan (pinnedBeatIndex). Beats before it
        // are moved past for navigation only, exactly like a deliberate skip:
        // no completion evidence is recorded for them. With stored progress
        // these beats are already in the restored sets, so this is a no-op
        // there; it matters for a fresh resume, where the restored sets are
        // empty and the index used to be silently ignored (the session
        // restarted from the first beat). Completion still wins over the
        // resume offset, keeping the two sets disjoint.
        val resumeIndex = initialBeatIndex.coerceIn(0, queue.size)
        skippedIds.addAll(queue.take(resumeIndex).map { it.id }.toSet() - completedIds)
    }

    /** The beat that should be active right now, or null if none. */
    val activeBeat: DailySessionBeat?
        get() {
            if (queue.isEmpty()) return null
            val resolved = completedIds + skippedIds
            // D-36: compare against the distinct count, not the raw list size.
            if (resolved.size == distinctBeatCount) return null
            return queue.firstOrNull { it.id !in resolved }
        }

    /** Whether the full stint is complete (skip-safe: a beat counts once). */
    val isStintCompleted: Boolean
        // D-36 (29 Nov 2026): compare against the distinct beat count — with
        // duplicate ids the set size could never equal the list size, so the
        // session stayed "not complete" while activeBeat was already null.
        get() = queue.isNotEmpty() && (completedIds + skippedIds).size == distinctBeatCount

    /** Number of beats completed (evidence recorded). */
    val completedCount: Int get() = completedIds.size

    /** Beats deliberately skipped (exposed for persistence; never counted as completed). */
    val skippedBeatIds: Set<String> get() = skippedIds.toSet()

    /** Total beats in the queue. */
    val totalCount: Int get() = queue.size

    /** Read-only view of the ordered steps, for the cover's step rail (2 Dec 2026, Instinct, lane A). */
    val queuedBeats: List<DailySessionBeat> get() = queue.toList()

    /** Estimated remaining minutes (uncompleted, unskipped beats only). */
    val etaMinutes: Int
        get() = queue
            .filter { it.id !in completedIds && it.id !in skippedIds }
            // (Bug scan D-35/D-36 remainder, 29 Nov 2026.) Count each distinct
            // beat id once — duplicate ids in the queue used to double-count
            // their minutes here while completion already counted an id once.
            .distinctBy { it.id }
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
    fun completeBeat(beat: DailySessionBeat): DailySessionBeat? = completeActiveBeat(beat.id)

    /** An outgoing renderer can resolve only the beat which owns its callback. */
    fun completeActiveBeat(expectedBeatId: String): DailySessionBeat? {
        val current = activeBeat?.takeIf { it.id == expectedBeatId } ?: return null
        completedIds.add(current.id)
        return current
    }

    /** Move past the current beat, without adding completion evidence. */
    fun skipBeat(): DailySessionBeat? = activeBeat?.let { skipBeat(it.id) }

    /** In-flight controls from an old step cannot skip its successor. */
    fun skipBeat(expectedBeatId: String): DailySessionBeat? {
        val current = activeBeat?.takeIf { it.id == expectedBeatId } ?: return null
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
