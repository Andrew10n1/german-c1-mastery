package com.example.domain.reviewforecast

/**
 * SRS-Prognose (7-day review forecast) — Lane H new feature, 2 Dec 2026 (Instinct).
 *
 * Buckets upcoming review due-dates into a 7-day outlook so the learner sees
 * the workload wave before it hits, plus an honesty signal when a day exceeds
 * a realistic capacity. Pure domain logic: any spaced-repetition store can
 * supply due timestamps; nothing here reads Room or the network.
 */

/** One day in the forecast. */
data class ReviewForecastDay(
    /** 0 = today, 6 = a week from today. */
    val dayOffset: Int,
    val dueCount: Int,
    /** True when [dueCount] exceeds the configured daily capacity. */
    val overloaded: Boolean,
)

data class ReviewForecast(
    val days: List<ReviewForecastDay>,
    /** Due right now (overdue + today already counted in day 0). */
    val dueToday: Int,
    /** Total due across the whole window. */
    val weekTotal: Int,
    /** First overloaded day offset, or null when the week fits the capacity. */
    val firstOverloadedDay: Int?,
    /** Suggested steady daily pace (ceil of weekTotal / 7). */
    val suggestedDailyPace: Int,
    /** The daily capacity the overload flags were computed against. */
    val dailyCapacity: Int,
)

object ReviewForecastEngine {

    const val DEFAULT_DAILY_CAPACITY: Int = 30
    private const val DAY_SECONDS: Long = 86_400

    /**
     * Daily review capacity derived from the learner's own demonstrated pace
     * (3 Dec 2026, Instinct): the median reviews per active day over the last
     * 14 days, clamped to 5..100. With fewer than 3 active days the history is
     * too thin to say anything and [fallback] is used. [reviewedAtMillis] holds
     * one lastReviewedAt timestamp per reviewed card.
     */
    fun suggestDailyCapacity(
        reviewedAtMillis: List<Long>,
        nowEpochSec: Long,
        fallback: Int = DEFAULT_DAILY_CAPACITY,
    ): Int {
        val windowStart = nowEpochSec - 14 * DAY_SECONDS
        val perDay = HashMap<Long, Int>()
        for (ms in reviewedAtMillis) {
            if (ms <= 0L) continue
            val sec = ms / 1000
            if (sec < windowStart || sec > nowEpochSec) continue
            val day = (nowEpochSec - sec) / DAY_SECONDS
            perDay[day] = (perDay[day] ?: 0) + 1
        }
        if (perDay.size < 3) return fallback
        val sorted = perDay.values.sorted()
        val median = sorted[sorted.size / 2]
        return median.coerceIn(5, 100)
    }

    /**
     * Build the 7-day forecast.
     *
     * [dueEpochSecs]: one timestamp per due review item (any source).
     * [nowEpochSec]: current time; day boundaries are computed in UTC-day
     * buckets relative to it — [nowEpochSec] is treated as the start of
     * "today" for bucket 0, so items due in the last 24 h or overdue land
     * in day 0, matching how a learner experiences "due today".
     */
    fun forecast(
        dueEpochSecs: List<Long>,
        nowEpochSec: Long,
        dailyCapacity: Int = DEFAULT_DAILY_CAPACITY,
    ): ReviewForecast {
        require(dailyCapacity > 0) { "capacity must be positive" }
        val buckets = IntArray(7)
        for (due in dueEpochSecs) {
            val delta = due - nowEpochSec
            val offset = when {
                delta <= 0 -> 0
                else -> (delta / DAY_SECONDS).toInt().let {
                    if (delta % DAY_SECONDS == 0L) it else it + 1
                }
            }
            // Items due beyond the 7-day window are outside the forecast.
            if (offset in 0..6) buckets[offset]++
        }
        val days = (0..6).map { offset ->
            ReviewForecastDay(offset, buckets[offset], buckets[offset] > dailyCapacity)
        }
        val weekTotal = buckets.sum()
        return ReviewForecast(
            days = days,
            dueToday = buckets[0],
            weekTotal = weekTotal,
            firstOverloadedDay = days.firstOrNull { it.overloaded }?.dayOffset,
            suggestedDailyPace = (weekTotal + 6) / 7,
            dailyCapacity = dailyCapacity,
        )
    }
}
