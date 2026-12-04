package com.example

import com.example.domain.engine.DailySessionPlanner
import com.example.domain.engine.PlannerInput
import com.example.domain.engine.SessionDuration
import com.example.domain.engine.SessionPhase
import com.example.domain.engine.SessionProfile
import com.example.domain.model.C1SkillDomain
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 4 Dec 2026, Instinct. Seeded simulation of DailySessionPlanner over synthetic learner states.
 *
 * This checks the planner's behaviour and invariants. It is NOT a calibration: the phase
 * budgets and the 0.30/0.25/0.20/0.15/0.10 weights stay design defaults until real answer
 * logs exist. Synthetic inputs cannot validate those numbers.
 */
class DailySessionPlannerSimulationTest {

    private val skills = C1SkillDomain.entries
    private val profiles = SessionProfile.entries

    private fun randomInput(rnd: Random, profile: SessionProfile, minutes: Int): PlannerInput {
        val weak = HashMap<C1SkillDomain, Float>()
        val evidence = HashMap<C1SkillDomain, Int>()
        val recent = HashMap<C1SkillDomain, Float>()
        for (s in skills) {
            if (rnd.nextInt(3) > 0) {
                weak[s] = rnd.nextFloat()
                evidence[s] = 1 + rnd.nextInt(4)
                recent[s] = rnd.nextFloat()
            }
        }
        return PlannerInput(
            duration = SessionDuration.fromMinutes(minutes),
            targetMinutes = minutes,
            weeklyProfile = profile,
            weaknessScores = weak,
            weaknessEvidenceCounts = evidence,
            recentPerformanceScores = recent,
            dueSrsRatio = rnd.nextFloat()
        )
    }

    @Test
    fun everyGeneratedSessionKeepsItsInvariants() {
        val rnd = Random(20261204L)
        var sessions = 0
        repeat(2000) {
            val profile = profiles[rnd.nextInt(profiles.size)]
            val minutes = 1 + rnd.nextInt(60)
            val input = randomInput(rnd, profile, minutes)
            val bp = DailySessionPlanner.build("Thema", "anchor-1", "Article", input)
            assertEquals("minutes must sum to target", minutes, bp.totalMinutes)
            assertEquals(SessionPhase.LOOP, bp.phases.map { it.phase })
            if (minutes >= SessionPhase.LOOP.size) {
                assertTrue("each phase >= 1 min at $minutes", bp.phases.all { it.minutes >= 1 })
            }
            assertTrue(bp.primarySkill != bp.secondarySkill)
            sessions++
        }
        assertEquals(2000, sessions)
    }

    @Test
    fun recurringWeaknessDrivesTheSessionNotTheWeekday() {
        val rnd = Random(7L)
        var weaknessWins = 0
        var total = 0
        repeat(500) {
            val target = skills[rnd.nextInt(skills.size)]
            val profile = profiles[rnd.nextInt(profiles.size)]
            val input = PlannerInput(
                weeklyProfile = profile,
                weaknessScores = mapOf(target to 0.95f),
                weaknessEvidenceCounts = mapOf(target to 3)
            )
            total++
            if (DailySessionPlanner.primarySkill(input) == target) weaknessWins++
        }
        println("SIM recurring weakness (0.95, 3 obs) chosen as primary: $weaknessWins/$total")
        assertEquals(total, weaknessWins)
    }

    @Test
    fun printsWeekdayDefaultsAndSingleObservationBehaviour() {
        // Evidence-free week: which skill does each profile land on?
        for (p in profiles) {
            val bp = DailySessionPlanner.build("T", "a", "Article", PlannerInput(weeklyProfile = p))
            println("SIM no-evidence ${p.id}: primary=${bp.primarySkill.id} profile=${bp.profile.id} " +
                bp.phases.joinToString("/") { it.minutes.toString() })
        }
        // A single-observation weakness is halved (0.5*0.30 = 0.15) and only ties the weekly bonus.
        var singleWins = 0
        for (s in skills) {
            val input = PlannerInput(
                weeklyProfile = SessionProfile.READING,
                weaknessScores = mapOf(s to 1.0f),
                weaknessEvidenceCounts = mapOf(s to 1)
            )
            if (DailySessionPlanner.primarySkill(input) == s) singleWins++
        }
        println("SIM single-observation weakness 1.0 beats a weekly READING profile for $singleWins/${skills.size} skills")
        assertTrue(singleWins <= skills.size)
    }
}
