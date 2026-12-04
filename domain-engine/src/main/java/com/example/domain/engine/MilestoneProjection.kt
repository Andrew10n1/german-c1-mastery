package com.example.domain.engine

import kotlin.math.ceil

/** One weekly readiness reading (0..100), weekIndex counts weeks from any fixed start. */
data class ReadinessWeek(val weekIndex: Int, val readiness: Int)

enum class MilestoneStatus { REACHED, ON_TRACK, SLOW, NO_PROGRESS, TOO_LITTLE_DATA }

data class MilestoneProjection(
    val status: MilestoneStatus,
    val currentReadiness: Int?,
    val target: Int,
    /** Gain per week from a least-squares fit; null with too little data. */
    val pointsPerWeek: Float?,
    /** Rounded-up weeks to the target at the fitted pace; null unless ON_TRACK or SLOW. */
    val weeksToTarget: Int?,
    /** A pessimistic and an optimistic estimate around [weeksToTarget]; null when it is. */
    val weeksRange: IntRange?
)

/**
 * Weeks-to-C1 projection for the milestone dashboard (engine only). Honest by design:
 * fewer than [MIN_WEEKS] readings, or a flat or falling trend, never produce a date.
 * [target] is the gated readiness that counts as C1-ready; it is a config value.
 */
object MilestoneEngine {
    const val DEFAULT_TARGET = 75
    const val MIN_WEEKS = 3
    const val MAX_WEEKS = 104
    /** Above this many weeks the pace is called SLOW instead of ON_TRACK. */
    const val SLOW_AFTER_WEEKS = 52

    fun project(history: List<ReadinessWeek>, target: Int = DEFAULT_TARGET): MilestoneProjection {
        val t = target.coerceIn(1, 100)
        val pts = history.filter { it.readiness in 0..100 }
            .groupBy { it.weekIndex }.map { (w, l) -> ReadinessWeek(w, l.last().readiness) }
            .sortedBy { it.weekIndex }
        val current = pts.lastOrNull()?.readiness
        if (current != null && current >= t) {
            return MilestoneProjection(MilestoneStatus.REACHED, current, t, null, 0, 0..0)
        }
        if (pts.size < MIN_WEEKS) {
            return MilestoneProjection(MilestoneStatus.TOO_LITTLE_DATA, current, t, null, null, null)
        }
        val slope = slope(pts)
        if (slope <= 0.05f) {
            return MilestoneProjection(MilestoneStatus.NO_PROGRESS, current, t, slope, null, null)
        }
        val gap = (t - current!!).toFloat()
        val weeks = ceil(gap / slope).toInt().coerceIn(1, MAX_WEEKS)
        val recent = pts.takeLast(maxOf(MIN_WEEKS, pts.size / 2))
        val recentSlope = slope(recent).coerceAtLeast(0.05f)
        val a = ceil(gap / recentSlope).toInt().coerceIn(1, MAX_WEEKS)
        val range = minOf(weeks, a)..maxOf(weeks, a)
        val status = if (weeks > SLOW_AFTER_WEEKS) MilestoneStatus.SLOW else MilestoneStatus.ON_TRACK
        return MilestoneProjection(status, current, t, slope, weeks, range)
    }

    private fun slope(pts: List<ReadinessWeek>): Float {
        val n = pts.size
        if (n < 2) return 0f
        val mx = pts.map { it.weekIndex.toDouble() }.average()
        val my = pts.map { it.readiness.toDouble() }.average()
        val sxx = pts.sumOf { (it.weekIndex - mx) * (it.weekIndex - mx) }
        if (sxx == 0.0) return 0f
        return (pts.sumOf { (it.weekIndex - mx) * (it.readiness - my) } / sxx).toFloat()
    }
}
