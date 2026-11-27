package com.example.domain.engine

import com.example.domain.model.C1Pillar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionResumePlannerTest {

    private fun beat(id: String) = DailySessionBeat(
        id = id,
        sectorNumber = 1,
        beatType = DailyBeatType.SRS_VOCAB_BURST,
        title = "Test $id",
        controllerReason = "test",
        estimatedMinutes = 3,
        targetPillar = C1Pillar.NOMINALISIERUNG
    )

    private val queue = listOf(beat("b1"), beat("b2"), beat("b3"))
    private val signature = SessionResumePlanner.queueSignature(queue)
    private val today = 21000L

    @Test
    fun `no stored progress pins initial index`() {
        val plan = SessionResumePlanner.plan(null, queue, today, initialBeatIndex = 1)
        assertEquals(emptySet<String>(), plan.completedBeatIds)
        assertEquals(1, plan.pinnedBeatIndex)
        assertFalse(plan.allCompleted)
    }

    @Test
    fun `same day and same queue restores partial progress`() {
        val stored = SessionResumePlanner.StoredProgress(today, signature, setOf("b1", "b2"))
        val plan = SessionResumePlanner.plan(stored, queue, today)
        assertEquals(setOf("b1", "b2"), plan.completedBeatIds)
        assertEquals(2, plan.pinnedBeatIndex)
        assertFalse(plan.allCompleted)
    }

    @Test
    fun `same day and queue restores skipped beats without completion credit`() {
        val stored = SessionResumePlanner.StoredProgress(
            epochDay = today,
            queueSignature = signature,
            completedBeatIds = setOf("b1"),
            skippedBeatIds = setOf("b2", "stale")
        )
        val plan = SessionResumePlanner.plan(stored, queue, today)
        assertEquals(setOf("b1"), plan.completedBeatIds)
        assertEquals(setOf("b2"), plan.skippedBeatIds)
        assertEquals(2, plan.pinnedBeatIndex)
        assertFalse(plan.allCompleted)
    }

    @Test
    fun `all skipped queue restores no active beat but not all completed`() {
        val stored = SessionResumePlanner.StoredProgress(
            epochDay = today,
            queueSignature = signature,
            completedBeatIds = emptySet(),
            skippedBeatIds = queue.map { it.id }.toSet()
        )
        val plan = SessionResumePlanner.plan(stored, queue, today)
        assertEquals(emptySet<String>(), plan.completedBeatIds)
        assertEquals(setOf("b1", "b2", "b3"), plan.skippedBeatIds)
        assertEquals(-1, plan.pinnedBeatIndex)
        assertFalse(plan.allCompleted)
    }

    @Test
    fun `yesterdays progress is ignored even with same signature`() {
        val stored = SessionResumePlanner.StoredProgress(today - 1, signature, setOf("b1", "b2"))
        val plan = SessionResumePlanner.plan(stored, queue, today)
        assertEquals(emptySet<String>(), plan.completedBeatIds)
        assertEquals(0, plan.pinnedBeatIndex)
        assertFalse(plan.allCompleted)
    }

    @Test
    fun `regenerated queue identity is ignored`() {
        val regenerated = listOf(beat("b4"), beat("b5"))
        val stored = SessionResumePlanner.StoredProgress(today, signature, setOf("b1"))
        val plan = SessionResumePlanner.plan(stored, regenerated, today)
        assertEquals(emptySet<String>(), plan.completedBeatIds)
        assertEquals(0, plan.pinnedBeatIndex)
        assertFalse(plan.allCompleted)
    }

    @Test
    fun `all beats completed restores completed stint without replay`() {
        val stored = SessionResumePlanner.StoredProgress(today, signature, setOf("b1", "b2", "b3"))
        val plan = SessionResumePlanner.plan(stored, queue, today)
        assertEquals(setOf("b1", "b2", "b3"), plan.completedBeatIds)
        assertEquals(-1, plan.pinnedBeatIndex)
        assertTrue(plan.allCompleted)
    }

    @Test
    fun `stored ids not in the current queue are dropped`() {
        val stored = SessionResumePlanner.StoredProgress(today, signature, setOf("b1", "stale"))
        val plan = SessionResumePlanner.plan(stored, queue, today)
        assertEquals(setOf("b1"), plan.completedBeatIds)
        assertEquals(1, plan.pinnedBeatIndex)
    }

    @Test
    fun `empty queue restores nothing`() {
        val stored = SessionResumePlanner.StoredProgress(today, signature, setOf("b1"))
        val plan = SessionResumePlanner.plan(stored, emptyList(), today)
        assertEquals(emptySet<String>(), plan.completedBeatIds)
        assertEquals(-1, plan.pinnedBeatIndex)
        assertFalse(plan.allCompleted)
    }
}
