package com.example

import com.example.domain.engine.LearningEvidenceEventType
import com.example.domain.engine.LearningEvidenceRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningEvidenceRulesTest {
    @Test
    fun exposure_and_assisted_or_unscored_responses_are_practice_only() {
        assertEquals(
            LearningEvidenceEventType.EXPOSURE,
            LearningEvidenceRules.classify("EXPOSURE", false, null, assisted = false)
        )
        assertEquals(
            LearningEvidenceEventType.PRACTICE,
            LearningEvidenceRules.classify("QUIZ", true, 100, assisted = true)
        )
        assertEquals(
            LearningEvidenceEventType.PRACTICE,
            LearningEvidenceRules.classify("QUIZ", false, null, assisted = false)
        )
        assertFalse(LearningEvidenceRules.contributesToMastery(LearningEvidenceEventType.EXPOSURE))
        assertFalse(LearningEvidenceRules.contributesToMastery(LearningEvidenceEventType.PRACTICE))
    }

    @Test
    fun only_unassisted_scored_recognition_and_delayed_recall_contribute_to_mastery() {
        assertEquals(
            LearningEvidenceEventType.RECOGNITION,
            LearningEvidenceRules.classify("QUIZ", true, 80, assisted = false)
        )
        assertEquals(
            LearningEvidenceEventType.DELAYED_RECALL,
            LearningEvidenceRules.classify("DELAYED_RECALL", true, 80, assisted = false)
        )
        assertTrue(LearningEvidenceRules.contributesToMastery(LearningEvidenceEventType.RECOGNITION))
        assertTrue(LearningEvidenceRules.contributesToMastery(LearningEvidenceEventType.DELAYED_RECALL))
    }

    @Test
    fun delayed_recall_requires_a_real_elapsed_48_hour_gap() {
        val lastReviewedAt = 1_000_000L
        assertFalse(
            LearningEvidenceRules.isDelayedRecall(
                lastReviewedAt,
                lastReviewedAt + LearningEvidenceRules.DELAYED_RECALL_GAP_MS - 1
            )
        )
        assertTrue(
            LearningEvidenceRules.isDelayedRecall(
                lastReviewedAt,
                lastReviewedAt + LearningEvidenceRules.DELAYED_RECALL_GAP_MS
            )
        )
        assertFalse(LearningEvidenceRules.isDelayedRecall(null, 9_000_000L))
        assertFalse(LearningEvidenceRules.isDelayedRecall(lastReviewedAt, lastReviewedAt - 1))
    }
}
