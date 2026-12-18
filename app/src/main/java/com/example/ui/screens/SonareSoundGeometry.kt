package com.example.ui.screens

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Original Sonare mark, extruded into a light, reusable set of mesh bands. No app state or view hit targets. */
internal object SonareSoundGeometry {
    data class Point(val x: Float, val y: Float, val z: Float) {
        operator fun plus(other: Point) = Point(x + other.x, y + other.y, z + other.z)
        operator fun minus(other: Point) = Point(x - other.x, y - other.y, z - other.z)
        operator fun times(scale: Float) = Point(x * scale, y * scale, z * scale)
        fun dot(other: Point) = x * other.x + y * other.y + z * other.z
        fun cross(other: Point) = Point(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x)
        fun unit(): Point = this * (1f / sqrt(dot(this)).coerceAtLeast(1e-10f))
    }
    data class Face(val a: Point, val b: Point, val c: Point, val d: Point, val normal: Point)
    data class Camera(val angle: Float, val tilt: Float, val focal: Float)
    data class ScreenPoint(val x: Float, val y: Float, val z: Float)

    // Control points are the original in-app sign, not geometry from either reference video.
    private val rails = listOf(
        floatArrayOf(214f,420f, 294f,294f, 430f,242f, 554f,274f, 654f,300f, 714f,371f, 687f,448f,
            664f,513f, 591f,534f, 516f,498f, 445f,463f, 374f,454f, 311f,500f),
        floatArrayOf(352f,616f, 439f,704f, 555f,725f, 659f,666f, 733f,624f, 766f,548f, 716f,477f)
    )
    private val back = Point(0f, 0f, 1f)
    private const val samples = 24
    private const val profile = 14

    val faces: List<Face> by lazy { rails.flatMap(::sweep) }

    private fun sweep(rail: FloatArray): List<Face> {
        fun target(i: Int, at: Int) = rail[i * 2 + at]
        val lastCurve = (rail.size / 2 - 1) / 3 - 1
        val stations = ArrayList<Point>((lastCurve + 1) * samples + 1)
        for (curve in 0..lastCurve) {
            val stop = if (curve == lastCurve) samples else samples - 1
            for (i in 0..stop) {
                val t = i / samples.toFloat()
                val u = 1f - t
                fun cubic(axis: Int): Float {
                    val b = curve * 3
                    return u*u*u*target(b,axis) + 3*u*u*t*target(b+1,axis) +
                        3*u*t*t*target(b+2,axis) + t*t*t*target(b+3,axis)
                }
                val x = cubic(0); val y = cubic(1)
                stations += Point((x-490f)/620f,(y-485f)/620f,.12f*sin((x-351)/170)+.07f*cos((y-302)/172))
            }
        }
        val rings = stations.mapIndexed { i, p ->
            val tangent = (stations[(i+1).coerceAtMost(stations.lastIndex)] - stations[(i-1).coerceAtLeast(0)]).unit()
            val normal = tangent.cross(back).unit(); val binormal = normal.cross(tangent).unit()
            val bevel = sqrt(minOf(1f,.02f+i/10f,.02f+(stations.lastIndex-i)/10f))
            List(profile) { slice ->
                val phi = 2f * PI.toFloat() * slice/profile
                p + normal * (cos(phi)*.048f*bevel) + binormal * (sin(phi)*.073f*bevel)
            }
        }
        return buildList {
            for (i in 0 until rings.lastIndex) for (k in 0 until profile) {
                val next = (k+1)%profile
                val a = rings[i][k]; val b = rings[i+1][k]; val c = rings[i+1][next]; val d = rings[i][next]
                var normal = (b-a).cross(d-a).unit()
                if (normal.dot((a+b+c+d)*.25f-stations[i]) < 0f) normal *= -1f
                add(Face(a,b,c,d,normal))
            }
        }
    }

    fun pose(point: Point, camera: Camera): ScreenPoint {
        val sx = sin(camera.tilt); val cx = cos(camera.tilt)
        val wy = point.y*cx - point.z*sx; val wz = point.y*sx + point.z*cx
        val sy = sin(camera.angle); val cy = cos(camera.angle)
        val x = point.x*cy + wz*sy; val z = -point.x*sy + wz*cy
        val denominator = (1.44f-z).coerceAtLeast(.40f)
        return ScreenPoint(x*camera.focal/denominator,wy*camera.focal/denominator,z)
    }
}
