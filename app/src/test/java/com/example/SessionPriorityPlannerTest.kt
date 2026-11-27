package com.example

import com.example.domain.engine.SessionPriorityPlanner
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.SkillEvidenceSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

/**
 * MASTER-SPEC §47.7: the Lernplan is "transparent adaptive priorities for the next 3 sessions",
 * and each dimension must be able to say what the coach knows, on what evidence, with what
 * confidence, and what is being trained.
 */
class SessionPriorityPlannerTest {

    private val now = 1_800_000_000_000L
    private fun daysAgo(days: Long) = now - TimeUnit.DAYS.toMillis(days)

    private fun snapshot(
        skill: C1SkillDomain,
        count: Int = 0,
        score: Int? = null,
        confidence: Float? = null,
        lastObservedAt: Long? = null,
        weakest: String? = null,
        weakestScore: Int? = null,
        pillar: C1Pillar? = null
    ) = SkillEvidenceSnapshot(
        skill = skill,
        assessmentCount = count,
        averageScorePercent = score,
        latestScorePercent = score,
        recentChangePoints = null,
        meanConfidence = confidence,
        lastObservedAt = lastObservedAt,
        primaryPillar = pillar,
        weakestDimension = weakest,
        weakestDimensionScorePercent = weakestScore
    )

    @Test
    fun neverReturnsMoreThanThreePriorities() {
        val evidence = C1SkillDomain.entries.map { snapshot(it, count = 4, score = 50 + it.ordinal) }
        val planned = SessionPriorityPlanner.nextThree(
            evidence = evidence,
            currentPriorityDe = "Argumentation schärfen",
            upcomingTitles = listOf("A", "B", "C", "D"),
            nowMillis = now
        )
        assertEquals(3, planned.size)
        assertEquals(listOf("A", "B", "C"), planned.map { it.titleDe })
        assertTrue(planned.all { it.fromPlan })
    }

    @Test
    fun weakestMeasuredSkillComesFirst() {
        val evidence = listOf(
            snapshot(C1SkillDomain.SPEAKING, count = 6, score = 78),
            snapshot(C1SkillDomain.GRAMMAR, count = 3, score = 41),
            snapshot(C1SkillDomain.LISTENING, count = 5, score = 62)
        )
        val planned = SessionPriorityPlanner.nextThree(evidence = evidence, nowMillis = now)
        assertEquals(
            listOf("Fokus Grammatik", "Fokus Hörverstehen", "Fokus Sprechen"),
            planned.map { it.titleDe }
        )
    }

    @Test
    fun planTitlesLeadAndMeasuredSkillsFillTheRest() {
        val evidence = listOf(
            snapshot(C1SkillDomain.WRITING, count = 2, score = 55),
            snapshot(C1SkillDomain.GRAMMAR, count = 2, score = 44)
        )
        val planned = SessionPriorityPlanner.nextThree(
            evidence = evidence,
            upcomingTitles = listOf("Konnektoren im Argument"),
            nowMillis = now
        )
        assertEquals("Konnektoren im Argument", planned[0].titleDe)
        assertEquals("Fokus Grammatik", planned[1].titleDe)
        assertEquals("Fokus Schreiben", planned[2].titleDe)
    }

    @Test
    fun noMeasuredEvidenceStillYieldsThreeHonestPriorities() {
        val planned = SessionPriorityPlanner.nextThree(
            evidence = C1SkillDomain.entries.map { snapshot(it) },
            nowMillis = now
        )
        assertEquals(3, planned.size)
        assertEquals(
            listOf("Fokus Sprechen", "Fokus Hörverstehen", "Fokus Schreiben"),
            planned.map { it.titleDe }
        )
        assertTrue(planned.all { it.whyDe.contains("Noch keine Bewertung") })
    }

    @Test
    fun standingCoachPriorityIsKeptWhenNothingIsMeasured() {
        val planned = SessionPriorityPlanner.nextThree(
            evidence = emptyList(),
            currentPriorityDe = "Hauptaussage im C1-Text schärfen",
            nowMillis = now
        )
        assertEquals(3, planned.size)
        assertEquals("Hauptaussage im C1-Text schärfen", planned.first().titleDe)
    }

