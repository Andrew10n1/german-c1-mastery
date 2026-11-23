package com.example.domain.engine

import com.example.domain.model.C1SkillDomain
import com.example.domain.model.SkillEvidenceSnapshot

/**
 * Turns scored skill evidence (listening, reading, speaking, writing, ...) into a bounded
 * selection bonus per skill, so a weak or unmeasured Hören/Lesen/Sprechen/Schreiben steers the
 * daily plan alongside the pillar mastery. Pure function, no state.
 *
 * - Evidence shrinks toward "unknown" with few assessments (n / (n + 3)).
 * - A core skill with no scored evidence at all gets a small exploration bonus so it gets measured.
 * - Evidence older than a week adds a small staleness bonus.
 * - The total is capped below the mistake-repair weight (4 per open mistake) so acute repair still wins.
 */
object SkillGapPlanner {

    const val TARGET_SCORE = 72f
    const val MAX_BONUS = 6.0f
    const val UNMEASURED_BONUS = 2.5f
    private const val GAP_WEIGHT = 0.14f
    private const val STALE_MS = 7L * 24 * 3600 * 1000

    val CORE_SKILLS = setOf(
        C1SkillDomain.LISTENING, C1SkillDomain.READING, C1SkillDomain.SPEAKING, C1SkillDomain.WRITING
    )

    data class Gap(val skill: C1SkillDomain, val bonus: Float, val averageScore: Int?, val assessmentCount: Int)

    fun gaps(evidence: List<SkillEvidenceSnapshot>, nowMs: Long): List<Gap> {
        val bySkill = evidence.associateBy { it.skill }
        return C1SkillDomain.entries.mapNotNull { skill ->
            val e = bySkill[skill]
            val n = e?.assessmentCount ?: 0
            val avg = e?.averageScorePercent
            val bonus = when {
                avg == null || n == 0 ->
                    if (skill in CORE_SKILLS) UNMEASURED_BONUS else 0f
                else -> {
                    val confidence = n / (n + 3f)
                    val gap = (TARGET_SCORE - avg).coerceAtLeast(0f)
                    val trend = if ((e.recentChangePoints ?: 0) < -5) 1f else 0f
                    val stale = if (e.lastObservedAt != null && nowMs - e.lastObservedAt > STALE_MS) 1f else 0f
                    gap * GAP_WEIGHT * confidence + trend + stale
                }
            }.coerceIn(0f, MAX_BONUS)
            if (bonus > 0f) Gap(skill, bonus, avg, n) else null
        }.sortedByDescending { it.bonus }
    }

    fun bonuses(evidence: List<SkillEvidenceSnapshot>, nowMs: Long): Map<C1SkillDomain, Float> =
        gaps(evidence, nowMs).associate { it.skill to it.bonus }
}
