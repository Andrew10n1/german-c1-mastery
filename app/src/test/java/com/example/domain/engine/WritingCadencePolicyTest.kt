package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Writing redesign (owner-approved, 4 Dec 2026, Instinct): 3 short writes/week, Mon/Wed/Fri. */
class WritingCadencePolicyTest {

    // 2026-12-04 is a Friday; epoch day 20791. Monday of that week = 20787.
    private val monday = 20787L

    @Test
    fun `weekday mapping anchors 1970-01-01 as Thursday`() {
        assertEquals(3, WritingCadencePolicy.weekdayOf(0L))
        assertEquals(0, WritingCadencePolicy.weekdayOf(4L)) // 1970-01-05 was a Monday
    }

    @Test
    fun `exactly three write days per week`() {
        assertEquals(3, WritingCadencePolicy.writeDaysInWeek(monday).size)
    }

    @Test
    fun `write days are Monday Wednesday Friday`() {
        assertTrue(WritingCadencePolicy.isShortWriteDay(monday))
        assertFalse(WritingCadencePolicy.isShortWriteDay(monday + 1))
        assertTrue(WritingCadencePolicy.isShortWriteDay(monday + 2))
        assertFalse(WritingCadencePolicy.isShortWriteDay(monday + 3))
        assertTrue(WritingCadencePolicy.isShortWriteDay(monday + 4))
        assertFalse(WritingCadencePolicy.isShortWriteDay(monday + 5))
        assertFalse(WritingCadencePolicy.isShortWriteDay(monday + 6))
    }

    @Test
    fun `cadence is deterministic and weekly periodic`() {
        (0..13).forEach { d ->
            assertEquals(
                WritingCadencePolicy.isShortWriteDay(monday + d),
                WritingCadencePolicy.isShortWriteDay(monday + d + 7)
            )
        }
    }

    @Test
    fun `short write is seven minutes`() {
        assertEquals(7, WritingCadencePolicy.SHORT_WRITE_MINUTES)
    }

    @Test
    fun `negative epoch days do not crash`() {
        WritingCadencePolicy.isShortWriteDay(-1L)
        WritingCadencePolicy.weekdayOf(-100L)
    }
}
