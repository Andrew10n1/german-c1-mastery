package com.example

import com.example.domain.engine.LearnerFocus
import com.example.domain.engine.LearnerPriors
import com.example.domain.engine.SkillAbilityEstimator
import com.example.domain.engine.SkillAbilityEstimator.Observation
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 12 Dec 2026: starting estimates seeded from the learner's earlier diagnosis; real answers override them. */
class LearnerPriorsTest {
    private val day = 86_400_000L
    private val now = 400 * day

    private fun obs(skill: C1SkillDomain, score: Int) =
        Observation(skill, score, 1f, now - day, "QUIZ", "objective-v1")

    @Test
    fun diagnosedWeakSkillsStartLowerThanNeutral() {
        assertEquals(SkillAbilityEstimator.PRIOR_MEAN, LearnerPriors.priorMean(C1SkillDomain.READING), 1e-9)
        assertTrue(LearnerPriors.priorMean(C1SkillDomain.SPEAKING) < SkillAbilityEstimator.PRIOR_MEAN)
        assertTrue(LearnerPriors.priorMean(C1SkillDomain.GRAMMAR) < LearnerPriors.priorMean(C1SkillDomain.PRAGMATICS))
        val one = SkillAbilityEstimator.estimateOne(C1SkillDomain.GRAMMAR, listOf(obs(C1SkillDomain.GRAMMAR, 60)), now)
        val neutral = SkillAbilityEstimator.estimateOne(C1SkillDomain.READING, listOf(obs(C1SkillDomain.READING, 60)), now)
        assertTrue("prior pulls a single grammar result down: ${one.mean} vs ${neutral.mean}", one.mean < neutral.mean)
    }

    @Test
    fun realDataOverridesThePrior() {
        val strong = SkillAbilityEstimator.estimateOne(
            C1SkillDomain.GRAMMAR, List(12) { obs(C1SkillDomain.GRAMMAR, 85) }, now
        )
        assertTrue("12 results at 85 must outweigh a seeded 52: ${strong.mean}", strong.mean > 80.0)
    }

    @Test
    fun seededBonusesOnlySteerSkillsWithoutEvidence() {
        val measured = SkillAbilityEstimator.estimate(List(6) { obs(C1SkillDomain.GRAMMAR, 70) }, now)
        val bonuses = LearnerPriors.bonuses(measured)
        assertFalse(C1SkillDomain.GRAMMAR in bonuses)
        assertTrue(C1SkillDomain.COLLOCATIONS in bonuses)
        assertTrue(LearnerPriors.bonuses(emptyMap()).keys.containsAll(listOf(C1SkillDomain.GRAMMAR, C1SkillDomain.WRITING)))
    }

    @Test
    fun statedFocusStillLeadsOverSeededPriors() {
        val seeded = LearnerPriors.bonuses(emptyMap()).values.maxOrNull() ?: 0f
        assertTrue(seeded < LearnerFocus.FOLLOW_BONUS)
    }
}
