package com.example

import com.example.domain.engine.LearningEvidenceEventType
import com.example.domain.engine.LearningEvidenceRules
import com.example.domain.engine.NonBinaryEvidence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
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
    fun delayed_transfer_is_classified_separately_from_recognition() {
        val richness = LearningEvidenceRules.classifyRich(
            "DELAYED_TRANSFER",
            isValid = true,
            scorePercent = 85,
            assisted = false
        )

        assertEquals(LearningEvidenceEventType.TRANSFER_DEMONSTRATION, richness.eventType)
        assertTrue(richness.contributesToMastery)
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

    @Test
    fun automaticity_demonstration_detected_from_rich_evidence() {
        val evidenceJson = LearningEvidenceRules.buildRawEvidence(
            responseTimeMs = 3500L,
            automaticityIndex = 0.9f,
            confidenceRating = 0.85f
        )
        val eventType = LearningEvidenceRules.classify("QUIZ", true, 90, assisted = false, evidenceJson)
        assertEquals(LearningEvidenceEventType.AUTOMATICITY_DEMONSTRATION, eventType)
        assertTrue(LearningEvidenceRules.contributesToMastery(eventType))
    }

    @Test
    fun hesitation_pattern_detected_from_rich_evidence() {
        val evidenceJson = LearningEvidenceRules.buildRawEvidence(
            responseTimeMs = 15000L,
            hesitationCount = 3,
            hesitationMarkers = listOf("ähm", "also", "ähm"),
            automaticityIndex = 0.3f,
            confidenceRating = 0.5f
        )
        val eventType = LearningEvidenceRules.classify("QUIZ", true, 60, assisted = false, evidenceJson)
        assertEquals(LearningEvidenceEventType.HESITATION_PATTERN, eventType)
        assertFalse(LearningEvidenceRules.contributesToMastery(eventType))
    }

    @Test
    fun self_correction_detected_from_rich_evidence() {
        val evidenceJson = LearningEvidenceRules.buildRawEvidence(
            responseTimeMs = 8000L,
            selfCorrectionCount = 2,
            selfCorrectionTypes = listOf("grammar", "register"),
            automaticityIndex = 0.6f,
            confidenceRating = 0.7f
        )
        val eventType = LearningEvidenceRules.classify("QUIZ", true, 75, assisted = false, evidenceJson)
        assertEquals(LearningEvidenceEventType.SELF_CORRECTION, eventType)
    }

    @Test
    fun translation_risk_detected_from_long_rt_low_automaticity() {
        val evidenceJson = LearningEvidenceRules.buildRawEvidence(
            responseTimeMs = 18000L,
            automaticityIndex = 0.2f,
            confidenceRating = 0.4f
        )
        val nonBinary = NonBinaryEvidence.fromRawEvidence(evidenceJson)
        assertTrue(nonBinary.hasTranslationRisk())
    }

    @Test
    fun evidence_weight_adjusted_for_non_binary_signals() {
        val autoEvidence = LearningEvidenceRules.buildRawEvidence(automaticityIndex = 0.9f)
        val autoNonBinary = NonBinaryEvidence.fromRawEvidence(autoEvidence)
        assertTrue(autoNonBinary.evidenceWeight() > 1.2f)

        val hesitationEvidence = LearningEvidenceRules.buildRawEvidence(hesitationCount = 3)
        val hesitationNonBinary = NonBinaryEvidence.fromRawEvidence(hesitationEvidence)
        assertTrue(hesitationNonBinary.evidenceWeight() < 1.0f)

        val correctionEvidence = LearningEvidenceRules.buildRawEvidence(selfCorrectionCount = 2)
        val correctionNonBinary = NonBinaryEvidence.fromRawEvidence(correctionEvidence)
        assertTrue(correctionNonBinary.evidenceWeight() > 1.0f)
    }

    @Test
    fun classify_rich_returns_evidence_richness() {
        val evidenceJson = LearningEvidenceRules.buildRawEvidence(
            responseTimeMs = 4000L,
            automaticityIndex = 0.85f,
            confidenceRating = 0.8f
        )
        val richness = LearningEvidenceRules.classifyRich("QUIZ", true, 88, assisted = false, evidenceJson)
        assertEquals(LearningEvidenceEventType.AUTOMATICITY_DEMONSTRATION, richness.eventType)
        assertTrue(richness.contributesToMastery)
        assertTrue(richness.masteryContribution > 1.0f)
        assertNotNull(richness.nonBinary)
    }

    @Test
    fun malformed_evidence_json_throws_instead_of_silently_returning_empty() {
        // Well-formed (including empty) JSON still parses; only corrupt records throw.
        assertEquals(NonBinaryEvidence(), NonBinaryEvidence.fromRawEvidence("{}"))
        listOf("{not json", "", "[1, 2]", """{"responseTimeMs": "not-a-number"}""").forEach { badJson ->
            try {
                NonBinaryEvidence.fromRawEvidence(badJson)
                fail("Expected IllegalArgumentException for malformed evidence JSON: $badJson")
            } catch (e: IllegalArgumentException) {
                assertTrue(e.message!!.contains("Corrupt non-binary evidence"))
            }
        }
    }

    @Test
    fun classify_propagates_malformed_evidence_json() {
        try {
            LearningEvidenceRules.classify("QUIZ", true, 90, assisted = false, "{not json")
            fail("Expected IllegalArgumentException for malformed evidence JSON")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("Corrupt non-binary evidence"))
        }
    }

    @Test
    fun analyze_hesitation_pattern_returns_dominant_marker() {
        val markers = listOf("ähm", "also", "ähm", "eigentlich", "ähm")
        val analysis = LearningEvidenceRules.analyzeHesitationPattern(markers)
        assertNotNull(analysis)
        assertTrue(analysis!!.contains("ähm"))
    }

    @Test
    fun analyze_self_correction_returns_categories() {
        val types = listOf("grammar", "register", "grammar")
        val analysis = LearningEvidenceRules.analyzeSelfCorrection(types)
        assertNotNull(analysis)
        assertTrue(analysis!!.contains("grammar"))
        assertTrue(analysis!!.contains("register"))
    }
}
