package com.example

import com.example.domain.engine.DailySessionPlanner
import com.example.domain.engine.PlanSnapshot
import com.example.domain.engine.PlannerInput
import com.example.domain.engine.PlannerOutcomeJoiner
import com.example.domain.engine.PlannerTuningStore
import com.example.domain.engine.PlannerWeightTuner
import com.example.domain.engine.PlannerWeights
import com.example.domain.engine.SessionProfile
import com.example.domain.engine.SkillFeatures
import com.example.domain.engine.SkillObservation
import com.example.domain.model.C1SkillDomain
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 10 Dec 2026 (20/10 item 4): the planner weights are tuned from outcomes, safely, and the defaults are unchanged. */
class PlannerWeightTunerTest {
    private val skills = listOf(C1SkillDomain.READING, C1SkillDomain.LISTENING, C1SkillDomain.SPEAKING)

    /** READING is always the weekly skill, but LISTENING/SPEAKING (alternating) are the ones that truly need work. */
    private fun misleadingWeeklyRows(n: Int): List<PlannerWeightTuner.Labelled> = List(n) { i ->
        val needy = if (i % 2 == 0) C1SkillDomain.LISTENING else C1SkillDomain.SPEAKING
        val features = skills.associateWith { s ->
            SkillFeatures(weakness = 0.1f, recent = if (s == needy) 0.3f else 0f, srs = 0f, weekly = if (s == C1SkillDomain.READING) 1f else 0f)
        }
        val outcomes = skills.associateWith { if (it == needy) 0.4f else 0.8f }
        PlannerWeightTuner.Labelled(features, outcomes)
    }

    @Test fun defaultsAreTheDesignValuesAndPlannerUsesThem() {
        assertEquals(PlannerWeights(0.30f, 0.25f, 0.20f, 0.15f), PlannerWeights.DEFAULT)
        val input = PlannerInput(
            weeklyProfile = SessionProfile.READING,
            weaknessScores = mapOf(C1SkillDomain.LISTENING to 0.2f), weaknessEvidenceCounts = mapOf(C1SkillDomain.LISTENING to 3)
        )
        // listening 0.2*0.30 = 0.06 loses to the weekly reading bonus 0.15 under the defaults
        assertEquals(C1SkillDomain.READING, DailySessionPlanner.primarySkill(input))
        // the same evidence with weights that value weakness above the weekly rhythm flips the choice
        val tuned = input.copy(weights = PlannerWeights(weakness = 0.6f, recent = 0.2f, srs = 0.05f, weekly = 0.05f))
        assertEquals(C1SkillDomain.LISTENING, DailySessionPlanner.primarySkill(tuned))
    }

    @Test fun tooFewClearSessionsKeepDefaults() {
        val r = PlannerWeightTuner.tune(misleadingWeeklyRows(PlannerWeightTuner.MIN_LABELLED - 1), PlannerWeights.DEFAULT)
        assertFalse(r.accepted)
        assertEquals(PlannerWeights.DEFAULT, r.weights)
    }

    @Test fun misleadingWeeklyRhythmIsLearnedAndAcceptedOnHeldOutData() {
        val r = PlannerWeightTuner.tune(misleadingWeeklyRows(60), PlannerWeights.DEFAULT)
        assertTrue(r.reason, r.accepted)
        assertTrue(r.candidateHeldOutLoss < r.currentHeldOutLoss - PlannerWeightTuner.MIN_GAIN)
        assertTrue(r.weights.recent > PlannerWeights.DEFAULT.recent)
        assertTrue(r.weights.weekly < PlannerWeights.DEFAULT.weekly)
        // bounded, and the total stays at the design total so budgets and explanations remain comparable
        for (v in listOf(r.weights.weakness, r.weights.recent, r.weights.srs, r.weights.weekly)) {
            assertTrue(v >= PlannerWeights.MIN_EACH - 1e-6f && v <= PlannerWeights.MAX_EACH + 1e-6f)
        }
        assertEquals(PlannerWeights.DEFAULT.sum, r.weights.sum, 1e-3f)
    }

