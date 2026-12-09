package com.example.domain.engine

/**
 * What a streak day is and when a streak survives (8 Dec 2026). Pure: epoch days in, status out, no clock,
 * no storage. The streak is derived from the days that really have recorded activity, so it needs no stored
 * "grace used" flag and cannot drift from the activity table.
 *
 * Rules (shown to the learner in [rulesDe]):
 * - A day counts when at least one answer or minute of practice was recorded that day (the same test the
 *   daily-activity table uses). Opening the app does not count.
 * - One missed day is forgiven (a "Pausentag"), but at most one in any seven consecutive days. The forgiven
 *   day itself is not counted as a learning day.
 * - Two missed days in a row end the streak.
 * - Today is never a miss: until you have practised, the streak stands and the line says "heute noch offen".
 */
object StreakPolicy {

    /** Two forgiven days must lie at least this many days apart (so never two inside one week). */
    const val GRACE_WINDOW_DAYS = 7

    enum class State {
        /** Practised today. */
        COUNTED_TODAY,
        /** Not practised yet today; yesterday counted. */
        OPEN_TODAY,
        /** Not practised today and yesterday was missed but forgiven: today has to count. */
        OPEN_AFTER_PAUSE,
        /** No running streak. */
        NONE
    }

    data class Status(
        /** Learning days in the running streak (forgiven pause days are not counted). */
        val days: Int,
        val state: State,
        /** Forgiven pause days inside the running streak. */
        val pauseDays: Int,
        /** First learning day of the running streak, or null with no streak. */
        val startEpochDay: Long?
    ) {
        val practisedToday: Boolean get() = state == State.COUNTED_TODAY
    }

    val rulesDe: String =
        "Ein Tag zählt, sobald du mindestens eine Aufgabe oder eine Minute geübt hast. " +
            "Ein verpasster Tag wird verziehen, aber nur einer pro Woche. " +
            "Zwei Tage in Folge ohne Üben beenden die Serie."

    fun evaluate(activeEpochDays: Set<Long>, today: Long): Status {
        val practisedToday = today in activeEpochDays
        // Today without practice is open, not missed: the walk starts at yesterday.
        var day = if (practisedToday) today else today - 1
        var days = 0
        var pauses = 0
        var lastPause: Long? = null
        var start: Long? = null
        var trailingPause = false
        while (true) {
            if (day in activeEpochDays) {
                days++
                start = day
                day--
                continue
            }
            // A gap day. Forgive it only when the day before it was practised, no other forgiven day lies
            // inside the same week, and it either bridges two learning days or is yesterday (today is open).
            val isYesterdayOpen = !practisedToday && day == today - 1
            val bridges = days > 0 || isYesterdayOpen
            val windowFree = lastPause?.let { it - day >= GRACE_WINDOW_DAYS } ?: true
            if (bridges && windowFree && (day - 1) in activeEpochDays) {
                if (isYesterdayOpen) trailingPause = true
                pauses++
                lastPause = day
                day--
                continue
            }
            break
        }
        if (days == 0) return Status(0, State.NONE, 0, null)
        val state = when {
            practisedToday -> State.COUNTED_TODAY
            trailingPause -> State.OPEN_AFTER_PAUSE
            else -> State.OPEN_TODAY
        }
        return Status(days, state, pauses, start)
    }

    /** One honest line for the cover; null when there is no streak (never a zero). */
    fun lineDe(status: Status): String? {
        if (status.days <= 0) return null
        val base = if (status.days == 1) "1 Tag in Folge" else "${status.days} Tage in Folge"
        return when (status.state) {
            State.COUNTED_TODAY -> "$base · heute gezählt"
            State.OPEN_TODAY -> "$base · heute noch offen"
            State.OPEN_AFTER_PAUSE -> "$base · 1 Pausentag verziehen, heute zählt"
            State.NONE -> null
        }
    }
}
