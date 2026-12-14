package com.example

import com.example.domain.engine.DailySessionPlanner
import com.example.domain.engine.PlannerInput
import com.example.domain.engine.SessionDuration
import com.example.domain.engine.SessionPhase
import com.example.domain.engine.SessionProfile
import com.example.domain.model.C1SkillDomain
import java.security.MessageDigest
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
 *  - SRS pressure selects vocabulary; source-selection invariants are in
 *    SourceConnectedSessionIntegrationTest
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
    fun exactPhaseAllocationsMatchPreRefactorForEveryProfileAndMinute() {
        // Frozen from the two allocation policies before sharing the rounding loop.
        // One line per target minute 1–60, seven comma-separated allocations in SessionPhase.LOOP order.
        val expected = mapOf(
            SessionProfile.BALANCED to "1a70b4dfbd7028e873b1c94886aa233dec2e90f661496ed0bb84c7e7fdae2829",
            SessionProfile.READING to "0b8783c3036715d158c1db82ce8957b1f7a88352ba906f781da39bc512c2a70f",
            SessionProfile.LISTENING to "1b2f059e8b245a223a7db44f27e2eb9bbbf16e28535f2eea977c20a52b541bc5",
            SessionProfile.SPEAKING to "89f9751a05ad5cd7b8cca89ab5e5a460ac5beb7ce54a4caed4277a3c05a062f0",
            SessionProfile.WRITING to "e8a3c6224c65cd62ccb9d1e6b4bc033ba2842fe66a2992b56f4fce0a5263bda7",
            SessionProfile.SPRACHGEFUEHL to "e0afb7fc0bccf2ecaed23fca5ab7a8208bafd76dae4777fde3f969bf6d62b3f7",
            SessionProfile.IMMERSION to "de165279a217e69120cbad00e3d01128681baa8e7158b53172aec93d20d25a07"
        )
        fun digest(budgetAt: (Int) -> Map<SessionPhase, Int>): String {
            val snapshot = (1..60).joinToString("\n") { minute ->
                val byPhase = budgetAt(minute)
                assertEquals(SessionPhase.LOOP, byPhase.keys.toList())
                assertEquals(minute, byPhase.values.sum())
                byPhase.values.joinToString(",")
            }
            return MessageDigest.getInstance("SHA-256").digest(snapshot.toByteArray(Charsets.UTF_8))
                .joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
        }
        for (profile in SessionProfile.entries) {
            assertEquals(profile.name, expected.getValue(profile), digest { minute ->
                DailySessionPlanner.phaseBudgets(profile, SessionDuration.fromMinutes(minute), minute)
            })
        }
        assertEquals("fluency", "fc8f37b8e69b487bf2fd0f5993f34fa9bcab4aba05b065f1cdef6fde7fc1e661",
            digest(DailySessionPlanner::fluencyBudgets))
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
    fun srsPressureSelectsVocabulary() {
        val primary = DailySessionPlanner.primarySkill(
            PlannerInput(weeklyProfile = SessionProfile.BALANCED, dueSrsRatio = 1f)
        )
        assertEquals(C1SkillDomain.VOCABULARY, primary)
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
