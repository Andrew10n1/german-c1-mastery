package com.example.ui.screens

/** A stage position, never a measure of learning, time spent or proficiency. */
internal object SessionDepthCamera {
    data class Pose(val centerX: Float, val centerY: Float, val zoom: Float, val tilt: Float)

    /** Visual edit progress. An open step, a skip or a turn is never evidence of assessment. */
    fun sculptureChapter(cover: Boolean, index: Int, total: Int): Float {
        if (cover) return .23f
        val fraction = if (total <= 1) 0f else index.coerceIn(0,total-1).toFloat()/(total-1)
        return .39f + .43f*fraction
    }

    fun frame(cover: Boolean, index: Int, total: Int): Pose {
        if (cover) return Pose(.65f, .245f, 1.14f, -11f)
        val fraction = if (total <= 1) 0f else index.coerceIn(0, total - 1).toFloat() / (total - 1)
        return Pose(.66f - .30f * fraction, .155f - .035f * fraction, .66f + .18f * fraction,
            -6f + 12f * fraction)
    }
}
