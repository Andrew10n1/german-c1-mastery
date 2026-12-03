package com.example.simlab

import com.example.notification.NotificationPreferences
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.exp

/**
 * Uses the REAL NotificationPreferences scheduling code to decide the hour a reminder is delivered, then a MODELLED
 * assumption (registry: reminder.*) converts "delivered while the learner is awake" into a higher chance to study.
 * Effect sizes are assumptions (sim lane prior: reminder fatigue 0.4 to 2.5, no human data).
 */
object Reminders {
    const val BASE_LIFT = 0.10
    const val FATIGUE_PER_DAY = 0.02

    /** Hour of day (0..23, UTC) at which the real scheduler would fire, from a midnight-UTC "now". */
    fun deliveryHour(prefs: NotificationPreferences): Int {
        val saved = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        try {
            val now = Calendar.getInstance().apply { timeInMillis = 1_800_000_000_000L; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
            val fire = now + prefs.calculateInitialDelayMillis(now)
            return Calendar.getInstance().apply { timeInMillis = fire }.get(Calendar.HOUR_OF_DAY)
        } finally { TimeZone.setDefault(saved) }
    }

    fun attendanceLift(prefs: NotificationPreferences?, p: LearnerProfile, day: Int): Double {
        if (prefs == null || !prefs.remindersEnabled) return 0.0
        val h = deliveryHour(prefs) + prefs.reminderMinute / 60.0
        val awake = h >= p.wakeHour && h <= p.sleepHour.coerceAtMost(23.9)
        if (!awake) return 0.0
        // Better when delivered shortly before the evening free time; flat otherwise. Fatigue grows with days of reminders.
        val fatigue = exp(-FATIGUE_PER_DAY * day)
        return BASE_LIFT * fatigue
    }
}
