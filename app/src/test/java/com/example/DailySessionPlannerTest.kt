package com.example

import com.example.domain.engine.DailySessionPlanner
import com.example.domain.engine.PlannerInput
import com.example.domain.engine.SessionDuration
import com.example.domain.engine.SessionPhase
import com.example.domain.engine.SessionProfile
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 3 Dec 2026, Instinct, lane G (scheduling / adaptive planning).
 *
 * Pins `DailySessionPlanner` (MASTER-SPEC §7.8-7.14: the connected daily
 * session with phase budgets and evidence-weighted skill emphasis).
 * Invariants:
 *
 *  - phase budgets always sum to the requested minutes, for any target from
 *    1 to 60, and every one of the seven loop phases gets at least one minute
 *    once the target allows it
 *  - the 15-minute quick loop keeps all seven phases; a 20-minute request is
 *    scaled from the profile shape, not squeezed into the quick loop
 *  - a weakness backed by 2+ observations overrides the weekly rhythm; the
 *    same weakness from a single observation is halved and loses to it
 *    (§7.11 "do not overcorrect")
 *  - SRS pressure selects vocabulary; declared interests never bias the
 *    skill choice (compatibility seam)
 *  - the blueprint keeps primary and secondary skills distinct, attaches the
 *    anchor only to input/listen/language phases, and speaks honestly when
 *    no authentic anchor exists
 *
 * Pure JVM, no Robolectric; CI is the compile/test proof.
 */
class DailySessionPlannerTest {

    @Test
    fun phaseBudgetsSumToTargetForAllDurations() {
        for (profile in SessionProfile.entries) {
            for (target in 1..60) {
                val budgets = DailySessionPlanner.phaseBudgets(profile, SessionDuration.STANDARD_35, target)
                assertEquals("budget for $profile/$target must sum to the target",
                    target, budgets.values.sum())
                if (target >= SessionPhase.LOOP.size) {
                    SessionPhase.LOOP.forEach { phase ->
                        assertTrue("$profile/$target: $phase needs at least one minute",
                            (budgets[phase] ?: 0) >= 1)
                    }
                }
            }
        }
    }

    @Test
    fun quickLoopKeepsAllPhasesAndTwentyMinutesIsNotQuick() {
        val quick = DailySessionPlanner.phaseBudgets(SessionProfile.BALANCED, SessionDuration.QUICK_15, 15)
        assertEquals(SessionPhase.LOOP.size, quick.size)
        quick.values.forEach { assertTrue(it >= 1) }
        assertEquals(15, quick.values.sum())

        val twenty = DailySessionPlanner.phaseBudgets(SessionProfile.BALANCED, SessionDuration.QUICK_15, 20)
        assertEquals(20, twenty.values.sum())
        assertNotEquals(quick, twenty)
    }

    @Test(expected = IllegalArgumentException::class)
    fun targetBelowOneMinuteIsRejected() {
        DailySessionPlanner.phaseBudgets(SessionProfile.BALANCED, SessionDuration.QUICK_15, 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun targetAboveSixtyMinutesIsRejected() {
        DailySessionPlanner.phaseBudgets(SessionProfile.IMMERSION, SessionDuration.IMMERSION_60, 61)
    }

    @Test
    fun recurringWeaknessOverridesWeeklyRhythmSingleObservationDoesNot() {
        val recurring = DailySessionPlanner.primarySkill(
            PlannerInput(
                weeklyProfile = SessionProfile.BALANCED,
                weaknessScores = mapOf(C1SkillDomain.WRITING to 0.9f),
                weaknessEvidenceCounts = mapOf(C1SkillDomain.WRITING to 2)
            )
        )
        assertEquals(C1SkillDomain.WRITING, recurring)

        // The same weakness from one observation is halved and loses to the
        // weekly rhythm's reading bias.
        val dip = DailySessionPlanner.primarySkill(
            PlannerInput(
                weeklyProfile = SessionProfile.BALANCED,
                weaknessScores = mapOf(C1SkillDomain.WRITING to 0.9f),
                weaknessEvidenceCounts = mapOf(C1SkillDomain.WRITING to 1)
            )
        )
        assertEquals(C1SkillDomain.READING, dip)
    }

    @Test
    fun srsPressureSelectsVocabularyAndInterestsNeverBiasSkills() {
        val primary = DailySessionPlanner.primarySkill(
            PlannerInput(weeklyProfile = SessionProfile.BALANCED, dueSrsRatio = 1f)
        )
        assertEquals(C1SkillDomain.VOCABULARY, primary)
        assertTrue(DailySessionPlanner.interestScoresFor(setOf("Technologie", "Fußball")).isEmpty())
    }

    @Test
    fun blueprintKeepsSkillsDistinctAndScopesTheAnchor() {
        val anchored = DailySessionPlanner.build(
            topic = "Künstliche Intelligenz",
            anchorId = "article-42",
            anchorType = "AuthenticArticle",
            input = PlannerInput(
                weaknessScores = mapOf(C1SkillDomain.WRITING to 0.9f),
                weaknessEvidenceCounts = mapOf(C1SkillDomain.WRITING to 3)
            ),
            reviewItemIds = listOf("expr-1")
        )
        assertNotEquals(anchored.primarySkill, anchored.secondarySkill)
        assertEquals(SessionProfile.WRITING, anchored.profile) // adaptive need overrides the weekly rhythm
        assertEquals(SessionPhase.LOOP, anchored.phases.map { it.phase })
        assertEquals(anchored.duration.minutes, anchored.totalMinutes)
        val anchoredPhases = anchored.phases.filter { it.anchorRef == "article-42" }.map { it.phase }
        assertEquals(
            listOf(SessionPhase.INPUT, SessionPhase.LANGUAGE, SessionPhase.LISTEN),
            anchoredPhases
        )
        assertTrue(anchored.objectiveDe.contains("authentischen Quelle"))

        val unanchored = DailySessionPlanner.build(
            topic = "Künstliche Intelligenz",
            anchorId = "",
            anchorType = "UnanchoredSession",
            input = PlannerInput()
        )
        assertTrue(unanchored.phases.none { it.anchorRef != null })
        assertTrue(unanchored.objectiveDe.contains("verfügbaren C1-Materialien"))
    }

    @Test
    fun `interest scores never change the primary skill`() {
        // Regression (5 Dec 2026, lane G audit): primarySkill added interest * W_INTEREST
        // although declared interests must never bias the primary skill.
        val base = com.example.domain.engine.PlannerInput()
        val withInterest = base.copy(interestScores = mapOf("LISTENING" to 1f, "READING" to 1f))
        assertEquals(DailySessionPlanner.primarySkill(base), DailySessionPlanner.primarySkill(withInterest))
    }
}
