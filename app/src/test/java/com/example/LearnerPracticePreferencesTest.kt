package com.example

import com.example.domain.engine.*
import com.example.domain.model.C1Pillar
import org.junit.Assert.*
import org.junit.Test

/** Instinct, 2026-11-23: preferences must affect behavior without breaking connected learning. */
class LearnerPracticePreferencesTest {
    private fun beat(id: String, type: DailyBeatType) = DailySessionBeat(
        id, 1, type, id, "test", 2, C1Pillar.NOMEN_VERB
    )

    @Test fun speakingFocusMovesSpeakingAheadWithoutDroppingPractice() {
        val queue = listOf(beat("vocab", DailyBeatType.SRS_VOCAB_BURST), beat("speak", DailyBeatType.SPONTANEOUS_SPEAKING))
        val ordered = LearnerPracticePreferences(speakingIntensity = "Fokus Sprechen").orderOptionalPractice(queue)
        assertEquals(listOf("speak", "vocab"), ordered.map { it.id })
        assertEquals(listOf(1, 2), ordered.map { it.sectorNumber })
    }

    @Test fun preferredFormatAffectsOptionalPracticeOrder() {
        val queue = listOf(beat("media", DailyBeatType.NATIVE_MEDIA_IMMERSION), beat("visual", DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT))
        assertEquals("visual", LearnerPracticePreferences(preferredFormats = setOf("Infografik")).orderOptionalPractice(queue).first().id)
    }

    @Test fun connectedLessonOrderNeverChanges() {
        val queue = listOf(beat("read", DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT).copy(authenticLessonId = "lesson"), beat("speak", DailyBeatType.SPONTANEOUS_SPEAKING))
        assertEquals(queue, LearnerPracticePreferences(speakingIntensity = "Fokus Sprechen").orderOptionalPractice(queue))
    }

    @Test fun weeklyCadenceControlsOnlyEarlyReviewEligibility() {
        val policy = LearnerPracticePreferences(reviewFrequencyDays = 7)
        assertFalse(policy.includeUpcomingReview(1_000, 86_401_000))
        assertTrue(policy.includeUpcomingReview(1_000, 604_801_000))
        assertTrue(policy.includeUpcomingReview(0, 1_000))
    }

    @Test fun feedbackPolicyChangesDepthButNeverAssessmentSchema() {
        val compact = LearnerPracticePreferences(feedbackIntensity = "Kompakt").feedbackInstruction()
        val detailed = LearnerPracticePreferences(feedbackIntensity = "Rigoros").feedbackInstruction()
        assertNotEquals(compact, detailed)
        assertTrue(compact.contains("two"))
        assertTrue(detailed.contains("assessment fields"))
    }
}
