package com.example

import com.example.domain.reviewforecast.ReviewForecastEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lane H (new features), 2 Dec 2026 (Instinct): SRS-Prognose forecast tests.
 */
class ReviewForecastEngineTest {

    private val now = 1_764_700_000L // fixed reference instant

    @Test
    fun `overdue and due-now items land in day zero`() {
        val forecast = ReviewForecastEngine.forecast(
            dueEpochSecs = listOf(now - 86_400 * 5, now - 1, now),
            nowEpochSec = now,
        )
        assertEquals(3, forecast.dueToday)
        assertEquals(3, forecast.weekTotal)
    }

    @Test
    fun `today later and local midnight are separate bins from what is due now`() {
        val zone = java.util.TimeZone.getTimeZone("Europe/Berlin")
        fun instant(s: String) = java.time.Instant.parse(s).toEpochMilli()
        val start = instant("2026-03-28T22:59:59.100Z") // local 23:59:59 before spring-forward Sunday
        val forecast = ReviewForecastEngine.forecastMillis(
            dueEpochMs = listOf(start - 1, start + 150, instant("2026-03-28T23:00:00Z"),
                instant("2026-03-29T21:59:59Z"), instant("2026-03-29T22:00:00Z"),
                instant("2026-04-03T22:00:00Z")), nowEpochMs = start, zone = zone,
        )
        assertEquals(1, forecast.dueToday)
        assertEquals(listOf(2, 2, 1, 0, 0, 0, 0), forecast.days.map { it.dueCount })
        assertEquals(23 * 3600L, forecast.days[2].startEpochSec - forecast.days[1].startEpochSec)
        assertEquals(5, forecast.weekTotal)
    }

    @Test
    fun `the autumn midnight buckets include the full 25 hour day`() {
        val zone = java.util.TimeZone.getTimeZone("Europe/Berlin")
        fun sec(s: String) = java.time.Instant.parse(s).epochSecond
        val forecast = ReviewForecastEngine.forecast(
            listOf(sec("2026-10-25T22:59:59Z"), sec("2026-10-25T23:00:00Z")),
            sec("2026-10-24T21:00:00Z"), zone = zone,
        )
        assertEquals(listOf(0, 1, 1, 0, 0, 0, 0), forecast.days.map { it.dueCount })
        assertEquals(25 * 3600L, forecast.days[2].startEpochSec - forecast.days[1].startEpochSec)
    }

    @Test
    fun `overloaded days are flagged and first one reported`() {
        val dues = List(31) { now + 86_400 * 2 } + List(5) { now }
        val forecast = ReviewForecastEngine.forecast(dues, now, dailyCapacity = 30)
        assertTrue(forecast.days[2].overloaded)
        assertEquals(2, forecast.firstOverloadedDay)
        assertEquals(5, forecast.dueToday)
    }

    @Test
    fun `calm week reports no overload and a steady pace`() {
        val dues = (0..6).flatMap { day -> List(10) { now + 86_400L * day } }
        val forecast = ReviewForecastEngine.forecast(dues, now)
        assertNull(forecast.firstOverloadedDay)
        assertEquals(70, forecast.weekTotal)
        assertEquals(10, forecast.suggestedDailyPace)
    }

    @Test
    fun `empty forecast is all zeros, not an exception`() {
        val forecast = ReviewForecastEngine.forecast(emptyList(), now)
        assertEquals(0, forecast.weekTotal)
        assertEquals(0, forecast.suggestedDailyPace)
        assertEquals(7, forecast.days.size)
    }

    @Test
    fun `capacity suggestion falls back with thin history`() {
        val reviewed = listOf(now * 1000, (now - 86_400) * 1000)
        assertEquals(
            ReviewForecastEngine.DEFAULT_DAILY_CAPACITY,
            ReviewForecastEngine.suggestDailyCapacity(reviewed, now),
        )
    }

    @Test
    fun `capacity suggestion uses the median active day`() {
        // 4 active days with 10, 20, 30, 40 reviews -> median 30 (sorted[4/2]).
        val reviewed = buildList {
            repeat(10) { add((now - 86_400) * 1000) }
            repeat(20) { add((now - 2 * 86_400) * 1000) }
            repeat(30) { add((now - 3 * 86_400) * 1000) }
            repeat(40) { add((now - 4 * 86_400) * 1000) }
        }
        assertEquals(30, ReviewForecastEngine.suggestDailyCapacity(reviewed, now))
    }

    @Test
    fun `capacity suggestion clamps to a sane range`() {
        val tiny = List(3) { d -> List(1) { (now - (d + 1) * 86_400) * 1000 } }.flatten()
        assertEquals(5, ReviewForecastEngine.suggestDailyCapacity(tiny, now))
        val huge = List(3) { d -> List(500) { (now - (d + 1) * 86_400) * 1000 } }.flatten()
        assertEquals(100, ReviewForecastEngine.suggestDailyCapacity(huge, now))
    }

    @Test
    fun `capacity suggestion ignores reviews outside the 14 day window`() {
        val old = List(4) { d -> List(50) { (now - (20L + d) * 86_400) * 1000 } }.flatten()
        assertEquals(
            ReviewForecastEngine.DEFAULT_DAILY_CAPACITY,
            ReviewForecastEngine.suggestDailyCapacity(old, now),
        )
    }

    @Test
    fun `forecast reports the capacity it used`() {
        val forecast = ReviewForecastEngine.forecast(listOf(now), now, dailyCapacity = 12)
        assertEquals(12, forecast.dailyCapacity)
    }
}
