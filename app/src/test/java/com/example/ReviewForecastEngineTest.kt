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
    fun `future items bucket into their calendar offset`() {
        val forecast = ReviewForecastEngine.forecast(
            dueEpochSecs = listOf(
                now + 3_600,            // in 1 h -> day 1
                now + 86_400,           // exactly +1 day -> day 1
                now + 86_400 + 1,       // just past -> day 2
                now + 86_400 * 6,       // +6 days -> day 6
                now + 86_400 * 8,       // beyond the window -> dropped
            ),
            nowEpochSec = now,
        )
        assertEquals(0, forecast.days[0].dueCount)
        assertEquals(2, forecast.days[1].dueCount)
        assertEquals(1, forecast.days[2].dueCount)
        assertEquals(1, forecast.days[6].dueCount)
        assertEquals(4, forecast.weekTotal)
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
