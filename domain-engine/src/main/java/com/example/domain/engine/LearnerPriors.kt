package com.example.domain.engine

import com.example.domain.model.C1SkillDomain

/**
 * Starting estimates from the learner's own earlier diagnosis (owner handover, 12 Dec 2026). High: sentence structure
 * and verb position, adjective endings, noun capitalisation (GRAMMAR, WRITING), natural collocations (COLLOCATIONS),
 * spontaneous natural speaking (SPEAKING). Medium: register (PRAGMATICS), translating from English (TRANSFER).
 *
 * They are priors, not measurements: [priorMean] replaces the neutral 60 in [SkillAbilityEstimator] with the same small
 * weight, so real answers outweigh it after a few results; [bonuses] only steer skills that have NO evidence yet and are
 * below the stated-focus bonuses of [LearnerFocus], so speaking and fast listening still lead. Pure, no I/O.
 */
object LearnerPriors {
    val PRIOR_MEAN: Map<C1SkillDomain, Double> = mapOf(
        C1SkillDomain.SPEAKING to 50.0,
        C1SkillDomain.GRAMMAR to 52.0,
        C1SkillDomain.WRITING to 54.0,
        C1SkillDomain.COLLOCATIONS to 54.0,
        C1SkillDomain.PRAGMATICS to 57.0,
        C1SkillDomain.TRANSFER to 57.0
    )

    fun priorMean(skill: C1SkillDomain): Double = PRIOR_MEAN[skill] ?: SkillAbilityEstimator.PRIOR_MEAN

    /** Gap bonuses (SkillGapPlanner units, weakness = bonus / 4) for the diagnosed high-priority skills. */
    private val SEEDED_BONUS: Map<C1SkillDomain, Float> = mapOf(
        C1SkillDomain.GRAMMAR to 2.0f,
        C1SkillDomain.COLLOCATIONS to 1.8f,
        C1SkillDomain.WRITING to 1.6f,
        C1SkillDomain.PRAGMATICS to 1.0f,
        C1SkillDomain.TRANSFER to 1.0f
    )

    /** Seeded bonuses for skills without measured evidence; measured skills are left to the data. */
    fun bonuses(abilities: Map<C1SkillDomain, SkillAbility>): Map<C1SkillDomain, Float> =
        SEEDED_BONUS.filterKeys { it !in abilities }
}
