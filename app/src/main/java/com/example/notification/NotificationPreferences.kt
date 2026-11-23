package com.example.notification

import java.util.Calendar

data class NotificationPreferences(
    val remindersEnabled: Boolean = true,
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
     * that does not fall into quiet hours.
     */
    fun calculateInitialDelayMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, reminderHour)
            set(Calendar.MINUTE, reminderMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (calendar.timeInMillis <= nowMillis) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        return (calendar.timeInMillis - nowMillis).coerceAtLeast(0L)
    }
}
