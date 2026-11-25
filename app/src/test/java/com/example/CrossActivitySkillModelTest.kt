package com.example

import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.AdaptiveRemediationPlanner
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Cross-activity learner model: evidence recorded by every activity (quiz, reading,
 * listening, speaking, writing, vocabulary production/recall, transfer, retention)
 * must roll up into the matching skill-domain snapshot, so that skills are tracked
 * independently of the activity that produced them (MASTER-SPEC §23.2/23.3).
 */
class CrossActivitySkillModelTest {

    private fun observation(
        id: String,
        taskType: String,
        pillarId: String? = null,
        score: Int = 80,
        skillId: String? = null,
        confidence: Float = 1f
    ) = LearningObservationEntity(
        observationId = id,
        sessionId = "session-$id",
        taskType = taskType,
        itemVersion = "v1",
        pillarId = pillarId,
        scorePercent = score,
        dimensionsJson = "{}",
        rawEvidenceJson = "{}",
        evaluatorVersion = "test-evaluator-v1",
        confidence = confidence,
        isValid = true,
        validityReason = null,
        promptId = null,
        recordingUri = null,
        createdAt = 1_000L,
        skillId = skillId
    )

    @Test
    fun observationsFromEveryActivityRollUpIntoTheRightSkill() {
        val snapshots = AdaptiveRemediationPlanner.summarize(
            listOf(
                observation("q1", "QUIZ", pillarId = "KONJUNKTIV"),
                observation("r1", "READING_COMPREHENSION"),
                observation("l1", "PODCAST_COMPREHENSION"),
                observation("s1", "PHONEME_PRONUNCIATION"),
                observation("w1", "WRITING"),
                observation("v1", "VOCABULARY_PRODUCTION"),
                observation("v2", "VOCABULARY_CUED_RECALL"),
                observation("t1", "DELAYED_TRANSFER"),
                observation("d1", "DELAYED_RECALL")
            )
        ).associateBy { it.skill }

        assertEquals(C1SkillDomain.GRAMMAR, snapshots.getValue(C1SkillDomain.GRAMMAR).skill)
        assertEquals(1, snapshots.getValue(C1SkillDomain.GRAMMAR).assessmentCount)
        assertEquals(1, snapshots.getValue(C1SkillDomain.READING).assessmentCount)
        assertEquals(1, snapshots.getValue(C1SkillDomain.LISTENING).assessmentCount)
        assertEquals(1, snapshots.getValue(C1SkillDomain.SPEAKING).assessmentCount)
        assertEquals(1, snapshots.getValue(C1SkillDomain.WRITING).assessmentCount)
        assertEquals(2, snapshots.getValue(C1SkillDomain.VOCABULARY).assessmentCount)
        assertEquals(1, snapshots.getValue(C1SkillDomain.TRANSFER).assessmentCount)
        assertEquals(1, snapshots.getValue(C1SkillDomain.RETENTION).assessmentCount)
    }

    @Test
    fun explicitSkillIdOverridesTheTaskTypeFallback() {
        val snapshots = AdaptiveRemediationPlanner.summarize(
            listOf(
                observation("m1", "SOME_FUTURE_ACTIVITY", skillId = "SPEAKING", score = 90)
            )
        ).associateBy { it.skill }

        assertEquals(1, snapshots.getValue(C1SkillDomain.SPEAKING).assessmentCount)
        assertEquals(90, snapshots.getValue(C1SkillDomain.SPEAKING).averageScorePercent)
    }

    @Test
    fun vocabularySelfReviewEvidenceIsExcludedFromScoredModel() {
        val snapshots = AdaptiveRemediationPlanner.summarize(
            listOf(
                LearningObservationEntity(
                    observationId = "saved-word-review:x",
                    sessionId = null,
                    taskType = "PERSONAL_VOCAB_SELF_REVIEW",
                    itemVersion = "w1",
                    pillarId = null,
                    scorePercent = null,
                    dimensionsJson = "{}",
                    rawEvidenceJson = "{}",
                    evaluatorVersion = "self-report-v1",
                    confidence = 0f,
                    isValid = false,
                    validityReason = "Self-rated recall, not independently assessed",
                    promptId = "w1",
                    recordingUri = null,
                    createdAt = 1_000L,
                    skillId = "VOCABULARY"
                )
            )
        ).associateBy { it.skill }

        assertTrue(snapshots.getValue(C1SkillDomain.VOCABULARY).assessmentCount == 0)
        assertEquals(null, snapshots.getValue(C1SkillDomain.VOCABULARY).averageScorePercent)
    }

    @Test
    fun sameEvidenceFeedsEveryDomainIndependentlyOfSessionBoundaries() {
        // Two different sessions contribute to the same skill; the snapshot must
        // aggregate across the session boundary (cross-activity requirement).
        val a = observation("a1", "PHONEME_PRONUNCIATION", score = 60)
        val b = observation("b1", "PHONEME_PRONUNCIATION", score = 80)
        assertTrue(a.sessionId != b.sessionId)
        val snapshot = AdaptiveRemediationPlanner.summarize(listOf(a, b))
            .first { it.skill == C1SkillDomain.SPEAKING }
        assertEquals(2, snapshot.assessmentCount)
        assertEquals(70, snapshot.averageScorePercent)
    }
}
