package com.example

import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.SessionPhase
import com.example.domain.engine.StintSequenceOptimizer
import com.example.domain.model.C1Pillar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase budgets must actually constrain session composition (not stay metadata):
 * beats of an over-budget phase are cut after the phase's first beat, while the
 * EVPM ranking and curriculum (sector) order of the surviving beats are preserved.
 */
class PhaseBudgetOrderingTest {

    private fun beat(
        id: String,
        phase: SessionPhase,
        minutes: Int,
        ev: Float
    ) = DailySessionBeat(
        id = id, sectorNumber = 1, beatType = DailyBeatType.SRS_VOCAB_BURST,
        title = id, controllerReason = "test", estimatedMinutes = minutes,
        targetPillar = C1Pillar.NOMEN_VERB, evPerMinute = ev, sessionPhase = phase
    )

    @Test
    fun `beats of an over-budget phase are cut after its first beat`() {
        val ordered = listOf(
            beat("input1", SessionPhase.INPUT, 8, ev = 30f),
            beat("input2", SessionPhase.INPUT, 8, ev = 25f), // 8+8 > 10 → cut
            beat("retain1", SessionPhase.RETAIN, 3, ev = 90f)
        )
        val kept = StintSequenceOptimizer.applyPhaseBudgets(
            ordered = ordered,
            budgets = mapOf(SessionPhase.INPUT to 10, SessionPhase.RETAIN to 3),
            plannedMinutes = 15
        )
        assertEquals(listOf("input1", "retain1"), kept.map { it.id })
    }

    @Test
    fun `surviving beats keep their EVPM and sector order - stable filter`() {
        val ordered = listOf(
            beat("a", SessionPhase.INPUT, 5, ev = 90f),
            beat("b", SessionPhase.LISTEN, 4, ev = 50f),
            beat("c", SessionPhase.INPUT, 4, ev = 40f), // fits (5+4 <= 10)
            beat("d", SessionPhase.RETAIN, 9, ev = 10f)
        )
        val kept = StintSequenceOptimizer.applyPhaseBudgets(
            ordered = ordered,
            budgets = mapOf(SessionPhase.INPUT to 10, SessionPhase.LISTEN to 4, SessionPhase.RETAIN to 9),
            plannedMinutes = 20
        )
        assertEquals(listOf("a", "b", "c", "d"), kept.map { it.id })
    }

    @Test
    fun `first beat of every phase is always kept so the loop stays complete`() {
        val ordered = SessionPhase.entries.mapIndexed { i, phase ->
            beat("only-$phase", phase, 12, ev = 5f)
        }
        val budgets = SessionPhase.entries.associateWith { 2 }
        val kept = StintSequenceOptimizer.applyPhaseBudgets(
            ordered = ordered, budgets = budgets, plannedMinutes = 15
        )
        assertEquals(SessionPhase.entries.size, kept.size)
    }

    @Test
    fun `unphased beats and empty or zero budgets keep the queue untouched`() {
        val unphased = listOf(beat("a", SessionPhase.RETAIN, 5, ev = 1f).copy(sessionPhase = null))
        val ordered = listOf(beat("b", SessionPhase.INPUT, 5, ev = 1f))
        assertEquals(
            listOf("b"),
            StintSequenceOptimizer.applyPhaseBudgets(ordered, emptyMap(), 15).map { it.id }
        )
        assertEquals(
            ordered,
            StintSequenceOptimizer.applyPhaseBudgets(
                ordered, SessionPhase.entries.associateWith { 0 }, 15
            )
        )
        // An unphased beat is never cut by budgets.
        assertEquals(
            listOf("a"),
            StintSequenceOptimizer.applyPhaseBudgets(
                unphased, SessionPhase.entries.associateWith { 0 }, 15
            ).map { it.id }
        )
        assertTrue(true)
    }
}
