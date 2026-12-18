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

/** Keep one source image, but give each adjacent room a different editorial framing. */
internal data class ExploreEditorialRoomFrame(
    val xFraction: Float, val yFraction: Float, val zoom: Float, val rotationY: Float
) {
    companion object {
        fun at(index: Int?): ExploreEditorialRoomFrame = when (index) {
            1 -> ExploreEditorialRoomFrame(-0.033f, -0.013f, 0.102f, 3.2f) // Lesen: hold the left facade
            2 -> ExploreEditorialRoomFrame(0.028f, -0.009f, 0.083f, -3.5f) // Sehen: open the street
            3 -> ExploreEditorialRoomFrame(0.026f, 0.020f, 0.102f, -2.8f) // Hören: lower toward the square
            4 -> ExploreEditorialRoomFrame(-0.017f, 0.012f, 0.069f, 2.0f) // Erledigt: a closer chapter close
            else -> ExploreEditorialRoomFrame(0f, 0f, 0f, 0f)
        }
    }
}
