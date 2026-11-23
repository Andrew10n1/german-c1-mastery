package com.example

import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.ProficiencyTrendEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ProficiencyTrendEngineTest {
    private fun obs(score: Int?, daysAgo: Int, valid: Boolean = true) = LearningObservationEntity(
        observationId = "o_${score}_$daysAgo",
        sessionId = null,
        taskType = "QUIZ",
        itemVersion = "v1",
        pillarId = null,
        scorePercent = score,
        dimensionsJson = "{}",
        rawEvidenceJson = "{}",
        evaluatorVersion = "v1",
        confidence = 1f,
        isValid = valid,
        validityReason = null,
        promptId = null,
        recordingUri = null,
        createdAt = System.currentTimeMillis() - daysAgo * 86_400_000L
    )

    @Test
    fun `single evaluated week is not enough evidence`() {
        val trend = ProficiencyTrendEngine.buildTrend(
            listOf(obs(80, 1)), labelForStart = { it.toString() }
        )
        assertEquals(1, trend.evaluatedWeeks)
        assertFalse(trend.hasEnoughEvidence)
    }

    @Test
    fun `two scored weeks in different weeks yield enough evidence`() {
        val trend = ProficiencyTrendEngine.buildTrend(
            listOf(obs(70, 1), obs(90, 10)), labelForStart = { it.toString() }
        )
        assertTrue("Expected >=2 evaluated weeks", trend.evaluatedWeeks >= 2)
        assertTrue(trend.hasEnoughEvidence)
        assertTrue(trend.latest != null)
    }

    @Test
    fun `invalid and unscored observations are ignored`() {
        val trend = ProficiencyTrendEngine.buildTrend(
            listOf(obs(null, 1), obs(80, 1, valid = false)),
            labelForStart = { it.toString() }
        )
        assertEquals(0, trend.evaluatedWeeks)
        assertTrue(trend.weeks.all { it.average == null })
    }
}