    @Test fun nothingChangesWhenDefaultsAlreadyRankTheNeededSkillFirst() {
        val rows = List(60) { i ->
            val needy = skills[i % 3]
            val features = skills.associateWith { s -> SkillFeatures(0.9f.takeIf { s == needy } ?: 0f, 0f, 0f, 0f) }
            PlannerWeightTuner.Labelled(features, skills.associateWith { if (it == needy) 0.3f else 0.9f })
        }
        val r = PlannerWeightTuner.tune(rows, PlannerWeights.DEFAULT)
        assertFalse(r.reason, r.accepted)
        assertEquals(PlannerWeights.DEFAULT, r.weights)
    }

    @Test fun ambiguousOutcomesGiveNoLabel() {
        val f = skills.associateWith { SkillFeatures(0f, 0f, 0f, 0f) }
        assertNull(PlannerWeightTuner.Labelled(f, mapOf(C1SkillDomain.READING to 0.60f, C1SkillDomain.LISTENING to 0.62f)).needed)
        assertNull(PlannerWeightTuner.Labelled(f, mapOf(C1SkillDomain.READING to 0.6f)).needed)
        assertEquals(
            C1SkillDomain.READING,
            PlannerWeightTuner.Labelled(f, mapOf(C1SkillDomain.READING to 0.4f, C1SkillDomain.LISTENING to 0.8f)).needed
        )
    }

    @Test fun joinerNeedsTwoObservationsPerSkillAndSkipsTheWaitingSnapshot() {
        val day = 86_400_000L
        val f = skills.associateWith { SkillFeatures(0f, 0f, 0f, 0f) }
        val snaps = listOf(PlanSnapshot(1_000L, f), PlanSnapshot(1_000L + 2 * day, f))
        val obs = listOf(
            SkillObservation(C1SkillDomain.READING, 1_000L + 1, 0.9f), SkillObservation(C1SkillDomain.READING, 1_000L + 2, 0.7f),
            SkillObservation(C1SkillDomain.LISTENING, 1_000L + 3, 0.4f), SkillObservation(C1SkillDomain.LISTENING, 1_000L + 4, 0.6f),
            SkillObservation(C1SkillDomain.SPEAKING, 1_000L + 5, 0.1f) // single observation: no outcome
        )
        val joined = PlannerOutcomeJoiner.join(snaps, obs, nowMs = 1_000L + 2 * day + 1)
        assertEquals(1, joined.size) // the newest snapshot has not had its window yet
        assertEquals(setOf(C1SkillDomain.READING, C1SkillDomain.LISTENING), joined[0].outcomes.keys)
        assertEquals(0.8f, joined[0].outcomes.getValue(C1SkillDomain.READING), 1e-5f)
    }

    @Test fun storeRoundTripsAcceptsPausesAndRollsBack() {
        val dir = File.createTempFile("planner", "").apply { delete(); mkdirs() }
        val store = PlannerTuningStore(dir)
        assertEquals(PlannerWeights.DEFAULT, store.currentWeights())
        val f = skills.associateWith { SkillFeatures(0.1f, 0.2f, 0f, 1f) }
        assertTrue(store.appendPlanThrottled(1_000L, f))
        assertFalse("a second plan inside the throttle window is not logged", store.appendPlanThrottled(2_000L, f))
        assertEquals(1, store.loadPlans().size)
        assertEquals(f, store.loadPlans()[0].features)

        val tuned = PlannerWeights(0.2f, 0.4f, 0.2f, 0.1f)
        store.saveAccepted(tuned)
        assertEquals(tuned, store.currentWeights())
        assertEquals(PlannerWeights.DEFAULT, store.previousWeights())
        assertTrue(store.rollback())
        assertEquals(PlannerWeights.DEFAULT, store.currentWeights())
        assertFalse(store.rollback())

        store.saveAccepted(tuned)
        assertTrue(store.resetToDefaults())
        assertEquals(PlannerWeights.DEFAULT, store.currentWeights())
        assertTrue(store.isPaused())
        val paused = store.runTuning(emptyList(), nowMs = 5L)
        assertFalse(paused.accepted)
        assertNotEquals("", paused.reason)
        store.setPaused(false)
        assertTrue(store.rollback()) // the reset kept the tuned weights as rollback target
        assertEquals(tuned, store.currentWeights())
    }
}
