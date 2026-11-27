package com.example.domain.engine

import com.example.domain.model.C1Pillar
import org.junit.Assert.*
import org.junit.Test

/**
 * Task 5: SessionController must keep completed and skipped beats distinct,
 * never award evidence on restore, and allow intentional revisit of skips.
 */
class SessionControllerSkipTest {

    private fun beat(id: String) = DailySessionBeat(
        id = id, sectorNumber = 1, beatType = DailyBeatType.SRS_VOCAB_BURST,
        title = "Test $id", controllerReason = "test", estimatedMinutes = 3,
        targetPillar = C1Pillar.NOMINALISIERUNG
    )

    private val queue = listOf(beat("b1"), beat("b2"), beat("b3"))

    @Test
    fun `restored skips exclude beats from active queue without marking them completed`() {
        val controller = SessionController(
            queue, restoredCompletedBeatIds = emptySet(), restoredSkippedBeatIds = setOf("b1")
        )
        assertEquals("b2", controller.activeBeat?.id)
        assertEquals(0, controller.completedCount)
        assertEquals(setOf("b1"), controller.skippedBeatIds)
    }

    @Test
    fun `skipping does not award completion evidence`() {
        val controller = SessionController(queue)
        val skipped = controller.skipBeat()
        assertEquals("b1", skipped?.id)
        assertEquals(0, controller.completedCount)
        assertEquals(setOf("b1"), controller.skippedBeatIds)
        assertEquals("b2", controller.activeBeat?.id)
    }

    @Test
    fun `completion of a previously skipped beat clears the skip`() {
        val controller = SessionController(queue, restoredSkippedBeatIds = setOf("b1"))
        // b1 is skipped, so activeBeat is b2. Revisit b1 intentionally.
        assertTrue(controller.revisitSkippedBeat("b1"))
        assertFalse("b1 is now eligible again", "b1" in controller.skippedBeatIds)
        // Re-navigate to b1 by completing all earlier beats — none earlier, so drive directly.
        val completed = controller.completeBeat(queue.first { it.id == "b1" })
        assertEquals("b1", completed?.id)
        assertEquals(1, controller.completedCount)
        assertFalse("b1 must not be skipped after completion", "b1" in controller.skippedBeatIds)
    }

    @Test
    fun `restored completion wins over restored skip for the same beat`() {
        val controller = SessionController(
            queue, restoredCompletedBeatIds = setOf("b1"), restoredSkippedBeatIds = setOf("b1")
        )
        assertEquals(1, controller.completedCount)
        assertFalse("b1 must not be double-classified", "b1" in controller.skippedBeatIds)
        assertEquals("b2", controller.activeBeat?.id)
    }

    @Test
    fun `all skipped beats count as finished stint without completion evidence`() {
        val controller = SessionController(queue, restoredSkippedBeatIds = setOf("b1", "b2", "b3"))
        assertTrue(controller.isStintCompleted)
        assertEquals(0, controller.completedCount)
        assertNull(controller.activeBeat)
    }

    @Test
    fun `unfinished beat resumes after completed and skipped beats`() {
        val controller = SessionController(
            queue,
            restoredCompletedBeatIds = setOf("b1"),
            restoredSkippedBeatIds = setOf("b2")
        )
        assertEquals("b3", controller.activeBeat?.id)
        assertEquals(1, controller.completedCount)
        assertEquals(setOf("b2"), controller.skippedBeatIds)
    }
}
