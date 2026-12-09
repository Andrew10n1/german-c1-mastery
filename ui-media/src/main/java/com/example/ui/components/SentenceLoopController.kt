package com.example.ui.components

/**
 * Shared state machine for "Satz wiederholen" (9 Dec 2026, slice player-loop-speed). One controller per
 * player; the host feeds it playback positions and it asks for seeks through [seek]. No Android imports.
 *
 * Rules (timing maths come from [SentenceLooper]):
 *  - Off by default. [enableAt] locks the sentence playing at that position.
 *  - [tick] at or past the locked sentence's end seeks back to its start. With a finite [repeatLimit] N the
 *    sentence plays N times in total; after the last pass the loop switches itself off and playback simply
 *    carries on into the next sentence. [UNLIMITED] repeats until the learner switches it off.
 *  - A learner seek into another sentence re-locks the loop there and starts the pass count again.
 *  - [previous] and [next] jump to a sentence start, keep the loop on when it was on, and reset the pass count.
 *  - Without segments (no real timings) nothing can be enabled: [available] is false and every call is a no-op,
 *    so the host shows an honest disabled state.
 */
class SentenceLoopController(private val seek: (Long) -> Unit) {
    var segments: List<LoopSegment> = emptyList()
        private set
    var enabled: Boolean = false
        private set
    var lockedIndex: Int = -1
        private set

    /** Total plays of one sentence; [UNLIMITED] (0) means until switched off. */
    var repeatLimit: Int = UNLIMITED
        private set

    /** Which pass of the locked sentence is playing now (1-based); 0 while the loop is off. */
    var pass: Int = 0
        private set

    val available: Boolean get() = segments.isNotEmpty()

    fun setSegments(newSegments: List<LoopSegment>) {
        segments = newSegments
        if (newSegments.isEmpty()) disable() else if (lockedIndex > newSegments.lastIndex) lock(newSegments.lastIndex)
    }

    fun setRepeatLimit(limit: Int) {
        repeatLimit = if (limit in ALLOWED_LIMITS) limit else UNLIMITED
    }

    /** Next value in [ALLOWED_LIMITS] after the current one (wraps). */
    fun cycleRepeatLimit() {
        repeatLimit = ALLOWED_LIMITS[(ALLOWED_LIMITS.indexOf(repeatLimit) + 1) % ALLOWED_LIMITS.size]
    }

    /** Switch the loop on for the sentence at [positionMs]. False (and nothing changes) without segments. */
    fun enableAt(positionMs: Long): Boolean {
        if (!available) return false
        enabled = true
        lock(SentenceLooper.lockAt(segments, positionMs))
        return true
    }

    fun disable() {
        enabled = false
        lockedIndex = -1
        pass = 0
    }

    /**
     * One playback tick. Returns true when it asked [seek] to restart the sentence. Call only while playing.
     */
    fun tick(positionMs: Long): Boolean {
        if (!enabled || !available) return false
        val decision = SentenceLooper.decide(segments, lockedIndex, positionMs)
        if (decision.lockedIndex != lockedIndex) {
            lock(decision.lockedIndex)
            return false
        }
        val target = decision.seekToMs ?: return false
        if (repeatLimit == UNLIMITED || pass < repeatLimit) {
            pass++
            seek(target)
            return true
        }
        disable() // last pass finished: playback continues into the next sentence
        return false
    }

    /** Jump to the previous sentence (music-player rule); returns the sentence start or null. */
    fun previous(positionMs: Long): Long? = jump(SentenceLooper.previousIndex(segments, positionMs))

    /** Jump to the next sentence; null at the last sentence or without segments. */
    fun next(positionMs: Long): Long? = jump(SentenceLooper.nextIndex(segments, positionMs))

    private fun jump(index: Int): Long? {
        val seg = segments.getOrNull(index) ?: return null
        if (enabled) lock(index)
        seek(seg.startMs)
        return seg.startMs
    }

    private fun lock(index: Int) {
        lockedIndex = index
        pass = 1
    }

    companion object {
        const val UNLIMITED = 0
        val ALLOWED_LIMITS: List<Int> = listOf(UNLIMITED, 2, 3, 5)

        /** "∞", "2×", "3×", "5×". */
        fun limitLabel(limit: Int): String = if (limit == UNLIMITED) "∞" else "$limit×"

        /** Spoken form for TalkBack. */
        fun limitSpoken(limit: Int): String = if (limit == UNLIMITED) "unbegrenzt" else "$limit Mal"

        /** "Durchgang 2 von 3" / "Durchgang 2". */
        fun passLabel(pass: Int, limit: Int): String =
            if (limit == UNLIMITED) "Durchgang $pass" else "Durchgang $pass von $limit"
    }
}
