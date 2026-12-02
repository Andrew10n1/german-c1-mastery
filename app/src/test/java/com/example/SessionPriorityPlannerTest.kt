package com.example

import com.example.domain.engine.SessionPriorityPlanner
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.SkillEvidenceSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 3 Dec 2026, Instinct, lane G (scheduling / adaptive planning).
 *
 * Pins `SessionPriorityPlanner` (MASTER-SPEC §47.7: transparent adaptive
 * priorities for the next three sessions, flexible rather than fixed). The
 * honesty bar is the point: priorities come only from the queued plan,
 * measured skills and the coach's standing priority; unmeasured skills say
 * plainly that no rating exists. Invariants:
 *
 *  - with no evidence at all the plan still fills three slots from the
 *    fallback order (speaking, listening, writing) and says no rating exists
 *  - queued titles come first, trimmed and deduplicated, marked fromPlan
 *  - measured skills order by weakest score; unmeasured rows never rank
 *    above measured ones; each skill appears once
 *  - the standing coach priority is appended when there is room and not
 *    duplicated (case-insensitive)
 *  - currentPriority falls back to the first planned slot without a standing
 *    priority and synthesizes one when the standing priority is not planned
 *  - the evidence and training lines are honest: no invented scores,
 *    confidence clamped to 0-100%, German relative dates
 *
 * Pure JVM, no Robolectric; CI is the compile/test proof.
 */
class SessionPriorityPlannerTest {

    private fun snap(
        skill: C1SkillDomain,
        assessments: Int,
        latest: Int?,
        confidence: Float? = null,
        lastObservedAt: Long? = null,
        weakestDimension: String? = null,
        weakestScore: Int? = null,
        pillar: C1Pillar? = null
    ) = SkillEvidenceSnapshot(
        skill = skill,
        assessmentCount = assessments,
        averageScorePercent = latest,
        latestScorePercent = latest,
        recentChangePoints = null,
        meanConfidence = confidence,
        lastObservedAt = lastObservedAt,
        primaryPillar = pillar,
        weakestDimension = weakestDimension,
        weakestDimensionScorePercent = weakestScore
    )

    @Test
    fun emptyEvidenceFillsThreeHonestFallbackSlots() {
        val plan = SessionPriorityPlanner.nextThree(emptyList(), nowMillis = 0L)
        assertEquals(3, plan.size)
        assertEquals(
            listOf(C1SkillDomain.SPEAKING, C1SkillDomain.LISTENING, C1SkillDomain.WRITING),
            plan.map { it.skill }
        )
        plan.forEach {
            assertTrue(it.whyDe.contains("Noch keine Bewertung"))
            assertFalse(it.fromPlan)
        }
    }

    @Test
    fun queuedTitlesComeFirstTrimmedDedupedAndMarked() {
        val plan = SessionPriorityPlanner.nextThree(
            evidence = emptyList(),
            upcomingTitles = listOf("  Lesen: Reportage ", "Lesen: Reportage", "", "Hören: Interview"),
            nowMillis = 0L
        )
        assertEquals("Lesen: Reportage", plan[0].titleDe)
        assertTrue(plan[0].fromPlan)
        assertEquals("Hören: Interview", plan[1].titleDe)
        assertEquals(1, plan.count { it.titleDe == "Lesen: Reportage" })
    }

    @Test
    fun measuredSkillsOrderWeakestFirstUnmeasuredRowsCreateNoEvidenceSlot() {
        val evidence = listOf(
            snap(C1SkillDomain.WRITING, assessments = 4, latest = 62),
            snap(C1SkillDomain.GRAMMAR, assessments = 0, latest = null), // unmeasured: no score, no slot from evidence
            snap(C1SkillDomain.SPEAKING, assessments = 2, latest = 45)
        )
        val plan = SessionPriorityPlanner.nextThree(evidence, nowMillis = 0L)
        assertEquals(C1SkillDomain.SPEAKING, plan[0].skill)
        assertEquals(C1SkillDomain.WRITING, plan[1].skill)
        // Third slot is the next fallback skill, honestly labelled "no rating".
        assertEquals(C1SkillDomain.LISTENING, plan[2].skill)
        assertTrue(plan[2].whyDe.contains("Noch keine Bewertung"))
        // An unmeasured skill never ranks above a measured one.
        assertFalse(plan.any { it.skill == C1SkillDomain.GRAMMAR })
        // Skills are unique across the plan.
        assertEquals(plan.map { it.skill }.distinct().size, plan.map { it.skill }.size)
    }