    @Test
    fun measuredPrioritiesAreNotDuplicatedByFallbacks() {
        val evidence = listOf(
            snapshot(C1SkillDomain.SPEAKING, count = 3, score = 60),
            snapshot(C1SkillDomain.LISTENING, count = 3, score = 65)
        )
        val planned = SessionPriorityPlanner.nextThree(evidence = evidence, nowMillis = now)
        assertEquals(planned.map { it.skill }.distinct().size, planned.size)
        assertEquals(listOf("Fokus Sprechen", "Fokus Hörverstehen"), planned.take(2).map { it.titleDe })
        // The third slot is a fallback: both measured skills are already covered, so it must be
        // a different skill named honestly as unrated rather than a repeat.
        assertEquals("Fokus Schreiben", planned[2].titleDe)
        assertTrue(planned[2].whyDe.contains("Noch keine Bewertung"))
    }

    @Test
    fun evidenceLineNamesCountConfidenceAndRecency() {
        val row = snapshot(
            C1SkillDomain.GRAMMAR,
            count = 12,
            score = 63,
            confidence = 0.7f,
            lastObservedAt = daysAgo(3) - TimeUnit.HOURS.toMillis(1)
        )
        assertEquals(
            "12 Bewertungen · Konfidenz 70% · zuletzt vor 3 Tagen",
            SessionPriorityPlanner.evidenceLineDe(row, now)
        )
    }

    @Test
    fun evidenceLineUsesSingularAndToday() {
        val row = snapshot(C1SkillDomain.SPEAKING, count = 1, score = 80, confidence = 0.2f, lastObservedAt = now)
        assertEquals("1 Bewertung · Konfidenz 20% · zuletzt heute", SessionPriorityPlanner.evidenceLineDe(row, now))
    }

    @Test
    fun evidenceLineRefusesToInventEvidence() {
        val row = snapshot(C1SkillDomain.RETENTION)
        val line = SessionPriorityPlanner.evidenceLineDe(row, now)
        assertTrue(line.contains("Noch keine Bewertung"))
        assertFalse(line.contains("%"))
    }

    @Test
    fun trainingLineNamesWeakestDimensionWithItsScore() {
        val row = snapshot(
            C1SkillDomain.GRAMMAR,
            count = 4,
            score = 55,
            weakest = "Konnektoren",
            weakestScore = 41
        )
        assertEquals("Wird trainiert: Konnektoren (41%)", SessionPriorityPlanner.trainingLineDe(row))
    }

    @Test
    fun trainingLineFallsBackToPillarThenFundamentals() {
        val withPillar = snapshot(C1SkillDomain.GRAMMAR, count = 4, score = 55, pillar = C1Pillar.NOMEN_VERB)
        assertTrue(SessionPriorityPlanner.trainingLineDe(withPillar).contains(C1Pillar.NOMEN_VERB.titleDe))
        val bare = snapshot(C1SkillDomain.GRAMMAR, count = 4, score = 55)
        assertEquals(
            "Wird trainiert: Grundlagen, bis eine Lücke sichtbar wird",
            SessionPriorityPlanner.trainingLineDe(bare)
        )
        assertEquals("", SessionPriorityPlanner.trainingLineDe(snapshot(C1SkillDomain.GRAMMAR)))
    }

    @Test
    fun currentPriorityKeepsTheCoachsOwnWording() {
        val priority = SessionPriorityPlanner.currentPriority(
            evidence = listOf(snapshot(C1SkillDomain.GRAMMAR, count = 2, score = 40)),
            currentPriorityDe = "Argumentation schärfen",
            nowMillis = now
        )
        assertEquals("Argumentation schärfen", priority?.titleDe)
        assertTrue(priority!!.whyDe.contains("Priorität"))
    }

    @Test
    fun currentPriorityFallsBackToTheTopPlannedStep() {
        val priority = SessionPriorityPlanner.currentPriority(
            evidence = listOf(snapshot(C1SkillDomain.GRAMMAR, count = 2, score = 40)),
            nowMillis = now
        )
        assertEquals("Fokus Grammatik", priority?.titleDe)
    }
}
