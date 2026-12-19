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

    /**
     * Regression for mixed restoration: b1 is BOTH completed and skipped,
     * b2 is only skipped, b3 is untouched. Completion must win for b1 while
     * b2's skip is preserved, and no skipped beat may ever award evidence.
     */
    @Test
    fun `mixed completion and skip restoration keeps completion and unrelated skips`() {
        val controller = SessionController(
            queue,
            restoredCompletedBeatIds = setOf("b1", "stale-not-in-queue"),
            restoredSkippedBeatIds = setOf("b1", "b2", "stale-not-in-queue")
        )
        // Completion wins for the overlapping beat; only evidence-backed b1 counts.
        assertEquals(1, controller.completedCount)
        assertFalse("b1 must be classified completed, not skipped", "b1" in controller.skippedBeatIds)
        // Unrelated restored skip survives; invalid ids are ignored.
        assertEquals(setOf("b2"), controller.skippedBeatIds)
        // b3 is the only unresolved beat and is presented again.
        assertEquals("b3", controller.activeBeat?.id)
        assertFalse(controller.isStintCompleted)

        // A skipped beat cannot be completed directly — no duplicate evidence.
        assertNull("b2 must not be completable while skipped", controller.completeBeat(beat("b2")))
        assertEquals(1, controller.completedCount)

        // Skipping the last beat finishes the stint without completion credit.
        assertEquals("b3", controller.skipBeat()?.id)
        assertNull(controller.activeBeat)
        assertTrue(controller.isStintCompleted)
        assertEquals("Only b1 may carry completion evidence", 1, controller.completedCount)
        assertEquals(setOf("b2", "b3"), controller.skippedBeatIds)
    }

    @Test
    fun `foreign and duplicate beats cannot award evidence`() {
        val controller = SessionController(queue)
        val foreign = beat("not-in-queue")
        assertNull("A beat outside the queue must not be completable", controller.completeBeat(foreign))
        assertEquals(0, controller.completedCount)

        val first = controller.completeBeat(beat("b1"))
        assertEquals("b1", first?.id)
        assertNull("Idempotent completion must not double-award evidence", controller.completeBeat(beat("b1")))
        assertEquals(1, controller.completedCount)
    }

    @Test
    fun `empty queue and stale restored ids are handled`() {
        val empty = SessionController(emptyList(), restoredCompletedBeatIds = setOf("b1"), restoredSkippedBeatIds = setOf("b2"))
        assertNull(empty.activeBeat)
        assertFalse(empty.isStintCompleted)
        assertEquals(0, empty.completedCount)
        assertEquals(0, empty.totalCount)
        assertEquals(0, empty.etaMinutes)

        val stale = SessionController(queue, restoredCompletedBeatIds = setOf("gone"), restoredSkippedBeatIds = setOf("stale"))
        assertEquals(0, stale.completedCount)
        assertEquals(setOf<String>(), stale.skippedBeatIds)
        assertEquals("b1", stale.activeBeat?.id)
    }

    @Test
    fun `duplicate ids in queue award evidence once`() {
        val duplicated = listOf(beat("b1"), beat("b1"), beat("b2"))
        val controller = SessionController(duplicated)
        assertEquals("b1", controller.completeBeat(duplicated[0])?.id)
        assertNull(controller.completeBeat(duplicated[1]))
        assertEquals(1, controller.completedCount)
        assertEquals("b2", controller.activeBeat?.id)
    }

    @Test
    fun `outgoing controls cannot resolve the next beat`() {
        val controller = SessionController(queue)
        assertNull(controller.completeActiveBeat("b2"))
        assertNull(controller.skipBeat("b2"))
        assertEquals("b1", controller.activeBeat?.id)
        assertEquals("b1", controller.completeActiveBeat("b1")?.id)
        assertNull(controller.completeActiveBeat("b1"))
        assertNull(controller.skipBeat("b1"))
        assertEquals("b2", controller.activeBeat?.id)
        assertEquals(1, controller.completedCount)
        assertTrue(controller.skippedBeatIds.isEmpty())
        assertEquals("b2", controller.skipBeat("b2")?.id)
        assertNull(controller.completeActiveBeat("b2"))
        assertEquals("b3", controller.activeBeat?.id)
        assertEquals(setOf("b2"), controller.skippedBeatIds)
    }

}
