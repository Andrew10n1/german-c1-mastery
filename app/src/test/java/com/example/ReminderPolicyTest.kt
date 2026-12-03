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
    fun `evening light review only on active days`() {
        assertTrue(ReminderPolicy.shouldSendEveningLightReview(today, today))
        assertFalse(ReminderPolicy.shouldSendEveningLightReview(today, today - 1))
        assertFalse(ReminderPolicy.shouldSendEveningLightReview(today, today - 7))
    }

    @Test
    fun `evening light review never fires for future-dated activity`() {
        assertFalse(ReminderPolicy.shouldSendEveningLightReview(today, today + 1))
    }

    @Test
    fun `evening hour moves earlier out of quiet hours`() {
        // Quiet hours 20:00-07:00 with a 21:00 evening wish: the top-up slides
        // back to 19:00 instead of crossing into quiet time or the next morning.
        val prefs = com.example.notification.NotificationPreferences(
            quietHoursStartHour = 20,
            quietHoursEndHour = 7,
            eveningLightReviewHour = 21
        )
        val now = java.util.Calendar.getInstance().apply {
            set(2026, 11, 4, 12, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        val fireAt = now + prefs.calculateEveningInitialDelayMillis(now)
        val fireHour = java.util.Calendar.getInstance().apply { timeInMillis = fireAt }
            .get(java.util.Calendar.HOUR_OF_DAY)
        assertEquals(19, fireHour)
    }

    @Test
    fun `evening delay targets same day when hour still ahead`() {
        val prefs = com.example.notification.NotificationPreferences(eveningLightReviewHour = 21)
        val now = java.util.Calendar.getInstance().apply {
            set(2026, 11, 4, 18, 30, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        val fireAt = now + prefs.calculateEveningInitialDelayMillis(now)
        val fireCal = java.util.Calendar.getInstance().apply { timeInMillis = fireAt }
        assertEquals(21, fireCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(4, fireCal.get(java.util.Calendar.DAY_OF_MONTH))
    }

    @Test
    fun `broken streak shows zero`() {
        assertEquals(5, ReminderPolicy.effectiveStreakDays(5, today, today))
        assertEquals(5, ReminderPolicy.effectiveStreakDays(5, today, today - 1))
        assertEquals(0, ReminderPolicy.effectiveStreakDays(5, today, today - 2))
    }
}
