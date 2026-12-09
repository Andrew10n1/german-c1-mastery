package com.example.ui.components

import com.example.audio.PublishedTranscriptCue

/** One loopable sentence: a transcript cue with real timings. [cueIndex] indexes the original cue list. */
data class LoopSegment(val cueIndex: Int, val startMs: Long, val endMs: Long)

/** What the playback tick should do for sentence looping: new locked segment and an optional seek. */
data class LoopDecision(val lockedIndex: Int, val seekToMs: Long?)

/**
 * Pure rules for "Satz wiederholen" and previous/next sentence (8 Dec 2026). No Android imports.
 *
 * Segments exist only where the transcript carries real timings: a cue needs a start, and an end taken from
 * its own end, else the next timed cue's start, else the known episode duration. Anything else is dropped,
 * so a plain-text transcript yields no segments and the host hides the controls.
 */
object SentenceLooper {
    /** Within this time of a sentence start, "previous" goes to the sentence before (like a music player). */
    const val RESTART_THRESHOLD_MS = 1_500L

    /** Position this far past a sentence end (a seek by the learner) re-locks the loop to the new sentence. */
    const val RELOCK_SLACK_MS = 1_500L

    fun segments(cues: List<PublishedTranscriptCue>, durationMs: Long = 0L): List<LoopSegment> {
        val out = ArrayList<LoopSegment>()
        var lastStart = -1L
        for ((i, cue) in cues.withIndex()) {
            val start = cue.startMs ?: continue
            if (start < 0 || start <= lastStart || cue.text.isBlank()) continue
            val nextStart = (i + 1 until cues.size)
                .firstNotNullOfOrNull { j -> cues[j].startMs?.takeIf { s -> s > start } }
            val end = cue.endMs?.takeIf { it > start }
                ?: nextStart
                ?: durationMs.takeIf { it > start }
                ?: continue
            lastStart = start
            out.add(LoopSegment(i, start, end))
        }
        return out
    }

    /** Index into [segments] of the sentence at [positionMs]: the last one starting at or before it; -1 before the first. */
    fun indexAt(segments: List<LoopSegment>, positionMs: Long): Int {
        var found = -1
        for (i in segments.indices) {
            if (segments[i].startMs <= positionMs) found = i else break
        }
        return found
    }

    /** Segment index "previous" jumps to; -1 without segments. */
    fun previousIndex(segments: List<LoopSegment>, positionMs: Long): Int {
        if (segments.isEmpty()) return -1
        val active = indexAt(segments, positionMs)
        if (active < 0) return 0
        val into = positionMs - segments[active].startMs
        return if (into > RESTART_THRESHOLD_MS) active else (active - 1).coerceAtLeast(0)
    }

    /** Segment index "next" jumps to; -1 at the last sentence or without segments. */
    fun nextIndex(segments: List<LoopSegment>, positionMs: Long): Int {
        if (segments.isEmpty()) return -1
        val next = indexAt(segments, positionMs) + 1
        return if (next <= segments.lastIndex) next else -1
    }

    /** Segment to lock when the learner switches the loop on at [positionMs]; -1 without segments. */
    fun lockAt(segments: List<LoopSegment>, positionMs: Long): Int =
        if (segments.isEmpty()) -1 else indexAt(segments, positionMs).coerceAtLeast(0)

    /**
     * One tick while looping. Inside the locked sentence nothing happens. At or past its end the sentence
     * restarts. Before its start, or far past its end (the learner dragged the slider), the loop re-locks to
     * the sentence now playing without a seek.
     */
    fun decide(segments: List<LoopSegment>, lockedIndex: Int, positionMs: Long): LoopDecision {
        val seg = segments.getOrNull(lockedIndex) ?: return LoopDecision(lockAt(segments, positionMs), null)
        return when {
            positionMs < seg.startMs || positionMs > seg.endMs + RELOCK_SLACK_MS ->
                LoopDecision(lockAt(segments, positionMs), null)
            positionMs >= seg.endMs -> LoopDecision(lockedIndex, seg.startMs)
            else -> LoopDecision(lockedIndex, null)
        }
    }
}
