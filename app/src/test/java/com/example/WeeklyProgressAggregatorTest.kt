package com.example

import com.example.domain.engine.PerformanceObservation
import com.example.domain.engine.WeeklyProgressAggregator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM coverage of the weekly progress aggregation (doc 1 §9 P2):
 * actual performance only, honest empty weeks, deltas against the real
 * previous week.
 */
class WeeklyProgressAggregatorTest {

    private val aggregator = WeeklyProgressAggregator()

    private fun observation(
        skill: String?,
        score: Int?,
        taskType: String = "WRITING",
        valid: Boolean = true
    ) = PerformanceObservation(taskType, skill, score, valid, 0.9f)

    private val allSkills = listOf("LISTENING", "SPEAKING", "READING", "WRITING")

    @Test
    fun `only valid scored observations count and averages are per skill`() {
        val current = listOf(
            observation("WRITING", 80),
            observation("WRITING", 90),
            observation("WRITING", null),          // unscored: ignored
            observation("WRITING", 99, valid = false), // invalid: ignored
            observation("SPEAKING", 70)
        )

        val report = aggregator.aggregate(current, emptyList(), allSkills)

        assertEquals(3, report.totalValidAssessments)
        val writing = report.skills.single { it.skillId == "WRITING" }
        assertEquals(2, writing.assessmentCount)
        assertEquals(85, writing.averageScorePercent)
        assertNull(writing.deltaPoints)
    }

    @Test
    fun `delta compares against the real previous week`() {
        val current = listOf(observation("WRITING", 80))
        val previous = listOf(observation("WRITING", 70), observation("WRITING", 74))

        val report = aggregator.aggregate(current, previous, allSkills)

        val writing = report.skills.single { it.skillId == "WRITING" }
        assertEquals(72, writing.previousAveragePercent)
        assertEquals(8, writing.deltaPoints)
    }

    @Test
    fun `skills without evidence are named not zero-filled`() {
        val current = listOf(observation("WRITING", 80))

        val report = aggregator.aggregate(current, emptyList(), allSkills)

        assertEquals(listOf("LISTENING", "SPEAKING", "READING"), report.skillsWithoutEvidence)
        assertTrue(report.skills.none { it.skillId == "LISTENING" })
    }

    @Test
    fun `transfer demonstrations count as retention evidence`() {
        val current = listOf(
            observation("TRANSFER", 90, taskType = "DELAYED_TRANSFER"),
            observation("TRANSFER", 85, taskType = "WEEKLY_TRANSFER"),
            observation("WRITING", 80)
        )

        val report = aggregator.aggregate(current, emptyList(), allSkills)

        assertEquals(2, report.transferDemonstrations)
    }

    @Test
    fun `an empty week says so instead of inventing progress`() {
        val report = aggregator.aggregate(emptyList(), emptyList(), allSkills)

        assertEquals(0, report.totalValidAssessments)
        assertTrue(report.skills.isEmpty())
        assertTrue(report.noteDe.contains("keine bewerteten Leistungen"))
    }
}
