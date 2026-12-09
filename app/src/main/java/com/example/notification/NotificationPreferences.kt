package com.example.notification

import java.util.Calendar

data class NotificationPreferences(
    val remindersEnabled: Boolean = false,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
    val quietHoursStartHour: Int = 22,
    val quietHoursEndHour: Int = 7
) {
    /**
     * Checks if a given hour (0..23) falls inside quiet hours.
     * E.g. start=22, end=7 means hours >= 22 or < 7 are quiet.
     */
    fun isQuietHour(hour: Int): Boolean {
        return if (quietHoursStartHour > quietHoursEndHour) {
            hour >= quietHoursStartHour || hour < quietHoursEndHour
        } else {
            hour in quietHoursStartHour until quietHoursEndHour
        }
    }

    /**
     * Calculates delay in milliseconds until the next scheduled reminder time
     * that does not fall into quiet hours. The worker also checks [isQuietHour]
     * at execution time; this advances the *scheduled* time so a reminder whose
     * configured hour is inside quiet hours is moved to the first allowed hour
     * instead of being silently suppressed that day.
     */
    fun calculateInitialDelayMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.MINUTE, reminderMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // Start at the configured hour; if it is quiet, move forward to the first allowed hour.
        var hour = reminderHour.coerceIn(0, 23)
        var attempts = 0
        while (isQuietHour(hour) && attempts < 24) {
            hour = (hour + 1) % 24
            attempts++
        }
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        if (calendar.timeInMillis <= nowMillis) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        return (calendar.timeInMillis - nowMillis).coerceAtLeast(0L)
    }
}
