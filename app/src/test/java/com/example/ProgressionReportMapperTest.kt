package com.example

import com.example.data.local.ErrorPatternEntity
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.ProgressionReportMapper
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pins the Room → engine mapping, including what must be dropped, not guessed. */
class ProgressionReportMapperTest {

    private fun observation(
        taskType: String,
        skillId: String? = null,
        score: Int? = 70,
        valid: Boolean = true,
        confidence: Float = 0.8f,
    ) = LearningObservationEntity(
        observationId = "obs-$taskType-$score-$skillId",
        sessionId = "s1",
        taskType = taskType,
        itemVersion = "v1",
        pillarId = null,
        scorePercent = score,
        dimensionsJson = "{}",
        rawEvidenceJson = "{}",
        evaluatorVersion = "test-1",
        confidence = confidence,
        isValid = valid,
        validityReason = null,
        promptId = null,
        recordingUri = null,
        createdAt = 1_700_000_000_000L,
        skillId = skillId,
    )

    @Test
    fun taskTypesMapToTheirSkillDomains() {
        assertEquals(C1SkillDomain.RETENTION, ProgressionReportMapper.skillFor("DELAYED_RECALL", null))
        assertEquals(C1SkillDomain.TRANSFER, ProgressionReportMapper.skillFor("MEDIATION", null))
        assertEquals(C1SkillDomain.GRAMMAR, ProgressionReportMapper.skillFor("precision", null))
        assertNull("unknown task type must not be guessed into a skill", ProgressionReportMapper.skillFor("UNKNOWN", null))
    }

    @Test
    fun explicitSkillIdWinsOverTheTaskTypeFallback() {
        assertEquals(
            C1SkillDomain.SPEAKING,
            ProgressionReportMapper.skillFor("DELAYED_RECALL", "SPEAKING")
        )
        assertEquals(
            C1SkillDomain.SPEAKING,
            ProgressionReportMapper.skillFor("DELAYED_RECALL", "speaking")
        )
        // An unknown skill id must not win — the task-type fallback applies.
        assertEquals(
            C1SkillDomain.RETENTION,
            ProgressionReportMapper.skillFor("DELAYED_RECALL", "PRODUCE")
        )
    }

    @Test
    fun invalidOrUnscoredObservationsAreDropped() {
        val inputs = ProgressionReportMapper.toEngineInputs(
            observations = listOf(
                observation("QUIZ", score = 70),
                observation("QUIZ", score = null),
                observation("QUIZ", score = 50, valid = false),
            ),
            errorPatterns = emptyList(),
            nowMs = 1_800_000_000_000L,
        )

        assertEquals(1, inputs.observations.size)
        assertEquals(70, inputs.observations.single().scorePercent)
    }

    @Test
    fun remediationCountsBecomeEvenlySpreadWindowEvents() {
        val pattern = ErrorPatternEntity(
            archetypeId = "WORD_ORDER",
            errorCount = 7,
            remediationCount = 4,
            lastTriggeredAt = 1_750_000_000_000L,
        )
        val inputs = ProgressionReportMapper.toEngineInputs(
            observations = emptyList(),
            errorPatterns = listOf(pattern),
            nowMs = 1_800_000_000_000L,
        )

        assertEquals(4, inputs.remediationEvents.size)
        assertTrue("events spread backwards from lastTriggeredAt, never into the future",
            inputs.remediationEvents.all { it.atMs <= pattern.lastTriggeredAt })
    }
}
