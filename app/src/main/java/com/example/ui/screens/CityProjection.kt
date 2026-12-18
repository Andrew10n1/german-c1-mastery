package com.example.ui.screens

import kotlin.math.cos
import kotlin.math.sin

/** Pinhole projection in normalized coordinates. Near architecture crosses a larger part of the viewport than the skyline. */
internal object CityProjection {
    data class Point(val x: Float, val y: Float, val z: Float)
    data class Pixel(val x: Float, val y: Float, val depth: Float)
    data class View(val x: Float, val y: Float, val focal: Float, val yawDegrees: Float)

    fun point(p: Point, view: View): Pixel? {
        val yaw = view.yawDegrees * (Math.PI.toFloat() / 180f)
        val c = cos(yaw)
        val s = sin(yaw)
        val dx = p.x - view.x
        val dy = p.y - view.y
        val z = p.z * c + dx * s
        if (z < .30f) return null
        val u = dx * c - p.z * s
        return Pixel(.50f + u * view.focal / z, .38f + dy * view.focal / z, z)
    }
}
