package com.example.domain.engine

import com.example.data.local.LearningObservationEntity
import java.util.Calendar
import java.util.Date

/**
 * Pure week-bucketing + evidence-sufficiency rule for the progress trend card
 * (extracted from the Composable so the UI renders state, not business logic).
 * Monday-first, Calendar arithmetic keeps DST weeks correct; timestamps are
 * compared in millis.
 */
object ProficiencyTrendEngine {
    data class WeekPoint(val label: String, val average: Int?)
    data class Trend(val weeks: List<WeekPoint>, val evaluatedWeeks: Int, val hasEnoughEvidence: Boolean) {
        /** Latest week with real scored evidence; null when there is none. */
        val latest: WeekPoint? get() = weeks.lastOrNull { it.average != null }
    }

    private const val DAY_MS = 86_400_000L

    private fun zeroedLocalCalendar(): Calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    /**
     * @param labelForStart formats a week's start instant into a UI label.
     * @param nowMillis injectable for deterministic tests.
     */
    fun buildTrend(
        observations: List<LearningObservationEntity>,
        labelForStart: (Long) -> String,
        nowMillis: Long = System.currentTimeMillis(),
    ): Trend {
        val currentWeekStart = zeroedLocalCalendar().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -((get(Calendar.DAY_OF_WEEK) + 5) % 7))
        }
        val weeks = (7 downTo 0).map { back ->
            val startCal = (currentWeekStart.clone() as Calendar).apply {
                add(Calendar.WEEK_OF_YEAR, -back)
            }
            val startMs = startCal.timeInMillis
            val endExclusive = ((startCal.clone() as Calendar).apply {
                add(Calendar.WEEK_OF_YEAR, 1)
            }).timeInMillis
            val scores = observations.filter { obs ->
                obs.isValid && obs.scorePercent != null &&
                    obs.createdAt >= startMs && obs.createdAt < endExclusive
            }.mapNotNull { it.scorePercent }
            WeekPoint(
                label = labelForStart(startMs),
                average = scores.takeIf { it.isNotEmpty() }?.average()?.toInt()
            )
        }
        val evaluated = weeks.count { it.average != null }
        return Trend(weeks, evaluated, hasEnoughEvidence = evaluated >= 2)
    }
}
