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
 * beats respect their phase allocation and the total session cap. The playable
 * queue follows the pedagogical phase loop while preserving priority within a phase.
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
    fun `phases follow the learning loop while preserving priority within a phase`() {
        val ordered = listOf(
            beat("listen", SessionPhase.LISTEN, 4, ev = 50f),
            beat("input-high", SessionPhase.INPUT, 5, ev = 90f),
            beat("input-next", SessionPhase.INPUT, 4, ev = 40f),
            beat("retain", SessionPhase.RETAIN, 3, ev = 10f)
        )
        val kept = StintSequenceOptimizer.applyPhaseBudgets(
            ordered = ordered,
            budgets = mapOf(
                SessionPhase.INPUT to 10,
                SessionPhase.LISTEN to 4,
                SessionPhase.RETAIN to 3
            ),
            plannedMinutes = 22
        )
        assertEquals(listOf("input-high", "input-next", "listen", "retain"), kept.map { it.id })
    }

    @Test
    fun `first phase beat cannot exceed the whole session time cap`() {
        val ordered = SessionPhase.LOOP.map { phase ->
            beat("only-$phase", phase, 12, ev = 5f)
        }
        val budgets = SessionPhase.LOOP.associateWith { 2 }
        val kept = StintSequenceOptimizer.applyPhaseBudgets(
            ordered = ordered, budgets = budgets, plannedMinutes = 15
        )
        assertEquals(listOf("only-DISCOVER"), kept.map { it.id })
        assertTrue(kept.sumOf { it.estimatedMinutes } <= 15)
    }

    @Test
    fun `smaller later phase beat can fit remaining session time`() {
        val ordered = listOf(
            beat("input", SessionPhase.INPUT, 8, ev = 20f),
            beat("language", SessionPhase.LANGUAGE, 2, ev = 10f),
            beat("listen", SessionPhase.LISTEN, 4, ev = 5f)
        )
        val kept = StintSequenceOptimizer.applyPhaseBudgets(
            ordered,
            mapOf(SessionPhase.INPUT to 8, SessionPhase.LANGUAGE to 3, SessionPhase.LISTEN to 4),
            plannedMinutes = 10
        )
        assertEquals(listOf("input", "language"), kept.map { it.id })
        assertEquals(10, kept.sumOf { it.estimatedMinutes })
    }

    @Test
    fun `unphased beats and empty or zero budgets keep the queue untouched`() {
        val unphased = listOf(beat("a", SessionPhase.RETAIN, 5, ev = 1f).copy(sessionPhase = null))
        val ordered = listOf(beat("b", SessionPhase.INPUT, 5, ev = 1f))
        assertEquals(
            listOf("b"),
            StintSequenceOptimizer.applyPhaseBudgets(ordered, emptyMap(), 15).map { it.id }
        )
        assertTrue(
            StintSequenceOptimizer.applyPhaseBudgets(
                ordered, SessionPhase.entries.associateWith { 0 }, 15
            ).isEmpty()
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

    @Test
    fun `at most one urgent beat may exceed the total session budget`() {
        // D-38: urgent beats bypass the PHASE budget by design (a repair probe
        // must never be cut because another phase consumed the budget), but the
        // old code let every urgent beat bypass the TOTAL session budget too.
        val ordered = listOf(
            beat("beat_probe_repair_1", SessionPhase.DISCOVER, 12, ev = 90f),
            beat("beat_probe_repair_2", SessionPhase.DISCOVER, 12, ev = 80f),
            beat("beat_probe_repair_3", SessionPhase.DISCOVER, 12, ev = 70f),
            beat("normal", SessionPhase.RETAIN, 3, ev = 10f)
        )
        val kept = StintSequenceOptimizer.applyPhaseBudgets(
            ordered = ordered,
            budgets = mapOf(SessionPhase.DISCOVER to 2, SessionPhase.RETAIN to 3),
            plannedMinutes = 15
        )
        // The first repair fits the 15-minute session; the second uses the one
        // allowed urgent overrun (12 + 12 = 24 min); the third repair must be
        // cut, and the normal beat cannot be added on top of the overrun.
        assertEquals(listOf("beat_probe_repair_1", "beat_probe_repair_2"), kept.map { it.id })
    }
}
