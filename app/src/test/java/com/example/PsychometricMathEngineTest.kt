package com.example

import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.AutomaticityClassification
import com.example.domain.engine.PsychometricMathEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class PsychometricMathEngineTest {
    @Test
    fun difficulty_tiers_have_ordered_success_probabilities() {
        for (mastery in 15..99 step 3) {
            val probabilities = (1..4).map {
                PsychometricMathEngine.probabilityAtMastery(mastery.toFloat(), it)
            }
            assertTrue(
                "Higher difficulty should not increase success probability at mastery=$mastery",
                probabilities.zipWithNext().all { (left, right) -> left > right }
            )
        }
    }

    @Test
    fun difficulty_probability_is_continuous_across_tier_boundaries() {
        for (boundary in 2..4) {
            val edge = boundary.toFloat()
            val left = PsychometricMathEngine.probabilityAtDifficulty(65f, edge - 0.0001f)
            val at = PsychometricMathEngine.probabilityAtDifficulty(65f, edge)
            val right = PsychometricMathEngine.probabilityAtDifficulty(65f, edge + 0.0001f)
            assertTrue(kotlin.math.abs(left - at) < 0.001f)
            assertTrue(kotlin.math.abs(right - at) < 0.001f)
        }
    }

    @Test
    fun response_time_labels_follow_item_difficulty() {
        assertEquals(
            AutomaticityClassification.FAST_CORRECT_RESPONSE,
            PsychometricMathEngine.classifyAutomaticity(true, 4_500L, 1)
        )
        assertEquals(
            AutomaticityClassification.LONG_RESPONSE_TIME,
            PsychometricMathEngine.classifyAutomaticity(true, 12_500L, 2)
        )
    }

    @Test
    fun repeated_scored_responses_raise_mastery_and_reduce_uncertainty() {
        var mastery = 50f
        var sigma = 22f
        repeat(8) {
            val posterior = PsychometricMathEngine.computeBayesian3PlUpdate(
                priorMastery = mastery,
                priorSigma = sigma,
                currentTier = 2,
                recentStreak = it,
                itemDifficulty = 2,
                isAiSurgical = false,
                isCorrect = true,
                responseTimeMs = 4_800L
            )
            mastery = posterior.updatedMastery
            sigma = posterior.updatedSigma
        }
        assertTrue("Repeated scored evidence should improve mastery", mastery > 50f)
        assertTrue("Repeated scored evidence should reduce uncertainty", sigma < 22f)
    }

    @Test
    fun incorrect_scored_evidence_can_lower_mastery() {
        val posterior = PsychometricMathEngine.computeBayesian3PlUpdate(
            priorMastery = 72f,
            priorSigma = 14f,
            currentTier = 3,
            recentStreak = 0,
            itemDifficulty = 1,
            isAiSurgical = false,
            isCorrect = false,
            responseTimeMs = 500L
        )

        assertEquals(AutomaticityClassification.RAPID_INCORRECT_RESPONSE, posterior.automaticity)
        assertTrue(posterior.updatedMastery < 72f)
    }

    @Test
    fun low_probability_correct_response_is_weaker_evidence_than_an_easy_success() {
        fun update(difficulty: Int) = PsychometricMathEngine.computeBayesian3PlUpdate(
            priorMastery = 25f,
            priorSigma = 18f,
            currentTier = 2,
            recentStreak = 0,
            itemDifficulty = difficulty,
            isAiSurgical = false,
            isCorrect = true,
            responseTimeMs = 600L
        )

        val luckyHardCorrect = update(difficulty = 4)
        val expectedEasyCorrect = update(difficulty = 1)

        assertTrue(luckyHardCorrect.updatedMastery < expectedEasyCorrect.updatedMastery)
        assertTrue(luckyHardCorrect.updatedMastery - 25f < 5f)
    }

    // ── Tier-movement choke point (challenge gate) ──────────────────────────
    //
    // Every promotion path must route through PsychometricMathEngine.gateTierMovement.
    // These tests pin the policy contract itself: streaks 0..3, high mastery with no
    // streak, and speed invariance (identical answers at different speeds).

    @Test
    fun promotion_requires_three_consecutive_correct_answers() {
        // A streak of 0, 1 or 2 can never promote — no matter how high the target tier.
        for (streak in 0..PsychometricMathEngine.CHALLENGE_CHECK_STREAK - 1) {
            for (target in 1..4) {
                assertEquals(
                    "streak=$streak must not promote toward tier $target",
                    2,
                    PsychometricMathEngine.gateTierMovement(
                        currentTier = 2, targetTier = target, recentStreak = streak, correctEvidence = true
                    )
                )
            }
        }
        // Reaching the streak promotes exactly one tier.
        assertEquals(
            3,
            PsychometricMathEngine.gateTierMovement(
                currentTier = 2, targetTier = 4, recentStreak = PsychometricMathEngine.CHALLENGE_CHECK_STREAK, correctEvidence = true
            )
        )
    }

    @Test
    fun promotion_moves_at_most_one_tier_per_decision() {
        for (target in 3..4) {
            assertEquals(
                "target=$target must promote at most one tier above current",
                3,
                PsychometricMathEngine.gateTierMovement(
                    currentTier = 2, targetTier = target, recentStreak = PsychometricMathEngine.CHALLENGE_CHECK_STREAK, correctEvidence = true
                )
            )
        }
        // A target at or below the current tier never moves the tier on a correct answer.
        for (target in 1..2) {
            assertEquals(
                2,
                PsychometricMathEngine.gateTierMovement(
                    currentTier = 2, targetTier = target, recentStreak = PsychometricMathEngine.CHALLENGE_CHECK_STREAK, correctEvidence = true
                )
            )
        }
    }

    @Test
    fun correct_answer_is_never_demoted() {
        for (streak in 0..PsychometricMathEngine.CHALLENGE_CHECK_STREAK + 2) {
            for (target in 1..4) {
                val result = PsychometricMathEngine.gateTierMovement(
                    currentTier = 3, targetTier = target, recentStreak = streak, correctEvidence = true
                )
                assertTrue("correct answer must not demote: streak=$streak target=$target -> $result", result >= 3)
            }
        }
    }

    @Test
    fun high_mastery_without_streak_cannot_promote() {
        // selectDifficultyTier may want tier 4 for a high-mastery, low-sigma learner,
        // but without CHALLENGE_CHECK_STREAK consecutive correct answers the gate holds.
        val target = PsychometricMathEngine.selectDifficultyTier(
            mastery = 96f, sigma = 5f, currentTier = 2
        )
        assertEquals(4, target)
        assertEquals(
            2,
            PsychometricMathEngine.gateTierMovement(
                currentTier = 2, targetTier = target, recentStreak = 0, correctEvidence = true
            )
        )
    }

    @Test
    fun response_speed_never_grants_or_blocks_promotion() {
        // Identical answers at very different speeds must produce identical tiers:
        // mastery, sigma and the tier decision are speed-invariant; only fluencySignal
        // may differ.
        val fast = PsychometricMathEngine.computeBayesian3PlUpdate(
            priorMastery = 88f, priorSigma = 8f, currentTier = 2, recentStreak = 0,
            itemDifficulty = 2, isAiSurgical = false, isCorrect = true, responseTimeMs = 2_000L
        )
        val slow = PsychometricMathEngine.computeBayesian3PlUpdate(
            priorMastery = 88f, priorSigma = 8f, currentTier = 2, recentStreak = 0,
            itemDifficulty = 2, isAiSurgical = false, isCorrect = true, responseTimeMs = 60_000L
        )
        assertEquals("tier decision must be speed-invariant", fast.updatedTier, slow.updatedTier)
        assertEquals("mastery point estimate must be speed-invariant", fast.updatedMastery, slow.updatedMastery, 0.0001f)
    }

    @Test
    fun retrievability_uses_the_persisted_review_time_at_the_fitted_retention_target() {
        val previousTarget = PsychometricMathEngine.targetRetention
        try {
            val stabilityDays = 10f
            PsychometricMathEngine.targetRetention = 0.95f
            // The scheduler's interval is S*81/19*(R^-2 - 1); at that due date the
            // retrievability curve must read the fitted R, not a fixed 0.90.
            val intervalDays = stabilityDays * (81f / 19f) * (0.95f.pow(-2f) - 1f)
            val now = 1_000L * 86_400_000L
            val state = SrsCardStateEntity(
                cardId = "fitted_retention",
                stabilityDays = stabilityDays,
                difficulty = 5f,
                repetitions = 3,
                lapses = 0,
                nextReviewAt = now,
                lastQuality = 3,
                lastReviewedAt = now - (intervalDays * 86_400_000f).toLong()
            )
            val r = PsychometricMathEngine.computeCustomSrsRetrievability(state, now)
            assertEquals("due-date retrievability must match the fitted target", 0.95f, r, 0.01f)
            assertTrue(
                "urgency must use the >=0.91 band at R=0.95",
                PsychometricMathEngine.computeCustomSrsUrgency(state, r) < 30f
            )

            // Legacy rows (lastReviewedAt == 0) keep the old reconstruction, where
            // nextReviewAt - stabilityDays is the inferred review time: r=0.90 at S.
            val legacy = state.copy(lastReviewedAt = 0L, nextReviewAt = now)
            assertEquals(0.90f, PsychometricMathEngine.computeCustomSrsRetrievability(legacy, now), 0.01f)
        } finally {
            PsychometricMathEngine.targetRetention = previousTarget
        }
    }

    @Test
    fun seededProperty_correctEvidenceNeverDecreasesMasteryAcrossValidInputs() {
        val random = kotlin.random.Random(0xC1A11L)
        repeat(1_000) { sample ->
            var mastery = random.nextFloat() * 84f + 15f
            var sigma = random.nextFloat() * 22f + 4.5f
            val difficulty = random.nextInt(1, 5)
            repeat(8) { streak ->
                val posterior = PsychometricMathEngine.computeBayesian3PlUpdate(
                    priorMastery = mastery,
                    priorSigma = sigma,
                    currentTier = random.nextInt(1, 5),
                    recentStreak = streak,
                    itemDifficulty = difficulty,
                    isAiSurgical = false,
                    isCorrect = true,
                    responseTimeMs = random.nextLong(1_000L, 40_001L)
                )
                assertTrue(
                    "Correct scored evidence must be mastery-monotonic (sample=$sample, pass=$streak, before=$mastery, after=${posterior.updatedMastery})",
                    posterior.updatedMastery + 0.0001f >= mastery
                )
                assertTrue("Mastery must remain within the calibrated range", posterior.updatedMastery in 15f..99f)
                assertTrue("Posterior uncertainty must remain bounded", posterior.updatedSigma in 4.5f..26f)
                mastery = posterior.updatedMastery
                sigma = posterior.updatedSigma
            }
        }
    }

    @Test
    fun seededProperty_retrievabilityNeverIncreasesAsElapsedTimeGrows() {
        val random = kotlin.random.Random(0x5A5L)
        val dayMs = 86_400_000L
        repeat(1_000) { sample ->
            val stability = random.nextFloat() * 119.85f + 0.15f
            val reviewAt = random.nextLong(10_000_000L, 5_000_000_000L)
            val state = SrsCardStateEntity(
                cardId = "property-card-" + sample,
                stabilityDays = stability,
                difficulty = random.nextFloat() * 9f + 1f,
                repetitions = random.nextInt(0, 20),
                lapses = random.nextInt(0, 5),
                nextReviewAt = reviewAt + (stability * dayMs).toLong(),
                lastQuality = random.nextInt(1, 5),
                lastReviewedAt = reviewAt
            )
            val elapsedDays = listOf(0L, 1L, 2L, 7L, 14L, 30L, 90L, 365L)
            val values = elapsedDays.map { elapsed ->
                PsychometricMathEngine.computeCustomSrsRetrievability(state, reviewAt + elapsed * dayMs)
            }
            values.zipWithNext().forEachIndexed { index, (earlier, later) ->
                assertTrue(
                    "Retrievability must not increase with time (sample=$sample, day=${elapsedDays[index + 1]}, earlier=$earlier, later=$later)",
                    later <= earlier + 0.000001f
                )
            }
            assertTrue("Retrievability must stay inside its documented clamp", values.all { it in 0.05f..1.0f })
        }
    }

    @Test
    fun urgency_is_continuous_across_band_edges() {
        val state = SrsCardStateEntity(
            cardId = "urgency-continuity",
            stabilityDays = 2.4f,
            difficulty = 5f,
            repetitions = 3,
            lapses = 0,
            nextReviewAt = 0L,
            lastQuality = 3,
            lastReviewedAt = 0L
        )
        // D-07: anchors preserved from the old band values at the edges.
        assertEquals(72f, PsychometricMathEngine.computeCustomSrsUrgency(state, 0.75f), 0.01f)
        assertEquals(46.8f, PsychometricMathEngine.computeCustomSrsUrgency(state, 0.91f), 0.01f)
        assertEquals(16f, PsychometricMathEngine.computeCustomSrsUrgency(state, 0.96f), 0.01f)
        assertEquals(3f, PsychometricMathEngine.computeCustomSrsUrgency(state, 1.0f), 0.01f)
        // No step at any edge: the old table jumped ~22 points at r = 0.91.
        for (edge in listOf(0.75f, 0.91f, 0.96f)) {
            val below = PsychometricMathEngine.computeCustomSrsUrgency(state, edge - 0.0001f)
            val above = PsychometricMathEngine.computeCustomSrsUrgency(state, edge + 0.0001f)
            assertTrue(
                "urgency must be continuous at r=$edge (below=$below, above=$above)",
                kotlin.math.abs(below - above) < 0.5f
            )
        }
        // The lapse term is uniform: +20 for 2 lapses at every retrievability.
        val lapsed = state.copy(lapses = 2)
        for (r in listOf(0.5f, 0.8f, 0.95f)) {
            assertEquals(
                20f,
                PsychometricMathEngine.computeCustomSrsUrgency(lapsed, r) -
                    PsychometricMathEngine.computeCustomSrsUrgency(state, r),
                0.01f
            )
        }
    }

    @Test
    fun stability_does_not_balloon_on_a_good_review_at_full_retrievability() {
        val now = 1_000L * 86_400_000L
        val state = SrsCardStateEntity(
            cardId = "fresh-card",
            stabilityDays = 2.4f,
            difficulty = 5f,
            repetitions = 3,
            lapses = 0,
            nextReviewAt = now,
            lastQuality = 3,
            lastReviewedAt = now
        )
        // D-08: a just-reviewed card reads R = 1; the old 0.18 gain floor made
        // stability grow ~3.9x on a Good review here.
        val rNow = PsychometricMathEngine.computeCustomSrsRetrievability(state, now)
        assertTrue("setup: a just-reviewed card must read R~=1 (was $rNow)", rNow > 0.99f)
        val next = PsychometricMathEngine.computeCustomSrsNextState(state, 3, now)
        val ratio = next.stabilityDays / state.stabilityDays
        assertTrue("stability must not grow ~3.9x on a Good review at R~=1 (ratio=$ratio)", ratio < 1.5f)
    }
}
