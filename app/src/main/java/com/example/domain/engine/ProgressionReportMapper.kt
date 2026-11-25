package com.example.domain.engine

import com.example.data.local.ErrorPatternEntity
import com.example.data.local.LearningObservationEntity
import com.example.domain.model.C1SkillDomain

/**
 * Bridges persisted learning data into [ProgressionReportEngine.Inputs].
 * Pure mapping — no Android, no clocks; [nowMs] comes from the caller.
 */
object ProgressionReportMapper {

    private val taskTypeToSkill = mapOf(
        "DELAYED_RECALL" to C1SkillDomain.RETENTION,
        "MEDIATION" to C1SkillDomain.TRANSFER,
        "SPEAKING_TRANSFER" to C1SkillDomain.TRANSFER,
        "DELAYED_TRANSFER" to C1SkillDomain.TRANSFER,
        "SPEAKING" to C1SkillDomain.SPEAKING,
        "WRITING" to C1SkillDomain.WRITING,
        "LISTENING" to C1SkillDomain.LISTENING,
        "READING" to C1SkillDomain.READING,
        "QUIZ" to C1SkillDomain.GRAMMAR,
        "PRECISION" to C1SkillDomain.GRAMMAR,
        "GRAMMAR" to C1SkillDomain.GRAMMAR,
        "VOCABULARY" to C1SkillDomain.VOCABULARY,
        "PRAGMATICS" to C1SkillDomain.PRAGMATICS,
    )

    fun skillFor(taskType: String, explicitSkillId: String?): C1SkillDomain? {
        C1SkillDomain.fromId(explicitSkillId)?.let { return it }
        C1SkillDomain.entries.firstOrNull { it.name.equals(explicitSkillId, ignoreCase = true) }
            ?.let { return it }
        return taskTypeToSkill[taskType.uppercase()]
    }

    /** All error archetypes are grammar/register-level production faults. */
    private val archetypeDefaultSkill = C1SkillDomain.GRAMMAR

    fun toEngineInputs(
        observations: List<LearningObservationEntity>,
        errorPatterns: List<ErrorPatternEntity>,
        nowMs: Long,
        windowWeeks: Int = ProgressionReportEngine.DEFAULT_WINDOW_WEEKS,
    ): ProgressionReportEngine.Inputs {
        val scored = observations.mapNotNull { obs ->
            val score = obs.scorePercent ?: return@mapNotNull null
            if (!obs.isValid) return@mapNotNull null
            val skill = skillFor(obs.taskType, obs.skillId) ?: return@mapNotNull null
            ProgressionReportEngine.Inputs.ScoredObservation(
                skill = skill,
                scorePercent = score,
                confidence = obs.confidence.coerceIn(0f, 1f),
                createdAtMs = obs.createdAt,
            )
        }
        // Error-pattern remediation: the table holds aggregates, not events, so the
        // remediationCount is spread evenly across recent weeks ending at
        // lastTriggeredAt — an honest, documented approximation.
        val halfWeekMs = (7L * 24 * 60 * 60 * 1000) / 2
        val remediationEvents = errorPatterns.flatMap { pattern ->
            val count = pattern.remediationCount
            if (count <= 0) {
                emptyList()
            } else {
                (1..count).map { index ->
                    ProgressionReportEngine.Inputs.TimedEvent(
                        atMs = pattern.lastTriggeredAt - (count - index) * halfWeekMs,
                        skill = archetypeDefaultSkill,
                    )
                }
            }
        }
        return ProgressionReportEngine.Inputs(
            observations = scored,
            remediationEvents = remediationEvents,
            srsReviews = emptyList(),
            nowMs = nowMs,
            windowWeeks = windowWeeks,
        )
    }
}
