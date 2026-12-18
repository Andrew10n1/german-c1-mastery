package com.example.ui.screens

/** Geometry only: the state comes from the live session position, never from a timer or grade. */
internal object SessionRailLight {
    const val MAX_TRACKS = 12

    fun displayPosition(current: Int, total: Int): Float {
        if (total <= 1) return 0f
        val tracks = total.coerceAtMost(MAX_TRACKS)
        return (current.coerceIn(1, total) - 1f) * (tracks - 1f) / (total - 1f)
    }

    fun centerX(widthPx: Float, gapPx: Float, tracks: Int, position: Float): Float {
        if (!widthPx.isFinite() || widthPx <= 0f) return 0f
        val count = tracks.coerceIn(1, MAX_TRACKS)
        val gap = gapPx.takeIf { it.isFinite() }?.coerceIn(0f, widthPx / (count * 2f)) ?: 0f
        val slot = (widthPx - (count - 1) * gap) / count
        val p = position.takeIf { it.isFinite() }?.coerceIn(0f, count - 1f) ?: 0f
        return slot / 2f + (slot + gap) * p
    }
}
