package com.example.domain.weeklyletter

import java.util.Calendar
import java.util.TimeZone

/** The current ISO week, from its local Monday until the instant of the snapshot. */
data class WeeklyBriefWindow(
    val startMs: Long,
    val asOfMs: Long,
    val weekNumber: Int,
    val endsBeforeMs: Long,
    val previousStartMs: Long,
) {
    val label: String get() = "KW $weekNumber"
    fun containsMillis(ts: Long): Boolean = ts in startMs..asOfMs
    /** Journal sightings are stored as seconds, not millisecond-accurate timestamps. */
    fun containsSeconds(ts: Long): Boolean = ts in (startMs / 1000)..(asOfMs / 1000)

    companion object {
        fun current(nowMs: Long, zone: TimeZone = TimeZone.getDefault()): WeeklyBriefWindow {
            val local = Calendar.getInstance(zone).apply {
                firstDayOfWeek = Calendar.MONDAY
                minimalDaysInFirstWeek = 4
                timeInMillis = nowMs
            }
            val weekNumber = local.get(Calendar.WEEK_OF_YEAR)
            val elapsedDays = (local.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
            local.add(Calendar.DAY_OF_YEAR, -elapsedDays)
            local.set(Calendar.HOUR_OF_DAY, 0)
            local.set(Calendar.MINUTE, 0)
            local.set(Calendar.SECOND, 0)
            local.set(Calendar.MILLISECOND, 0)
            val start = local.timeInMillis
            local.add(Calendar.DAY_OF_YEAR, 7)
            val end = local.timeInMillis
            local.add(Calendar.DAY_OF_YEAR, -14)
            return WeeklyBriefWindow(start, nowMs, weekNumber, end, local.timeInMillis)
        }
    }
}
