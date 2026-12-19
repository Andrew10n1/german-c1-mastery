package com.example.ui.screens

/** Monotonic decoder samples over a selected cue, not proof of audibility or speech quality. */
internal class TempoCueReceipt(private val startMs: Long, private val endMs: Long) {
    private var previous: Long? = null
    private var valid = endMs > startMs
    private var moved = false
    private var samples = 0

    fun sample(positionMs: Long, playing: Boolean): Boolean {
        if (!valid) return false
        val before = previous
        if (before == null && positionMs !in (startMs - 260).coerceAtLeast(0)..(startMs + 420)) valid = false
        if (before != null && (positionMs + 85 < before || positionMs - before > 850)) valid = false
        if (positionMs > endMs + 540) valid = false
        if (!valid) return false
        if (playing && positionMs < endMs) {
            if (before != null && positionMs > before) moved = true
            samples++
        }
        previous = maxOf(positionMs, before ?: positionMs)
        return moved && samples >= 3 && positionMs >= endMs && playing
    }
}
