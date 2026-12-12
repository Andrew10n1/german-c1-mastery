package com.example

import com.example.domain.engine.SkillAbilityEstimator
import com.example.domain.engine.SkillAbilityEstimator.Observation
import com.example.domain.engine.SkillGapPlanner
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.SkillEvidenceSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 12 Dec 2026: per-skill ability with uncertainty, and the plan targeting it. */
class SkillAbilityEstimatorTest {
    private val day = 86_400_000L
    private val now = 400 * day

    private fun obs(score: Int, daysAgo: Int = 1, evaluator: String = "objective-v1", task: String = "LISTENING",
                    skill: C1SkillDomain = C1SkillDomain.LISTENING, confidence: Float = 1f) =
        Observation(skill, score, confidence, now - daysAgo * day, task, evaluator)

    private fun one(list: List<Observation>) = SkillAbilityEstimator.estimateOne(C1SkillDomain.LISTENING, list, now)

    @Test
    fun consistentResultsGiveANarrowerRangeThanScatteredOnes() {
        val steady = one(List(6) { obs(55) })
        val scattered = one(listOf(20, 90, 30, 85, 25, 80).map { obs(it) })
        assertTrue(steady.standardError < scattered.standardError)
        assertTrue(steady.high - steady.low < scattered.high - scattered.low)
    }

    @Test
    fun moreEvidenceShrinksTheRange() {
        assertTrue(one(List(12) { obs(55) }).standardError < one(List(2) { obs(55) }).standardError)
    }

    @Test
    fun priorKeepsOneResultFromDecidingTheLevel() {
        val single = one(listOf(obs(10)))
        assertTrue("one 10 % result must not read as a 10 % skill: ${single.mean}", single.mean > 25.0)
    }

    @Test
    fun recentResultsOutweighOldOnes() {
        val improving = one(listOf(obs(30, daysAgo = 90), obs(30, daysAgo = 80), obs(80, daysAgo = 2), obs(80, daysAgo = 1)))
        assertTrue("recent 80s should dominate old 30s: ${improving.mean}", improving.mean > 65.0)
    }

    @Test
    fun objectiveMarkingOutweighsModelRubrics() {
        val mixed = one(listOf(obs(40, task = "LISTENING"), obs(90, evaluator = "gemini-speaking-v3")))
        assertTrue("objective 40 should pull harder than an AI-graded 90: ${mixed.mean}", mixed.mean < 65.0)
        assertEquals(0.6, SkillAbilityEstimator.reliabilityOf("WRITING", "gemini-writing-v2"), 1e-9)
        assertEquals(1.0, SkillAbilityEstimator.reliabilityOf("QUIZ", "3pl-v1"), 1e-9)
    }

    @Test
    fun normalCdfIsAccurate() {
        assertEquals(0.5, SkillAbilityEstimator.normalCdf(0.0), 1e-7)
        assertEquals(0.8413447, SkillAbilityEstimator.normalCdf(1.0), 1e-6)
        assertEquals(0.0227501, SkillAbilityEstimator.normalCdf(-2.0), 1e-6)
    }

    private fun evidence(skill: C1SkillDomain, avg: Int, n: Int) = SkillEvidenceSnapshot(
        skill = skill, assessmentCount = n, averageScorePercent = avg, latestScorePercent = avg,
        recentChangePoints = 0, meanConfidence = 1f, lastObservedAt = now - day, primaryPillar = null,
        weakestDimension = null, weakestDimensionScorePercent = null
    )

    @Test
    fun planTargetsTheSkillThatIsSurelyWeakOverTheOneThatIsNoisy() {
        // Same plain average (55) for both; Hören is consistently 55, Lesen swings 20..90.
        val listening = List(6) { obs(55) }
        val reading = listOf(20, 90, 20, 90, 25, 85).map { obs(it, task = "READING", skill = C1SkillDomain.READING) }
        val abilities = SkillAbilityEstimator.estimate(listening + reading, now)
        val bonuses = SkillGapPlanner.bonuses(
            listOf(evidence(C1SkillDomain.LISTENING, 55, 6), evidence(C1SkillDomain.READING, 55, 6)), now, abilities
        )
        val l = bonuses.getValue(C1SkillDomain.LISTENING)
        val r = bonuses.getValue(C1SkillDomain.READING)
        assertTrue("a surely weak skill ($l) should get at least the noisy one's gap weight ($r)", l >= r - 0.5f)
        assertTrue(abilities.getValue(C1SkillDomain.LISTENING).probabilityBelow(72.0) >
            abilities.getValue(C1SkillDomain.READING).probabilityBelow(72.0))
    }

    @Test
    fun withoutAbilitiesThePlannerIsUnchanged() {
        val ev = listOf(evidence(C1SkillDomain.WRITING, 50, 4))
        assertEquals(SkillGapPlanner.bonuses(ev, now), SkillGapPlanner.bonuses(ev, now, emptyMap()))
    }

    @Test
    fun newContentFollowsMeasuredNeedAndFallsBackToTheWeekday() {
        val weakListening = SkillAbilityEstimator.estimate(
            List(6) { obs(45) } + List(6) { obs(85, task = "READING", skill = C1SkillDomain.READING) }, now
        )
        assertTrue(SkillAbilityEstimator.prefersListening(weakListening, weekdayFocusIsListening = false))
        val weakReading = SkillAbilityEstimator.estimate(
            List(6) { obs(85) } + List(6) { obs(45, task = "READING", skill = C1SkillDomain.READING) }, now
        )
        assertTrue(!SkillAbilityEstimator.prefersListening(weakReading, weekdayFocusIsListening = true))
        assertTrue(SkillAbilityEstimator.prefersListening(emptyMap(), weekdayFocusIsListening = true))
        assertTrue(!SkillAbilityEstimator.prefersListening(emptyMap(), weekdayFocusIsListening = false))
    }
}
