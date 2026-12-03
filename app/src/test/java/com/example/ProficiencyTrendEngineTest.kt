package com.example

import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.ProficiencyTrendEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 3 Dec 2026, Instinct, lane G (diagnostic / progress evidence).
 *
 * Pins `ProficiencyTrendEngine`, the week-bucketing and evidence-sufficiency
 * rule behind the progress trend card. Invariants:
 *
 *  - the trend always covers exactly eight Monday-first weeks and asks the
 *    label formatter once per week
 *  - only valid, scored observations count; invalid or unscored rows are
 *    excluded
 *  - an observation from now lands in the current (last) week; its score is
 *    the week's average
 *  - one week of evidence is not enough; evidence in two distinct weeks is
 *  - `latest` is the most recent week with real scored evidence
 *
 * Assertions avoid pinning specific calendar weeks so they hold in any
 * default timezone; the engine's own Calendar arithmetic owns DST correctness.
 *
 * Pure JVM, no Robolectric; CI is the compile/test proof.
 */
class ProficiencyTrendEngineTest {

    private val now = 1_800_000_000_000L
    private val dayMs = 86_400_000L

    private fun obs(score: Int?, at: Long, valid: Boolean = true) = LearningObservationEntity(
        observationId = "obs-$at-$score-$valid",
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
        createdAt = at
    )

    private fun label(startMs: Long) = "w$startMs"

    @Test
    fun trendCoversEightWeeksWithOneLabelEach() {
        val labels = mutableListOf<String>()
        val trend = ProficiencyTrendEngine.buildTrend(emptyList(), { labels += label(it); labels.last() }, now)
        assertEquals(8, trend.weeks.size)
        assertEquals(8, labels.size)
        assertEquals(8, labels.distinct().size)
        assertEquals(0, trend.evaluatedWeeks)
        assertFalse(trend.hasEnoughEvidence)
        assertNull(trend.latest)
    }

    @Test
    fun invalidAndUnscoredObservationsAreExcluded() {
        val trend = ProficiencyTrendEngine.buildTrend(
            listOf(obs(80, now, valid = false), obs(null, now)),
            ::label, now
        )
        assertEquals(0, trend.evaluatedWeeks)
        assertFalse(trend.hasEnoughEvidence)
    }

    @Test
    fun currentScoresLandInTheLastWeekAsAverage() {
        val trend = ProficiencyTrendEngine.buildTrend(
            listOf(obs(60, now - 1000), obs(80, now)),
            ::label, now
        )
        assertEquals(70, trend.weeks.last().average)
        assertEquals(1, trend.evaluatedWeeks)
        assertFalse("one week of evidence is not enough", trend.hasEnoughEvidence)
        assertEquals(70, trend.latest?.average)
    }

    @Test
    fun evidenceInTwoDistinctWeeksIsEnough() {
        // Eight days back is always in an earlier Monday-first week than now.
        val trend = ProficiencyTrendEngine.buildTrend(
            listOf(obs(50, now - 8 * dayMs), obs(90, now)),
            ::label, now
        )
        assertEquals(2, trend.evaluatedWeeks)
        assertTrue(trend.hasEnoughEvidence)
        assertEquals(90, trend.latest?.average)
    }
}