    @Test
    fun standingPriorityAppendsWhenRoomAndNotDuplicated() {
        val withRoom = SessionPriorityPlanner.nextThree(
            evidence = listOf(snap(C1SkillDomain.SPEAKING, 2, 45)),
            currentPriorityDe = "Mehr Präpositionen",
            nowMillis = 0L
        )
        assertTrue(withRoom.any { it.titleDe == "Mehr Präpositionen" })

        val duplicated = SessionPriorityPlanner.nextThree(
            evidence = emptyList(),
            currentPriorityDe = "lesen: reportage",
            upcomingTitles = listOf("Lesen: Reportage"),
            nowMillis = 0L
        )
        assertEquals(1, duplicated.count { it.titleDe.equals("lesen: reportage", ignoreCase = true) })
    }

    @Test
    fun currentPriorityFallsBackAndSynthesizes() {
        val noStanding = SessionPriorityPlanner.currentPriority(
            evidence = listOf(snap(C1SkillDomain.SPEAKING, 2, 45)), nowMillis = 0L
        )
        assertEquals(C1SkillDomain.SPEAKING, noStanding?.skill)

        val synthesized = SessionPriorityPlanner.currentPriority(
            evidence = emptyList(), currentPriorityDe = "Präpositionen", nowMillis = 0L
        )
        assertEquals("Präpositionen", synthesized?.titleDe)
        assertTrue(synthesized!!.whyDe.contains("Coach"))
    }

    @Test
    fun evidenceLineIsHonestAndClampsConfidence() {
        val now = 1_800_000_000_000L
        assertTrue(
            SessionPriorityPlanner.evidenceLineDe(snap(C1SkillDomain.GRAMMAR, 0, null), now)
                .contains("Noch keine Bewertung")
        )
        val line = SessionPriorityPlanner.evidenceLineDe(
            snap(C1SkillDomain.GRAMMAR, 3, 60, confidence = 1.7f, lastObservedAt = now - 86_400_000L), now
        )
        assertTrue(line.contains("3 Bewertungen"))
        assertTrue(line.contains("Konfidenz 100%")) // clamped, not 170%
        assertTrue(line.contains("vor 1 Tag"))
        assertTrue(SessionPriorityPlanner.evidenceLineDe(
            snap(C1SkillDomain.GRAMMAR, 1, 60, lastObservedAt = now), now
        ).contains("zuletzt heute"))
    }

    @Test
    fun trainingLineNamesWeakestDimensionOrFallsBackHonestly() {
        assertEquals("", SessionPriorityPlanner.trainingLineDe(snap(C1SkillDomain.GRAMMAR, 0, null)))
        assertEquals(
            "Wird trainiert: Verben mit Präpositionen (42%)",
            SessionPriorityPlanner.trainingLineDe(
                snap(C1SkillDomain.GRAMMAR, 3, 60, weakestDimension = "Verben mit Präpositionen", weakestScore = 42)
            )
        )
        assertEquals(
            "Wird trainiert: ${C1Pillar.NOMINALISIERUNG.titleDe}",
            SessionPriorityPlanner.trainingLineDe(snap(C1SkillDomain.GRAMMAR, 3, 60, pillar = C1Pillar.NOMINALISIERUNG))
        )
        assertEquals(
            "Wird trainiert: Grundlagen, bis eine Lücke sichtbar wird",
            SessionPriorityPlanner.trainingLineDe(snap(C1SkillDomain.GRAMMAR, 3, 60))
        )
    }
}
