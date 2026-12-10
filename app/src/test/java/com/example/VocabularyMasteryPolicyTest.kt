package com.example

import com.example.data.local.LearningObservationEntity
import com.example.data.local.SrsCardStateEntity
import com.example.domain.vocabulary.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Instinct, 2026-11-23. Independent evidence and exact priority order. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class VocabularyMasteryPolicyTest {
    private val day = 86_400_000L
    private fun evidence(id: String, context: String, at: Long, natural: Int = 90, valid: Boolean = true) = LearningObservationEntity(
        id, null, "VOCABULARY_PRODUCTION", "word", null, 85, "{\"grammar\":85}",
        JSONObject().put("response", "Eine eigenständige Antwort im Kontext.").put("contextId", context)
            .put("assisted", false).put("naturalnessScore", natural).toString(),
        "test-rubric", 0.9f, valid, null, "word", null, at, "VOCABULARY"
    )
    @Test fun savingIsNotMasteryAndInvalidEvidenceDoesNotProveUsage() {
        assertEquals(VocabularyMasteryStage.NEW, VocabularyMasteryPolicy.stage("word", emptyList(), day))
        assertEquals(VocabularyMasteryStage.NEW, VocabularyMasteryPolicy.stage("word", listOf(evidence("a", "work", day, valid = false)), day))
    }
    @Test fun productionNeedsMultipleContextsAndDelayedRetention() {
        val a = evidence("a", "work", day)
        assertEquals(VocabularyMasteryStage.USED_CORRECTLY, VocabularyMasteryPolicy.stage("word", listOf(a), day))
        val b = evidence("b", "debate", 2 * day)
        assertEquals(VocabularyMasteryStage.USED_NATURALLY, VocabularyMasteryPolicy.stage("word", listOf(a, b), 2 * day))
        val c = evidence("c", "friends", 9 * day)
        assertEquals(VocabularyMasteryStage.RETAINED, VocabularyMasteryPolicy.stage("word", listOf(a, b, c), 9 * day))
        assertNotEquals(VocabularyMasteryStage.RETAINED, VocabularyMasteryPolicy.stage("word", listOf(a, b, c), 45 * day))
    }
    @Test fun repeatedSameContextAndLowNaturalnessCannotProveNaturalUse() {
        val repeated = listOf(evidence("a", "work", day), evidence("b", "work", 10 * day))
        assertEquals(VocabularyMasteryStage.USED_CORRECTLY, VocabularyMasteryPolicy.stage("word", repeated, 10 * day))
        assertEquals(VocabularyMasteryStage.USED_CORRECTLY, VocabularyMasteryPolicy.stage("word", listOf(evidence("a", "x", day, 60), evidence("b", "y", 10 * day, 60)), 10 * day))
    }
    @Test fun selfRatingsAndUnrelatedWordsNeverEstablishProduction() {
        val event = evidence("a", "work", day).copy(taskType = "SRS_RECALL", evaluatorVersion = "local-srs-v1")
        assertEquals(VocabularyMasteryStage.RECOGNIZED, VocabularyMasteryPolicy.stage("word", listOf(event), day))
        assertEquals(VocabularyMasteryStage.NEW, VocabularyMasteryPolicy.stage("other", listOf(evidence("a", "work", day)), day))
    }
    @Test fun priorityUsesExactSpecOrder() {
        val upcoming = SrsCardStateEntity("x", 2f, 3f, 1, 0, 10 * day, 3, day)
        val now = 2 * day
        assertEquals(0, VocabularyMasteryPolicy.reviewTier(upcoming.copy(nextReviewAt = day), true, true, now))
        assertEquals(1, VocabularyMasteryPolicy.reviewTier(upcoming.copy(lapses = 2), true, true, now))
        assertEquals(2, VocabularyMasteryPolicy.reviewTier(upcoming, true, true, now))
        assertEquals(3, VocabularyMasteryPolicy.reviewTier(upcoming, false, true, now))
        assertEquals(4, VocabularyMasteryPolicy.reviewTier(upcoming, false, false, now))
        assertEquals(5, VocabularyMasteryPolicy.reviewTier(null, false, false, now))
    }

    @Test fun delayedRecallRequiresARealGapAndNoAnswerInCue() {
        assertFalse(VocabularyMasteryPolicy.delayedRecallEligible(0, "consider", "in Betracht ziehen", 10 * day))
        assertFalse(VocabularyMasteryPolicy.delayedRecallEligible(day, "consider", "in Betracht ziehen", 2 * day))
        assertTrue(VocabularyMasteryPolicy.delayedRecallEligible(day, "consider", "in Betracht ziehen", 3 * day))
        assertFalse(VocabularyMasteryPolicy.delayedRecallEligible(day, "in Betracht ziehen means consider", "in Betracht ziehen", 4 * day))
    }
    @Test fun delayedRecallEvidenceReachesRecallNotProduction() {
        val recalled = evidence("recall", "recall", 4 * day).copy(taskType = "VOCABULARY_RECALL")
        assertEquals(VocabularyMasteryStage.RECALLED, VocabularyMasteryPolicy.stage("word", listOf(recalled), 4 * day))
        assertNotEquals(VocabularyMasteryStage.RECALLED, VocabularyMasteryPolicy.stage("word", listOf(recalled.copy(isValid = false)), 4 * day))
    }

    @Test fun masteredNotDueCardsDropBelowUpcomingReviewsButDueCardsStillWin() {
        val upcoming = SrsCardStateEntity("x", 2f, 3f, 1, 0, 10 * day, 3, day)
        val now = 2 * day
        assertEquals(
            "A mastered, not-yet-due card must not outrank new or weak language",
            5,
            VocabularyMasteryPolicy.reviewTier(upcoming, false, false, now, VocabularyMasteryStage.RETAINED)
        )
        assertEquals(
            "A genuinely due mastered card is still reviewed first",
            0,
            VocabularyMasteryPolicy.reviewTier(
                upcoming.copy(nextReviewAt = day), true, true, now, VocabularyMasteryStage.RETAINED
            )
        )
        assertEquals(
            "A mastered card with a recurring error remains urgent",
            2,
            VocabularyMasteryPolicy.reviewTier(upcoming, true, false, now, VocabularyMasteryStage.RETAINED)
        )
    }
}
