package com.example.domain.engine

import com.example.domain.model.C1SkillDomain

/**
 * The learner's own stated focus (owner decision 12 Dec 2026): his real struggles are speaking fluently and naturally and
 * understanding fast, informal speech. Until the measured estimates for those skills clearly reach the target, the daily
 * plan leans about 80/20 toward them: the focus skills lead the primary-skill choice (alternating day by day) and get
 * the fluency phase budget ([DailySessionPlanner.FLUENCY_BUDGET]). Due reviews stay inside the other 20 %.
 *
 * Adaptive release: a focus skill drops out once its estimate is precise ([RELEASE_MAX_SE]) and unlikely to be below
 * [TARGET] ([RELEASE_P_BELOW]); then the plan rebalances by measured need alone. Pure, no I/O.
 */
object LearnerFocus {
    val STATED: Set<C1SkillDomain> = setOf(C1SkillDomain.SPEAKING, C1SkillDomain.LISTENING)
    const val TARGET = 72.0
    const val RELEASE_P_BELOW = 0.25
    const val RELEASE_MAX_SE = 10.0
    /** Gap bonuses in [SkillGapPlanner] units (weakness = bonus / 4): the day's lead skill and the other focus skill. */
    const val LEAD_BONUS = 3.6f
    const val FOLLOW_BONUS = 3.2f

    /** Focus skills still below target (or not yet measured precisely enough to say otherwise). */
    fun active(abilities: Map<C1SkillDomain, SkillAbility>, stated: Set<C1SkillDomain> = STATED): Set<C1SkillDomain> =
        stated.filterNot { skill ->
            val a = abilities[skill] ?: return@filterNot false
            a.standardError <= RELEASE_MAX_SE && a.probabilityBelow(TARGET) < RELEASE_P_BELOW
        }.toSet()

    /** Bonuses for the active focus skills; the lead alternates by day so both skills get full days. */
    fun bonuses(active: Set<C1SkillDomain>, epochDay: Long): Map<C1SkillDomain, Float> {
        if (active.isEmpty()) return emptyMap()
        val ordered = active.sortedBy { it.ordinal }
        val lead = ordered[Math.floorMod(epochDay, ordered.size.toLong()).toInt()]
        return ordered.associateWith { if (it == lead) LEAD_BONUS else FOLLOW_BONUS }
    }

    /** Merges focus bonuses into measured gap bonuses (the larger wins per skill). */
    fun merge(gaps: Map<C1SkillDomain, Float>, focus: Map<C1SkillDomain, Float>): Map<C1SkillDomain, Float> =
        (gaps.keys + focus.keys).associateWith { maxOf(gaps[it] ?: 0f, focus[it] ?: 0f) }
}
