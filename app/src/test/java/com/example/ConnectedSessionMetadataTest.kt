package com.example

import com.example.domain.engine.DailySessionPlanner
import com.example.domain.engine.SessionPhase
import com.example.domain.engine.PlannerInput
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotNull
import org.junit.Test

/** Verifies the connected-session metadata contract that the planner exposes. */
class ConnectedSessionMetadataTest {

    @Test fun `planner assigns every phase exactly once for seven beats`() {
        val bp = DailySessionPlanner.build(
            "Zeit & Wahrnehmung", "rp_psychology_07", "C1ReadingPassage",
            PlannerInput(), listOf("w1")
        )
        val phases = bp.phases.map { it.phase }
        assertEquals(SessionPhase.entries.size, phases.size)
        assertEquals(SessionPhase.entries.toSet(), phases.toSet())
    }

    @Test fun `planner anchors input language and listen phases to the same source`() {
        val bp = DailySessionPlanner.build(
            "Zeit & Wahrnehmung", "rp_psychology_07", "C1ReadingPassage", PlannerInput()
        )
        val anchored = bp.phases.filter { it.anchorRef != null }
        assert(anchored.size == 3)
        assert(anchored.all { it.anchorRef == "rp_psychology_07" })
        val phases = anchored.map { it.phase }.toSet()
        assertEquals(
            setOf(SessionPhase.INPUT, SessionPhase.LANGUAGE, SessionPhase.LISTEN),
            phases
        )
    }

    @Test fun `adaptive override picks speaking profile for recurring speaking weakness`() {
        val bp = DailySessionPlanner.build(
            "Test", "a", "x",
            PlannerInput(
                weeklyProfile = com.example.domain.engine.SessionProfile.READING,
                weaknessScores = mapOf(C1SkillDomain.SPEAKING to 1f),
                weaknessEvidenceCounts = mapOf(C1SkillDomain.SPEAKING to 3)
            )
        )
        assertEquals(com.example.domain.engine.SessionProfile.SPEAKING, bp.profile)
        val produce = bp.phases.first { it.phase == SessionPhase.PRODUCE }.minutes
        val rest = bp.phases.filter { it.phase != SessionPhase.PRODUCE }.maxOf { it.minutes }
        assertTrue("produce $produce must exceed every other phase (max $rest)", produce > rest)
    }
}
