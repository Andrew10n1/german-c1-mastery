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
    fun adaptiveEmphasisBlendsWithWeeklyRhythm60To40() {
        // Recurring weakness points to WRITING while the weekly rhythm is BALANCED:
        // the blend keeps the emphasis but the rhythm stays visible (3 Dec 2026,
        // Instinct — variety guard, §7.11 "do not overcorrect").
        val blended = DailySessionPlanner.blendedPhaseBudgets(
            SessionProfile.WRITING, SessionProfile.BALANCED, SessionDuration.STANDARD_35, 35
        )
        assertEquals(35, blended.values.sum())
        val pureWriting = DailySessionPlanner.phaseBudgets(SessionProfile.WRITING, SessionDuration.STANDARD_35, 35)
        val pureBalanced = DailySessionPlanner.phaseBudgets(SessionProfile.BALANCED, SessionDuration.STANDARD_35, 35)
        // PRODUCE: 0.6 * 12 (writing) + 0.4 * 8 (balanced) = 10.4 -> between the two pure shapes.
        assertTrue(blended.getValue(SessionPhase.PRODUCE) < pureWriting.getValue(SessionPhase.PRODUCE))
        assertTrue(blended.getValue(SessionPhase.PRODUCE) > pureBalanced.getValue(SessionPhase.PRODUCE))
        // INPUT: 0.6 * 6 + 0.4 * 7 = 6.4 -> the weekly rhythm's share is visible.
        assertTrue(blended.getValue(SessionPhase.INPUT) > pureWriting.getValue(SessionPhase.INPUT))
    }

    @Test
    fun blendSumsToTargetAcrossDurationsAndKeepsEveryPhase() {
        for (target in SessionPhase.LOOP.size..60) {
            val blended = DailySessionPlanner.blendedPhaseBudgets(
                SessionProfile.SPEAKING, SessionProfile.READING, SessionDuration.STANDARD_35, target
            )
            assertEquals("blend/$target must sum to the target", target, blended.values.sum())
            SessionPhase.LOOP.forEach { phase ->
                assertTrue("blend/$target: $phase needs at least one minute", (blended[phase] ?: 0) >= 1)
            }
        }
    }

    @Test
    fun blendFallsBackToPureShapeWhenProfilesMatchOrQuickLoop() {
        val same = DailySessionPlanner.blendedPhaseBudgets(
            SessionProfile.READING, SessionProfile.READING, SessionDuration.STANDARD_35, 35
        )
        assertEquals(
            DailySessionPlanner.phaseBudgets(SessionProfile.READING, SessionDuration.STANDARD_35, 35),
            same
        )
        val quick = DailySessionPlanner.blendedPhaseBudgets(
            SessionProfile.WRITING, SessionProfile.BALANCED, SessionDuration.QUICK_15, 15
        )
        assertEquals(
            DailySessionPlanner.phaseBudgets(SessionProfile.WRITING, SessionDuration.QUICK_15, 15),
            quick
        )
    }

    @Test
    fun blueprintKeepsAdaptiveProfileButBlendedMinutes() {
        val blueprint = DailySessionPlanner.build(
            topic = "Künstliche Intelligenz",
            anchorId = "article-42",
            anchorType = "AuthenticArticle",
            input = PlannerInput(
                weaknessScores = mapOf(C1SkillDomain.WRITING to 0.9f),
                weaknessEvidenceCounts = mapOf(C1SkillDomain.WRITING to 3)
            ),
            reviewItemIds = listOf("expr-1")
        )
        // The blueprint still names the adaptive emphasis honestly...
        assertEquals(SessionProfile.WRITING, blueprint.profile)
        // ...but the minutes blend with the weekly rhythm instead of overriding it.
        val pureWriting = DailySessionPlanner.phaseBudgets(SessionProfile.WRITING, SessionDuration.STANDARD_35, 35)
        val blended = DailySessionPlanner.blendedPhaseBudgets(
            SessionProfile.WRITING, SessionProfile.BALANCED, SessionDuration.STANDARD_35, 35
        )
        val produceMinutes = blueprint.phases.first { it.phase == SessionPhase.PRODUCE }.minutes
        assertEquals(blended.getValue(SessionPhase.PRODUCE), produceMinutes)
        assertNotEquals(pureWriting.getValue(SessionPhase.PRODUCE), produceMinutes)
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
}
