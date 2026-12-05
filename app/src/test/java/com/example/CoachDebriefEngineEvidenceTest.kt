package com.example

import com.example.domain.engine.CoachDebriefEngine
import com.example.domain.engine.CoachObservation
import com.example.domain.engine.CoachPlanKind
import com.example.domain.engine.LearnerResponse
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2 Dec 2026, Instinct, lane G (diagnostic engine / learner-model evidence).
 *
 * Pins the evidence threshold in `CoachDebriefEngine.build` (MASTER-SPEC
 * §7.15-7.20; traceability row "Mastery requires repeated evidence across
 * contexts", still PARTIAL because cross-context validation is open). The
 * safeguard the row describes: one scored task may describe today's session
 * but must never be promoted to a persistent weakness, a plan item, or a
 * mastery action; only repeated observations in the session or a recurring
 * flag across sessions count as stable evidence. These tests pin the current
 * gating behavior so a future cross-context change has a regression net; no
 * engine behavior is changed here.
 *
 * Pure JVM domain logic, no Robolectric; CI is the compile/test proof.
 */
class CoachDebriefEngineEvidenceTest {

    private fun obs(
        skill: C1SkillDomain,
        score: Int?,
        recurring: Boolean = false,
        valid: Boolean = true
    ) = CoachObservation(skill = skill, scorePercent = score, isValid = valid, recurring = recurring)

    @Test
    fun emptyOrInvalidEvidenceYieldsHonestNoDataDebrief() {
        val debrief = CoachDebriefEngine.build(
            sessionTitleDe = "Testsession",
            durationMinutes = 20,
            observations = listOf(
                obs(C1SkillDomain.GRAMMAR, null),            // unscored
                obs(C1SkillDomain.READING, 40, valid = false) // invalidated
            )
        )
        assertTrue(debrief.assessedSkills.isEmpty())
        assertTrue(debrief.skillScores.isEmpty())
        assertNull(debrief.feedback.weakness)
        assertEquals(listOf(CoachPlanKind.MORE_SPEAKING), debrief.plan.map { it.kind })
    }

    @Test
    fun singleObservationNeverBecomesPersistentWeaknessOrPlan() {
        val debrief = CoachDebriefEngine.build(
            sessionTitleDe = "Testsession",
            durationMinutes = 20,
            observations = listOf(obs(C1SkillDomain.WRITING, 35))
        )
        assertEquals(listOf(C1SkillDomain.WRITING), debrief.assessedSkills)
        assertNull(
            "a single scored task must not create a persistent weakness",
            debrief.feedback.weakness
        )
        assertTrue(
            "a single scored task must not create a targeted plan item",
            debrief.plan.none { it.kind == CoachPlanKind.TARGETED_SKILL_PRACTICE }
        )
        assertTrue(debrief.feedback.pattern.contains("Einzelbeobachtungen"))
    }

    @Test
    fun repeatedObservationsOfSameSkillCreateWeaknessAndTargetedPlan() {
        val debrief = CoachDebriefEngine.build(
            sessionTitleDe = "Testsession",
            durationMinutes = 20,
            observations = listOf(
                obs(C1SkillDomain.WRITING, 40),
                obs(C1SkillDomain.WRITING, 50)
            )
        )
        assertTrue("repeated low evidence must surface a weakness", debrief.feedback.weakness != null)
        assertTrue(debrief.feedback.pattern.contains("mehrfach beobachtet"))
        assertTrue(debrief.plan.any { it.kind == CoachPlanKind.MORE_WRITING })
        assertEquals(45, debrief.skillScores[C1SkillDomain.WRITING])
    }

    @Test
    fun recurringFlagMakesSingleObservationStableEvidence() {
        val debrief = CoachDebriefEngine.build(
            sessionTitleDe = "Testsession",
            durationMinutes = 20,
            observations = listOf(obs(C1SkillDomain.LISTENING, 50, recurring = true))
        )
        assertTrue(debrief.feedback.weakness != null)
        assertTrue(debrief.feedback.pattern.contains("wiederkehrend"))
        assertTrue(debrief.plan.any { it.kind == CoachPlanKind.DEEPEN_LISTENING })
    }

    @Test
    fun twiceConfirmedStrengthReducesRepetition() {
        val debrief = CoachDebriefEngine.build(
            sessionTitleDe = "Testsession",
            durationMinutes = 20,
            observations = listOf(
                obs(C1SkillDomain.GRAMMAR, 90),
                obs(C1SkillDomain.GRAMMAR, 92)
            )
        )
        assertNull(debrief.feedback.weakness)
        assertTrue(debrief.plan.any { it.kind == CoachPlanKind.SKIP_MASTERED })
    }

    @Test
    fun learnerResponseAdjustsPlanWithoutTouchingEvidence() {
        val debrief = CoachDebriefEngine.build(
            sessionTitleDe = "Testsession",
            durationMinutes = 20,
            observations = listOf(
                obs(C1SkillDomain.WRITING, 40),
                obs(C1SkillDomain.WRITING, 50)
            ),
            unresolvedExpressions = listOf("im Hinblick auf")
        )
        val accepted = CoachDebriefEngine.applyResponse(debrief, LearnerResponse(accepted = true))
        assertEquals(debrief.plan, accepted.plan)
        assertTrue(accepted.nextSessionSummaryDe.contains("Plan bestätigt"))
        assertEquals(debrief.skillScores, accepted.skillScores)

        val adjusted = CoachDebriefEngine.applyResponse(
            debrief,
            LearnerResponse(accepted = false, requestedChanges = listOf("mehr sprechen"))
        )
        assertTrue(adjusted.plan.any { it.kind == CoachPlanKind.MORE_SPEAKING })
        assertEquals(debrief.skillScores, adjusted.skillScores)

        val disagreed = CoachDebriefEngine.applyResponse(
            debrief,
            LearnerResponse(accepted = false, disagreementDe = "kannte ich, konnte es nur nicht abrufen")
        )
        val retrain = disagreed.plan.single { it.kind == CoachPlanKind.RETRAIN_EXPRESSIONS }
        assertTrue(retrain.headlineDe.contains("Abruf"))
    }

    @Test
    fun strongSkillGetsNoTargetedPracticeNextToSkipMastered() {
        // Regression (5 Dec 2026, lane G audit): the plan took the lowest stable skill
        // whatever its score, so a skill at 91% got "gezielt ueben" next to "nicht
        // unnoetig wiederholen".
        val debrief = CoachDebriefEngine.build(
            sessionTitleDe = "Testsession",
            durationMinutes = 20,
            observations = listOf(obs(C1SkillDomain.GRAMMAR, 90), obs(C1SkillDomain.GRAMMAR, 92))
        )
        assertTrue(debrief.plan.any { it.kind == CoachPlanKind.SKIP_MASTERED })
        assertTrue(debrief.plan.none { it.kind == CoachPlanKind.TARGETED_SKILL_PRACTICE })
    }

    @Test
    fun repeatedMidScoreWithoutWeaknessKeepsDifficultyInsteadOfInventingOne() {
        // The "Schwierigkeit beibehalten" branch tested worst == null, which could
        // never be true once stable evidence existed; it is reachable now.
        val debrief = CoachDebriefEngine.build(
            sessionTitleDe = "Testsession",
            durationMinutes = 20,
            observations = listOf(obs(C1SkillDomain.READING, 75), obs(C1SkillDomain.READING, 75))
        )
        assertNull(debrief.feedback.weakness)
        assertEquals(listOf(CoachPlanKind.HARDER_CONTENT), debrief.plan.map { it.kind })
    }

    @Test
    fun correctionNeverQuotesPraiseFromAStrongAnswer() {
        // Regression (5 Dec 2026, lane G audit): the correction was the first note in
        // the list, so praise for a 92% answer showed up under "Grammatisch richtig".
        val debrief = CoachDebriefEngine.build(
            sessionTitleDe = "Testsession",
            durationMinutes = 20,
            observations = listOf(
                CoachObservation(C1SkillDomain.GRAMMAR, 92, noteDe = "sicher"),
                CoachObservation(C1SkillDomain.WRITING, 48, noteDe = "Kasus nach wegen falsch")
            )
        )
        assertEquals("Kasus nach wegen falsch", debrief.feedback.correction)
        val onlyPraise = CoachDebriefEngine.build(
            sessionTitleDe = "Testsession",
            durationMinutes = 20,
            observations = listOf(CoachObservation(C1SkillDomain.GRAMMAR, 92, noteDe = "sicher"))
        )
        assertNull(onlyPraise.feedback.correction)
    }
}
