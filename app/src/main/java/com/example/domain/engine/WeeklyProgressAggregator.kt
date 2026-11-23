package com.example.domain.engine

import kotlin.math.roundToInt

/**
 * Weekly progress report aggregation (doc 1 §9 P2): measures ACTUAL
 * performance, not activity. Only valid, scored observations count; a week
 * with no evidence for a skill says so instead of reporting a fake zero;
 * deltas compare against the previous week's average, never against an
 * invented baseline.
 */
data class PerformanceObservation(
    val taskType: String,
    val skillId: String?,
    val scorePercent: Int?,
    val isValid: Boolean,
    val confidence: Float,
)

data class SkillWeekSummary(
    val skillId: String,
    val assessmentCount: Int,
    val averageScorePercent: Int,
    /** Previous week's average; null when that week had no evidence. */
    val previousAveragePercent: Int?,
    /** Point change vs the previous week; null without a previous baseline. */
    val deltaPoints: Int?,
)

data class WeeklyProgressReport(
    val skills: List<SkillWeekSummary>,
    val totalValidAssessments: Int,
    /** Delayed and weekly transfer demonstrations this week (real retention evidence). */
    val transferDemonstrations: Int,
    /** Skills with no valid scored evidence this week - named, not zero-filled. */
    val skillsWithoutEvidence: List<String>,
    val noteDe: String,
)

class WeeklyProgressAggregator {

    fun aggregate(
        currentWeek: List<PerformanceObservation>,
        previousWeek: List<PerformanceObservation>,
        allSkillIds: List<String>,
    ): WeeklyProgressReport {
        val scored = currentWeek.filter { it.isValid && it.scorePercent != null }
        val previousScored = previousWeek.filter { it.isValid && it.scorePercent != null }
        val previousAverage = previousScored
            .mapNotNull { it.skillId }
            .toSet()
            .associateWith { skill ->
                previousScored.filter { it.skillId == skill }
                    .map { requireNotNull(it.scorePercent) }.average().roundToInt()
            }
        val bySkill = scored.groupBy { it.skillId ?: "UNASSIGNED" }
        val summaries = bySkill.entries
            .sortedByDescending { it.value.size }
            .map { (skill, observations) ->
                val average = observations
                    .map { requireNotNull(it.scorePercent) }.average().roundToInt()
                val previous = previousAverage[skill]
                SkillWeekSummary(
                    skillId = skill,
                    assessmentCount = observations.size,
                    averageScorePercent = average,
                    previousAveragePercent = previous,
                    deltaPoints = previous?.let { average - it },
                )
            }
        val withoutEvidence = allSkillIds.filter { skill -> bySkill.keys.none { it.equals(skill, true) } }
        val transfers = scored.count {
            it.taskType.equals("DELAYED_TRANSFER", true) || it.taskType.equals("WEEKLY_TRANSFER", true)
        }
        return WeeklyProgressReport(
            skills = summaries,
            totalValidAssessments = scored.size,
            transferDemonstrations = transfers,
            skillsWithoutEvidence = withoutEvidence,
            noteDe = if (scored.isEmpty()) {
                "Diese Woche liegen keine bewerteten Leistungen vor; der Bericht erfindet keine."
            } else {
                "Nur gültig bewertete Leistungen zählen; Übungszeit ohne Bewertung erscheint nicht als Fortschritt."
            },
        )
    }
}
