package com.example.ui.screens

/** Bounded, gesture-linked editorial depth. No timer, sensor, focus change or layout measurement. */
internal data class ExploreEditorialDepth(
    val photoTranslationY: Float,
    val photoScale: Float,
    val photoRotationX: Float,
    val issueTranslationY: Float,
    val issueRotationY: Float
) {
    companion object {
        private val neutral = ExploreEditorialDepth(0f, 1f, 0f, 0f, 0f)

        fun at(scrollPx: Float, coverHeightPx: Float, staticFrame: Boolean = false): ExploreEditorialDepth {
            if (staticFrame || !coverHeightPx.isFinite() || coverHeightPx <= 0f || !scrollPx.isFinite()) return neutral
            val p = (scrollPx / (coverHeightPx * 0.66f)).coerceIn(0f, 1f)
            if (p == 0f) return neutral
            // Two planes move by different distances. Extra photo overscan covers the
            // movement, so the existing fixed scrim never exposes a frame edge.
            return ExploreEditorialDepth(
                photoTranslationY = coverHeightPx * 0.054f * p,
                photoScale = 1f + 0.16f * p,
                photoRotationX = -3.2f * p,
                issueTranslationY = coverHeightPx * 0.019f * p,
                issueRotationY = 4.2f * p
            )
        }
    }
}
