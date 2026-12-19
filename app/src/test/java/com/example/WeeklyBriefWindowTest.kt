package com.example

import com.example.domain.weeklyletter.WeeklyBriefWindow
import java.time.Instant
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyBriefWindowTest {
    private val berlin = TimeZone.getTimeZone("Europe/Berlin")
    private fun ms(value: String) = Instant.parse(value).toEpochMilli()

    @Test fun weekStartsAtLocalMondayAndStopsAtTheSnapshot() {
        val now = ms("2026-12-16T08:11:01.310Z")
        val monday = ms("2026-12-13T23:00:00Z")
        val w = WeeklyBriefWindow.current(now, berlin)
        assertEquals("KW 51", w.label)
        assertEquals(monday, w.startMs)
        assertTrue(w.containsMillis(monday))
        assertFalse(w.containsMillis(monday - 1))
        assertTrue(w.containsMillis(now))
        assertFalse(w.containsMillis(now + 1))
        assertTrue(w.containsSeconds(now / 1000))
        assertFalse(w.containsSeconds(now / 1000 + 1))
    }

    @Test fun sundayJumpProducesA167HourWeekAndNextMondayIsSeparate() {
        val w = WeeklyBriefWindow.current(ms("2026-03-29T08:00:00Z"), berlin)
        assertEquals(ms("2026-03-22T23:00:00Z"), w.startMs)
        assertEquals(ms("2026-03-29T22:00:00Z"), w.endsBeforeMs)
        assertEquals(167, (w.endsBeforeMs - w.startMs) / 3_600_000L)
        val monday = WeeklyBriefWindow.current(w.endsBeforeMs, berlin)
        assertEquals(w.endsBeforeMs, monday.startMs)
        assertEquals(w.weekNumber + 1, monday.weekNumber)
    }

    @Test fun isoFirstWeekMayStartInThePreviousYear() {
        val w = WeeklyBriefWindow.current(ms("2025-01-01T12:00:00Z"), berlin)
        assertEquals("KW 1", w.label)
        assertEquals(ms("2024-12-29T23:00:00Z"), w.startMs)
    }
}
