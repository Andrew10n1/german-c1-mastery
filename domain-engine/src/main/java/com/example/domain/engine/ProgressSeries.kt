package com.example.domain.engine

import java.util.TimeZone

/**
 * Weekly progress series for the "Verlauf" section of Fortschritt (8 Dec 2026). Pure and deterministic.
 *
 * Three series, each from data the app really records:
 *  - [retention]: share of card reviews answered "not Again" (grade >= 2), from the FSRS review log.
 *  - [listening]: minutes of audio/video playback per week, from [ListeningTimeStore].
 *  - [level]: the learner's measured placement estimate (theta, "Schätzung"), from [LevelHistoryStore].
 *
 * Honesty rules: a week without enough data is a gap ([WeekPoint.value] == null), never a zero or an interpolation, and
 * a series under its minimum sample reports [State.NOT_ENOUGH] so the UI shows an empty state instead of a line.
 * Weeks are Monday-based in the given time zone. The last bucket is the current (still running) week.
 */
object ProgressSeries {
    const val DAY_MS = 86_400_000L
    const val DEFAULT_WEEKS = 12

    /** Recall reviews needed in a 30/90-day window before a retention share is shown. */
    const val MIN_WINDOW_RECALLS = 20
    /** Recall reviews needed in one week before that week gets a retention point. */
    const val MIN_WEEK_RECALLS = 5
    /** Weekly retention points needed before a line is drawn. */
    const val MIN_RETENTION_POINTS = 2
    /** Total listening minutes (and distinct days) needed before the bars are shown. */
    const val MIN_LISTENING_MINUTES = 5.0
    const val MIN_LISTENING_DAYS = 2
    /** Calibrated level measurements (in different weeks) needed before a line is drawn. */
    const val MIN_LEVEL_POINTS = 2

    enum class State { NO_DATA, NOT_ENOUGH, OK }

    /** [value] null = gap (no or too little data in that week). [sample] is the number of events behind it. */
    data class WeekPoint(val weekStartEpochDay: Long, val value: Double?, val sample: Int)

    data class Series(val state: State, val points: List<WeekPoint>, val noteDe: String)

    data class RetentionWindow(val days: Int, val recalls: Int, val recalled: Int) {
        val enough: Boolean get() = recalls >= MIN_WINDOW_RECALLS
        /** 0..1, or null under [MIN_WINDOW_RECALLS]. */
        val share: Double? get() = if (enough) recalled.toDouble() / recalls else null
    }

    data class Retention(val series: Series, val last30: RetentionWindow, val last90: RetentionWindow)

    data class DayAmount(val epochDay: Long, val seconds: Long)

    data class LevelMeasurement(
        val timeMs: Long,
        val theta: Double,
        val standardError: Double,
        val bandLabelDe: String,
        val calibrated: Boolean,
        /** Null in legacy records whose assessment mix was not captured. */
        val coverageKey: String? = null
    )

    /** Band label for a placement theta, using the placement's own cut points. */
    fun bandLabelFor(theta: Double): String = PlacementCat.Band.forTheta(theta).labelDe

    // ---------------------------------------------------------------- calendar helpers

    fun epochDay(timeMs: Long, tz: TimeZone): Long = Math.floorDiv(timeMs + tz.getOffset(timeMs), DAY_MS)

    /** Monday of the week containing [epochDay] (1970-01-01 was a Thursday; epoch day 4 is a Monday). */
    fun weekStart(epochDay: Long): Long = Math.floorDiv(epochDay + 3, 7L) * 7 - 3

    /** The [weeks] week starts ending with the week of [nowMs], oldest first. */
    fun weekStarts(nowMs: Long, tz: TimeZone, weeks: Int = DEFAULT_WEEKS): List<Long> {
        val last = weekStart(epochDay(nowMs, tz))
        return (weeks - 1 downTo 0).map { last - 7L * it }
    }

    // ---------------------------------------------------------------- retention

