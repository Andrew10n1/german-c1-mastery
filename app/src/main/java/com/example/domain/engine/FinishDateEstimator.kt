package com.example.domain.engine

import com.example.domain.model.PrioritizedRepoUnit

/**
 * Finish-date estimate (feature review #14, later item 1).
 *
 * Predicts when the current curriculum units will be COMPLETED from observed
 * pace. It never promises a CEFR/C1 level by a date — MASTER-SPEC forbids
 * invented proficiency percentages and fake C1 scores. A missing or irregular
 * history is reported honestly as [InsufficientData].
 *
 * Pure: takes already-exposed dated evidence, injectable `nowMillis` for tests.
 */
sealed interface FinishDateEstimate {
    data object InsufficientData : FinishDateEstimate
    data class Estimated(
        val remainingSteps: Int,
        val completedSteps: Int,
        val observedStepsPerActiveDay: Float,
        val observedActiveDays: Int,
        val estimatedDaysRemaining: Int,
        val targetEpochDay: Long,
        val basisDe: String
    ) : FinishDateEstimate
}

object FinishDateEstimator {

    private const val WINDOW_DAYS = 28L
    private const val MIN_ACTIVE_DAYS = 2
    private const val MAX_HORIZON_DAYS = 365
    private const val DAY_MS = 86_400_000L

    fun estimate(
        units: List<PrioritizedRepoUnit>,
        activeEpochDays: List<Long>,
        nowMillis: Long,
        stepsPerUnit: Int = 4
    ): FinishDateEstimate {
        if (units.isEmpty() || stepsPerUnit <= 0) return FinishDateEstimate.InsufficientData

        val completed = units.sumOf { it.completedStepsCount.coerceIn(0, stepsPerUnit) }
        val total = units.size * stepsPerUnit
        val remaining = total - completed
        if (remaining <= 0) return FinishDateEstimate.InsufficientData

        val todayEpochDay = nowMillis / DAY_MS
        val windowStart = todayEpochDay - WINDOW_DAYS
        val activeDays = activeEpochDays.filter { it in (windowStart + 1)..todayEpochDay }.distinct()
        if (activeDays.size < MIN_ACTIVE_DAYS) return FinishDateEstimate.InsufficientData

        // Each repo unit stores only one lastPracticedAt timestamp, so exact
        // per-step dates cannot be reconstructed. We state the rate as
        // "completed steps per active day", never as a dated step history.
        val rate = completed.toFloat() / activeDays.size
        if (rate <= 0f) return FinishDateEstimate.InsufficientData

        val days = kotlin.math.ceil(remaining / rate).toInt().coerceAtLeast(1)
        if (days > MAX_HORIZON_DAYS) return FinishDateEstimate.InsufficientData

        return FinishDateEstimate.Estimated(
            remainingSteps = remaining,
            completedSteps = completed,
            observedStepsPerActiveDay = rate,
            observedActiveDays = activeDays.size,
            estimatedDaysRemaining = days,
            targetEpochDay = todayEpochDay + days,
            basisDe = "Geschätzt aus $completed erledigten Schritten an ${activeDays.size} aktiven Tagen der letzten $WINDOW_DAYS Tage. " +
                "Eine Tempo-Schätzung für den Abschluss – keine Aussage über dein Sprachniveau oder eine Prüfung."
        )
    }

    /** Calendar label for a target epoch day, API-24-safe (no java.time). */
    fun formatTarget(epochDay: Long): String {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = epochDay * DAY_MS }
        return java.text.SimpleDateFormat("d. MMMM yyyy", java.util.Locale.GERMAN).format(cal.time)
    }
}
