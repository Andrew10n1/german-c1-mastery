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
 * - Evidence older than a week adds a small staleness bonus — bounded maintenance review.
 * - A demonstrated weakness (below target, or declining fast) always outranks the maintenance
 *   review of a strong but neglected skill: strong skills get bounded review space
 *   (STRONG_STALE_CAP) and can never repeatedly displace a weakness (WEAKNESS_PRIORITY).
 * - The total is capped below the mistake-repair weight (4 per open mistake) so acute repair still wins.
 */
object SkillGapPlanner {

    const val TARGET_SCORE = 72f
    const val MAX_BONUS = 6.0f
    const val UNMEASURED_BONUS = 2.5f

    /** Ceiling for maintenance review of a strong (at/above target, not declining) skill. */
    const val STRONG_STALE_CAP = 1.0f

    /** Floor for a demonstrated weakness so it always outranks strong-skill maintenance. */
    const val WEAKNESS_PRIORITY = 1.25f

    /**
     * Outcome-learned gap weight: [GapWeightLearner.learn] fits the realized-score-gain per
     * mastery-gap point from the evidence itself and falls back to 0.14 when there is not
     * enough signal. Set once per plan build via [setLearnedGapWeight].
     */
    @Volatile
    private var learnedGapWeight: Float = GapWeightLearner.DEFAULT_GAP_WEIGHT

    fun setLearnedGapWeight(evidence: List<SkillEvidenceSnapshot>) {
        learnedGapWeight = GapWeightLearner.learn(evidence)
    }

    fun currentGapWeight(): Float = learnedGapWeight

    private const val STALE_MS = 7L * 24 * 3600 * 1000

    val CORE_SKILLS = setOf(
        C1SkillDomain.LISTENING, C1SkillDomain.READING, C1SkillDomain.SPEAKING, C1SkillDomain.WRITING
    )

    data class Gap(val skill: C1SkillDomain, val bonus: Float, val averageScore: Int?, val assessmentCount: Int)

    /** Standard error (score points) above which a measured skill still earns a small "measure it" bonus. */
    const val UNCERTAIN_SE = 10.0
    const val UNCERTAIN_BONUS = 0.5f

    /**
     * [abilities] (12 Dec 2026, [SkillAbilityEstimator]): when a skill has an estimate, its precision-weighted mean
     * replaces the plain average, and the weight of the gap is the probability that the skill really is below
     * target instead of the count-only shrinkage n / (n + 3). A skill whose estimate is still wide gets a small
     * bonus so the plan measures it.
     */
    fun gaps(
        evidence: List<SkillEvidenceSnapshot>,
        nowMs: Long,
        abilities: Map<C1SkillDomain, SkillAbility> = emptyMap()
    ): List<Gap> {
        val bySkill = evidence.associateBy { it.skill }
        return C1SkillDomain.entries.mapNotNull { skill ->
            val e = bySkill[skill]
            val n = e?.assessmentCount ?: 0
            val avg = e?.averageScorePercent
            val bonus = when {
                avg == null || n == 0 ->
                    if (skill in CORE_SKILLS) UNMEASURED_BONUS else 0f
                else -> {
                    val ability = abilities[skill]
                    val level = ability?.mean?.toFloat() ?: avg.toFloat()
                    val confidence = ability?.probabilityBelow(TARGET_SCORE.toDouble())?.toFloat() ?: (n / (n + 3f))
                    val gap = (TARGET_SCORE - level).coerceAtLeast(0f)
                    val declining = (e.recentChangePoints ?: 0) < -5
                    val trend = if (declining) 1f else 0f
                    val lastObserved = e.lastObservedAt
                    val stale = if (lastObserved != null && nowMs - lastObserved > STALE_MS) 1f else 0f
                    val uncertain = if (ability != null && ability.standardError > UNCERTAIN_SE) UNCERTAIN_BONUS else 0f
                    val raw = gap * learnedGapWeight * confidence + trend + stale + uncertain
                    if (level >= TARGET_SCORE && !declining) {
                        // Strong, stable skill: bounded maintenance review space only.
                        raw.coerceIn(0f, STRONG_STALE_CAP)
                    } else {
                        // Demonstrated weakness: always above strong-skill maintenance review.
                        maxOf(raw, WEAKNESS_PRIORITY).coerceAtMost(MAX_BONUS)
                    }
                }
            }.coerceIn(0f, MAX_BONUS)
            if (bonus > 0f) Gap(skill, bonus, avg, n) else null
        }.sortedByDescending { it.bonus }
    }

    fun bonuses(
        evidence: List<SkillEvidenceSnapshot>,
        nowMs: Long,
        abilities: Map<C1SkillDomain, SkillAbility> = emptyMap()
    ): Map<C1SkillDomain, Float> = gaps(evidence, nowMs, abilities).associate { it.skill to it.bonus }
}