    /**
     * Recall share per week and over the last 30/90 days. A card's first logged review is learning, not recall, so it is not
     * counted (the log keeps only the newest entries, so for very old cards "first logged" can be a later review: the share
     * is therefore an estimate and the UI says so).
     */
    fun retention(reviews: List<FsrsPersonalizer.Review>, nowMs: Long, tz: TimeZone, weeks: Int = DEFAULT_WEEKS): Retention {
        val seen = HashSet<String>()
        val recalls = ArrayList<FsrsPersonalizer.Review>()
        for (r in reviews.sortedBy { it.timeMs }) {
            if (!seen.add(r.cardId)) recalls += r
        }
        val starts = weekStarts(nowMs, tz, weeks)
        val byWeek = recalls.groupBy { weekStart(epochDay(it.timeMs, tz)) }
        val points = starts.map { s ->
            val list = byWeek[s].orEmpty()
            val ok = list.count { it.grade >= 2 }
            WeekPoint(s, if (list.size >= MIN_WEEK_RECALLS) ok.toDouble() / list.size else null, list.size)
        }
        fun window(days: Int): RetentionWindow {
            val from = nowMs - days * DAY_MS
            val inWindow = recalls.filter { it.timeMs in from..nowMs }
            return RetentionWindow(days, inWindow.size, inWindow.count { it.grade >= 2 })
        }
        val filled = points.count { it.value != null }
        val state = when {
            recalls.isEmpty() -> State.NO_DATA
            filled >= MIN_RETENTION_POINTS -> State.OK
            else -> State.NOT_ENOUGH
        }
        val note = when (state) {
            State.NO_DATA -> "Noch keine Wiederholungen im Wiederholungs-Log."
            State.NOT_ENOUGH -> "Zu wenig Daten: Für einen Verlauf brauche ich mindestens $MIN_RETENTION_POINTS Wochen mit je $MIN_WEEK_RECALLS Wiederholungen. Bisher ${recalls.size} Wiederholungen."
            State.OK -> "Schätzung aus ${recalls.size} Wiederholungen. Die erste Wiederholung einer Karte zählt nicht als Erinnerung; Wochen unter $MIN_WEEK_RECALLS Wiederholungen bleiben leer."
        }
        return Retention(Series(state, points, note), window(30), window(90))
    }

    // ---------------------------------------------------------------- listening

    /**
     * Listening minutes per week. Weeks before the first recorded day are gaps (the counter did not exist yet), weeks after
     * it with no entry are real zeros. [WeekPoint.sample] is the number of seconds behind the week.
     */
    fun listening(days: List<DayAmount>, nowMs: Long, tz: TimeZone, weeks: Int = DEFAULT_WEEKS): Series {
        val positive = days.filter { it.seconds > 0 }
        if (positive.isEmpty()) {
            return Series(State.NO_DATA, emptyList(), "Noch keine Hörzeit aufgezeichnet. Gezählt wird ab jetzt, wenn Audio oder Video läuft.")
        }
        val starts = weekStarts(nowMs, tz, weeks)
        val firstWeek = weekStart(positive.minOf { it.epochDay })
        val secondsByWeek = positive.groupBy { weekStart(it.epochDay) }.mapValues { (_, v) -> v.sumOf { it.seconds } }
        val points = starts.map { s ->
            val sec = secondsByWeek[s] ?: 0L
            if (s < firstWeek) WeekPoint(s, null, 0) else WeekPoint(s, sec / 60.0, sec.toInt())
        }
        val totalMinutes = positive.sumOf { it.seconds } / 60.0
        val distinctDays = positive.map { it.epochDay }.toSet().size
        val enough = totalMinutes >= MIN_LISTENING_MINUTES && distinctDays >= MIN_LISTENING_DAYS
        return if (!enough) {
            Series(State.NOT_ENOUGH, points, "Zu wenig Daten: Erst ${totalMinutes.toInt()} Minuten an $distinctDays Tag(en) gezählt. Ab $MIN_LISTENING_DAYS Tagen und ${MIN_LISTENING_MINUTES.toInt()} Minuten zeige ich den Verlauf.")
        } else {
            Series(State.OK, points, "Gezählt wird die Zeit, in der Hörbuch, Podcast-Audio und Videos wirklich laufen, seit die Zählung existiert. Pausen zählen nicht.")
        }
    }

    // ---------------------------------------------------------------- level

    /**
     * Estimated level (theta, logit scale of the placement) per week: the last calibrated measurement of that week. Only
     * real measurements; no past points are invented, and weeks without a measurement are gaps.
     */
    fun level(measurements: List<LevelMeasurement>, nowMs: Long, tz: TimeZone, weeks: Int = DEFAULT_WEEKS): Series {
        val calibrated = measurements.filter { it.calibrated }.sortedBy { it.timeMs }
        val currentCoverage = calibrated.lastOrNull()?.coverageKey
        val usable = if (currentCoverage == null) emptyList() else calibrated.filter { it.coverageKey == currentCoverage }
        if (usable.isEmpty()) {
            return Series(State.NO_DATA, emptyList(), "Noch keine Einstufung mit erfasstem Aufgabenmix. Frühere Ergebnisse bleiben gespeichert, werden aber nicht als Trend verbunden.")
        }
        val starts = weekStarts(nowMs, tz, weeks)
        val byWeek = usable.groupBy { weekStart(epochDay(it.timeMs, tz)) }
        val points = starts.map { s -> WeekPoint(s, byWeek[s]?.last()?.theta, byWeek[s]?.size ?: 0) }
        val filled = points.count { it.value != null }
        return if (filled >= MIN_LEVEL_POINTS) {
            Series(State.OK, points, "Schätzung für vergleichbare Aufgaben. Kein Prüfungsergebnis; Wochen ohne vergleichbare Messung bleiben leer.")
        } else {
            Series(State.NOT_ENOUGH, points, "Für einen Verlauf braucht es mindestens $MIN_LEVEL_POINTS Einstufungen mit gleichem Aufgabenmix in verschiedenen Wochen. Bisher $filled.")
        }
    }
}
