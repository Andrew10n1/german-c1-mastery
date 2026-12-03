package com.example

import com.example.notification.ReminderPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderPolicyTest {
    private val today = 20_000L // even epoch day

    @Test
    fun `no reminder after studying today`() {
        assertFalse(ReminderPolicy.shouldSend(today, today))
    }

    @Test
    fun `daily reminder for one or two idle days`() {
        assertTrue(ReminderPolicy.shouldSend(today, today - 1))
        assertTrue(ReminderPolicy.shouldSend(today + 1, today - 1))
    }

    @Test
    fun `every second day for three to six idle days`() {
        assertTrue(ReminderPolicy.shouldSend(today, today - 4)) // even day
        assertFalse(ReminderPolicy.shouldSend(today + 1, today - 3)) // odd day
    }

    @Test
    fun `weekly then stop for long absence`() {
        val weeklyDay = (today / 7L + 1L) * 7L
        assertTrue(ReminderPolicy.shouldSend(weeklyDay, weeklyDay - 10))
        assertFalse(ReminderPolicy.shouldSend(weeklyDay + 1, weeklyDay - 9))
        assertFalse(ReminderPolicy.shouldSend(weeklyDay, weeklyDay - ReminderPolicy.STOP_AFTER_IDLE_DAYS))
    }

    @Test
    fun `broken streak shows zero`() {
        assertEquals(5, ReminderPolicy.effectiveStreakDays(5, today, today))
        assertEquals(5, ReminderPolicy.effectiveStreakDays(5, today, today - 1))
        assertEquals(0, ReminderPolicy.effectiveStreakDays(5, today, today - 2))
    }
}
