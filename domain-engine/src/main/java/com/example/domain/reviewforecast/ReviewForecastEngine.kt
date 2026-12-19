package com.example.domain.reviewforecast

import java.util.Calendar
import java.util.TimeZone

data class ReviewForecastDay(
    val dayOffset: Int,
    val dueCount: Int,
    val overloaded: Boolean,
    val startEpochSec: Long = 0L,
)

data class ReviewForecast(
    val days: List<ReviewForecastDay>,
    /** Only already-due cards. Day zero additionally includes cards scheduled later today. */
    val dueToday: Int,
    val weekTotal: Int,
    val firstOverloadedDay: Int?,
    val suggestedDailyPace: Int,
    val dailyCapacity: Int,
)

data class ReviewCapacity(val count: Int, val basedOnHistory: Boolean)

object ReviewForecastEngine {
    const val DEFAULT_DAILY_CAPACITY: Int = 30

    fun suggestDailyCapacity(
        reviewedAtMillis: List<Long>,
        nowEpochSec: Long,
        fallback: Int = DEFAULT_DAILY_CAPACITY,
        zone: TimeZone = TimeZone.getDefault(),
    ): Int = capacity(reviewedAtMillis, nowEpochSec, fallback, zone).count

    /** Median of the active local days in the last 14 calendar days, including today. */
    fun capacity(
        reviewedAtMillis: List<Long>,
        nowEpochSec: Long,
        fallback: Int = DEFAULT_DAILY_CAPACITY,
        zone: TimeZone = TimeZone.getDefault(),
    ): ReviewCapacity {
        val now = nowEpochSec * 1000
        val today = localDay(nowEpochSec, zone)
        val firstDay = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -13) }.timeInMillis
        val dates = HashMap<Int, Int>()
        val local = Calendar.getInstance(zone)
        for (ms in reviewedAtMillis) {
            if (ms <= 0L || ms < firstDay || ms > now + 999) continue
            local.timeInMillis = ms
            val day = local.get(Calendar.YEAR) * 400 + local.get(Calendar.DAY_OF_YEAR)
            dates[day] = (dates[day] ?: 0) + 1
        }
        if (dates.size < 3) return ReviewCapacity(fallback, basedOnHistory = false)
        val sorted = dates.values.sorted()
        return ReviewCapacity(sorted[sorted.size / 2].coerceIn(5, 100), basedOnHistory = true)
    }

    /** A calendar forecast in the selected timezone, not seven 24-hour periods starting now. */
    fun forecast(
        dueEpochSecs: List<Long>,
        nowEpochSec: Long,
        dailyCapacity: Int = DEFAULT_DAILY_CAPACITY,
        zone: TimeZone = TimeZone.getDefault(),
    ): ReviewForecast = forecastMillis(dueEpochSecs.map { it * 1000 }, nowEpochSec * 1000, dailyCapacity, zone)

    fun forecastMillis(
        dueEpochMs: List<Long>,
        nowEpochMs: Long,
        dailyCapacity: Int = DEFAULT_DAILY_CAPACITY,
        zone: TimeZone = TimeZone.getDefault(),
    ): ReviewForecast {
        require(dailyCapacity > 0) { "capacity must be positive" }
        val local = localDay(nowEpochMs / 1000, zone)
        val starts = LongArray(8) {
            val start = local.timeInMillis
            local.add(Calendar.DAY_OF_YEAR, 1)
            start
        }
        var dueNow = 0
        val buckets = IntArray(7)
        for (due in dueEpochMs) {
            if (due <= nowEpochMs) dueNow++
            val offset = when {
                due < starts[0] -> 0
                due >= starts.last() -> continue
                else -> (0..6).first { due < starts[it + 1] }
            }
            buckets[offset]++
        }
        val days = buckets.mapIndexed { day, count -> ReviewForecastDay(day, count, count > dailyCapacity, starts[day] / 1000) }
        val weekTotal = buckets.sum()
        return ReviewForecast(days, dueNow, weekTotal, days.firstOrNull { it.overloaded }?.dayOffset,
            (weekTotal + 6) / 7, dailyCapacity)
    }

    private fun localDay(nowEpochSec: Long, zone: TimeZone): Calendar = Calendar.getInstance(zone).apply {
        timeInMillis = nowEpochSec * 1000
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}
