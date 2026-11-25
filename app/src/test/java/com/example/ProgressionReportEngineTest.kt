package com.example

import com.example.domain.engine.ProgressionReportEngine
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the progression report's honesty rules: it must never invent a trend from
 * thin evidence, must separate real slopes from noise (R²), and must pick the
 * "holding you back" skill by momentum, not by raw level alone.
 */
class ProgressionReportEngineTest {

    private val weekMs = 7L * 24 * 60 * 60 * 1000
    private val now = 1_800_000_000_000L

    private fun obs(
        skill: C1SkillDomain,
        score: Int,
        weeksAgo: Int,
        dayInWeek: Int = 3,
        confidence: Float = 1f,
    ) = ProgressionReportEngine.Inputs.ScoredObservation(
        skill = skill,
        scorePercent = score,
        confidence = confidence,
        createdAtMs = now - (weeksAgo.toLong() * weekMs) - dayInWeek * 24L * 60 * 60 * 1000,
    )

    @Test
    fun cleanRisingHistoryIsReportedAsRising() {
        // 40 → 70 over six weeks, steady increments, high fit quality.
        val scores = listOf(40, 45, 50, 55, 60, 66)
        val inputs = ProgressionReportEngine.Inputs(
            observations = scores.mapIndexed { index, score ->
                obs(C1SkillDomain.SPEAKING, score, weeksAgo = 5 - index)
            },
            remediationEvents = emptyList(),
            srsReviews = emptyList(),
            nowMs = now,
        )

        val report = ProgressionReportEngine.build(inputs)
        val produce = report.skills.single { it.skill == C1SkillDomain.SPEAKING }

        assertEquals(ProgressionReportEngine.Direction.RISING, produce.trend.direction)
        assertEquals(40, produce.trend.startLevel)
        assertEquals(66, produce.currentLevelPercent)
        assertTrue(produce.trend.slopePerWeek!! > 4.0)
        assertTrue(report.hasEnoughEvidenceForReport)
    }

    @Test
    fun noisyHistoryIsReportedAsUnorderedNotAsTrend() {
        // 60, 40, 65, 35, 68, 38 — high variance, no real direction; a naive
        // first-vs-last comparison would call this "falling". The R² rule must not.
        val scores = listOf(60, 40, 65, 35, 68, 38)
        val inputs = ProgressionReportEngine.Inputs(
            observations = scores.mapIndexed { index, score ->
                obs(C1SkillDomain.GRAMMAR, score, weeksAgo = 5 - index)
            },
            remediationEvents = emptyList(),
            srsReviews = emptyList(),
            nowMs = now,
        )

        val report = ProgressionReportEngine.build(inputs)
        val language = report.skills.single { it.skill == C1SkillDomain.GRAMMAR }

        assertEquals(ProgressionReportEngine.Direction.UNORDERED, language.trend.direction)
        assertEquals(
            "narrative must name the honest caveat when evidence does not support a story",
            false,
            report.narrative.linesDe.none { it.contains("spricht") || it.contains("schwankt") || it.contains("Engpass") } &&
                report.narrative.honestCaveatDe == null
        )
    }

    @Test
    fun thinEvidenceIsExcludedFromHoldingBackAndCaveated() {
        val inputs = ProgressionReportEngine.Inputs(
            observations = listOf(
                obs(C1SkillDomain.SPEAKING, 30, weeksAgo = 4),
                obs(C1SkillDomain.SPEAKING, 31, weeksAgo = 1),
            ),
            remediationEvents = emptyList(),
            srsReviews = emptyList(),
            nowMs = now,
        )

        val report = ProgressionReportEngine.build(inputs)
        val produce = report.skills.single { it.skill == C1SkillDomain.SPEAKING }

        assertEquals(ProgressionReportEngine.EvidenceLevel.THIN, produce.evidenceLevel)
        assertNull("thin evidence must not produce a holding-back pick", report.holdingBack)
        assertFalse(report.hasEnoughEvidenceForReport)
        assertNotNull(report.narrative.honestCaveatDe)
    }

    @Test
    fun fallingLowSkillBeatsStagnantHighSkillForHoldingBack() {
        // PRODUCE: low level but rising; LANGUAGE: higher level but falling.
        // Momentum must pick LANGUAGE (falling costs 10 points per weekly point).
        val produceScores = listOf(45, 50, 55, 60)
        val languageScores = listOf(65, 62, 58, 53)
        val inputs = ProgressionReportEngine.Inputs(
            observations = produceScores.mapIndexed { index, score ->
                obs(C1SkillDomain.SPEAKING, score, weeksAgo = 5 - index, dayInWeek = 1)
            } + languageScores.mapIndexed { index, score ->
                obs(C1SkillDomain.GRAMMAR, score, weeksAgo = 5 - index, dayInWeek = 2)
            },
            remediationEvents = emptyList(),
            srsReviews = emptyList(),
            nowMs = now,
        )

        val report = ProgressionReportEngine.build(inputs)
        assertNotNull(report.holdingBack)
        assertEquals(C1SkillDomain.GRAMMAR, report.holdingBack!!.skill)
        assertTrue(report.holdingBack!!.reasonDe.contains("rückläufig"))
    }

    @Test
    fun heavyPracticeWithoutMovementIsFlaggedAsEffortWithoutMovement() {
        val scores = listOf(50, 50, 51, 50)
        val inputs = ProgressionReportEngine.Inputs(
            observations = scores.mapIndexed { index, score ->
                obs(C1SkillDomain.RETENTION, score, weeksAgo = 5 - index)
            },
            remediationEvents = (1..15).map {
                ProgressionReportEngine.Inputs.TimedEvent(
                    atMs = now - it * (weekMs / 6),
                    skill = C1SkillDomain.RETENTION,
                )
            },
            srsReviews = emptyList(),
            nowMs = now,
        )

        val report = ProgressionReportEngine.build(inputs)
        val retention = report.skills.single { it.skill == C1SkillDomain.RETENTION }

        assertTrue(retention.practiceEvents >= 10)
        assertTrue(retention.effortWithoutMovement)
        assertTrue(report.narrative.linesDe.any { it.contains("Viel Aufwand, wenig Bewegung") })
    }

    @Test
    fun emptyHistoryProducesHonestNoDataNarrative() {
        val inputs = ProgressionReportEngine.Inputs(
            observations = emptyList(),
            remediationEvents = emptyList(),
            srsReviews = emptyList(),
            nowMs = now,
        )

        val report = ProgressionReportEngine.build(inputs)

        assertEquals(0, report.assessedSkillCount)
        assertNull(report.holdingBack)
        assertTrue(report.narrative.headlineDe.contains("Noch kein Fortschrittsbild"))
    }

    @Test
    fun observationsOutsideTheWindowAreIgnored() {
        val old = ProgressionReportEngine.Inputs.ScoredObservation(
            skill = C1SkillDomain.SPEAKING,
            scorePercent = 20,
            confidence = 1f,
            createdAtMs = now - 12 * weekMs, // well outside the 6-week window
        )
        val inputs = ProgressionReportEngine.Inputs(
            observations = listOf(old),
            remediationEvents = emptyList(),
            srsReviews = emptyList(),
            nowMs = now,
        )

        val report = ProgressionReportEngine.build(inputs)

        assertEquals(0, report.assessedSkillCount)
        assertEquals(0, report.skills.size)
    }
}
