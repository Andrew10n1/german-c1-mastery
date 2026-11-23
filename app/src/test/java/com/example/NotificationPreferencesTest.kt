package com.example

import com.example.notification.NotificationPreferences
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPreferencesTest {

    @Test
    fun `quiet hours overnight correctly identifies quiet periods`() {
        val prefs = NotificationPreferences(
            quietHoursStartHour = 22,
            quietHoursEndHour = 7
        )

        // Inside quiet hours (22:00 to 07:00)
        assertTrue(prefs.isQuietHour(22))
        assertTrue(prefs.isQuietHour(23))
        assertTrue(prefs.isQuietHour(0))
        assertTrue(prefs.isQuietHour(4))
        assertTrue(prefs.isQuietHour(6))

        // Outside quiet hours (07:00 to 21:59)
        assertFalse(prefs.isQuietHour(7))
        assertFalse(prefs.isQuietHour(12))
        assertFalse(prefs.isQuietHour(19))
        assertFalse(prefs.isQuietHour(21))
    }

    @Test
    fun `quiet hours within same day correctly identifies quiet periods`() {
        val prefs = NotificationPreferences(
            quietHoursStartHour = 13,
            quietHoursEndHour = 15
        )

        assertTrue(prefs.isQuietHour(13))
        assertTrue(prefs.isQuietHour(14))
        assertFalse(prefs.isQuietHour(12))
        assertFalse(prefs.isQuietHour(15))
        assertFalse(prefs.isQuietHour(20))
    }

    @Test
    fun `calculateInitialDelayMillis never returns negative`() {
        val prefs = NotificationPreferences(
            reminderHour = 18,
            reminderMinute = 0
        )
        val delay = prefs.calculateInitialDelayMillis(System.currentTimeMillis())
        assertTrue("Initial delay must be non-negative", delay >= 0L)
    }
}
