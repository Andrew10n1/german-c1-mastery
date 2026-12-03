package com.example.notification

/**
 * Decides whether today's learning reminder should be sent.
 *
 * Added 3 Dec 2026 (Instinct simulation lane, model-only evidence): no nudge after the learner
 * already studied today, and fewer nudges the longer the learner has been away. Pure function,
 * no stored state: everything comes from the last active day.
 */
object ReminderPolicy {
    /** Days of silence after which reminders stop entirely. */
    const val STOP_AFTER_IDLE_DAYS = 30

    fun shouldSend(todayEpochDay: Long, lastActiveEpochDay: Long): Boolean {
        val idle = (todayEpochDay - lastActiveEpochDay).coerceAtLeast(0L)
        return when {
            idle == 0L -> false
            idle <= 2L -> true
            idle <= 6L -> todayEpochDay % 2L == 0L
            idle < STOP_AFTER_IDLE_DAYS -> todayEpochDay % 7L == 0L
            else -> false
        }
    }

    /**
     * Evening light review (4 Dec 2026, Instinct; learning-lane matrix, model-only
     * +2-4% retention claim): a short recall top-up in the evening, sent ONLY on
     * days the learner was already active. No night nudge to inactive learners.
     */
    fun shouldSendEveningLightReview(todayEpochDay: Long, lastActiveEpochDay: Long): Boolean =
        todayEpochDay == lastActiveEpochDay

    /** Display value: a streak whose last active day is older than yesterday is already broken. */
    fun effectiveStreakDays(storedStreak: Int, todayEpochDay: Long, lastActiveEpochDay: Long): Int =
        if (lastActiveEpochDay >= todayEpochDay - 1L) storedStreak else 0
}
