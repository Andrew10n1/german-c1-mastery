package com.example.domain.engine

/**
 * Writing redesign (owner-approved, 4 Dec 2026, Instinct; learning-lane chunk 28):
 * the single weekly long write becomes 2-3 SHORT timed writes per week with
 * immediate AI feedback each and a same-session rewrite of failed sentences
 * (rewrite re-check defaults to the free local heuristic, see
 * DiagnosticController.submitWritingRevision).
 *
 * Cadence: Monday, Wednesday, Friday - three evenly spread write days.
 */
object WritingCadencePolicy {

    const val SHORT_WRITE_MINUTES = 7

    /** Weekday as Monday=0..Sunday=6 for a proleptic epoch day (1970-01-01 was a Thursday). */
    fun weekdayOf(epochDay: Long): Int = Math.floorMod(epochDay + 3, 7).toInt()

    fun isShortWriteDay(epochDay: Long): Boolean = weekdayOf(epochDay) in setOf(0, 2, 4)

    /** Short-write days within the 7 days starting at epochDay (inclusive), for tests/UI copy. */
    fun writeDaysInWeek(startEpochDay: Long): List<Long> =
        (0..6).map { startEpochDay + it }.filter { isShortWriteDay(it) }
}
