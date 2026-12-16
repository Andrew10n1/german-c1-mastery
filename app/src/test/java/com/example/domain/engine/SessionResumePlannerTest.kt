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

    @Test
    fun `the assessment start survives navigation but never transfers to another queue or day`() {
        val started = SessionResumePlanner.recordAssessmentWindowStart(emptyMap(), SessionLength.STANDARD, queue, today, 1234L)
        val completed = SessionResumePlanner.record(started, SessionLength.STANDARD, queue, "b1", skipped = false, todayEpochDay = today)
        val skipped = SessionResumePlanner.record(completed, SessionLength.STANDARD, queue, "b2", skipped = true, todayEpochDay = today)
        val again = SessionResumePlanner.recordAssessmentWindowStart(skipped, SessionLength.STANDARD, queue, today, 4567L)
        val stored = SessionResumePlanner.forLength(again, SessionLength.STANDARD)
        val restored = SessionResumePlanner.plan(stored, queue, today)
        assertEquals(1234L, restored.startedAtMs)
        assertEquals(setOf("b1"), restored.completedBeatIds)
        assertEquals(setOf("b2"), restored.skippedBeatIds)
        assertEquals(0L, SessionResumePlanner.plan(stored, queue, today + 1).startedAtMs)
        assertEquals(0L, SessionResumePlanner.plan(stored, queue.reversed(), today).startedAtMs)
        assertEquals(0L, SessionResumePlanner.forLength(again, SessionLength.QUICK).startedAtMs)
    }

    // --- Task 5: skipped/completed/unfinished persistence ---

    @Test
    fun `skipped beat is restored as skipped, not completed`() {
        val stored = SessionResumePlanner.StoredProgress(
            epochDay = today, queueSignature = signature,
            completedBeatIds = emptySet(), skippedBeatIds = setOf("b1")
        )
        val plan = SessionResumePlanner.plan(stored, queue, today)
        assertEquals(setOf("b1"), plan.skippedBeatIds)
        assertEquals(emptySet<String>(), plan.completedBeatIds)
        // b1 skipped -> next unfinished beat is b2
        assertEquals(1, plan.pinnedBeatIndex)
    }

    @Test
    fun `completion wins over a prior skip for the same beat`() {
        val stored = SessionResumePlanner.StoredProgress(
            epochDay = today, queueSignature = signature,
            completedBeatIds = setOf("b1"), skippedBeatIds = setOf("b1")
        )
        val plan = SessionResumePlanner.plan(stored, queue, today)
        assertEquals(setOf("b1"), plan.completedBeatIds)
        assertEquals(emptySet<String>(), plan.skippedBeatIds)
    }

    @Test
    fun `skipped and completed beats are both excluded from unfinished recovery`() {
        val stored = SessionResumePlanner.StoredProgress(
            epochDay = today, queueSignature = signature,
            completedBeatIds = setOf("b1"), skippedBeatIds = setOf("b2")
        )
        val plan = SessionResumePlanner.plan(stored, queue, today)
        assertEquals(setOf("b1"), plan.completedBeatIds)
        assertEquals(setOf("b2"), plan.skippedBeatIds)
        assertEquals(2, plan.pinnedBeatIndex) // b3 is the only unfinished beat
    }

    @Test
    fun `skips from a stale day are ignored`() {
        val stored = SessionResumePlanner.StoredProgress(
            epochDay = today - 1, queueSignature = signature,
            completedBeatIds = emptySet(), skippedBeatIds = setOf("b1")
        )
        val plan = SessionResumePlanner.plan(stored, queue, today)
        assertEquals(emptySet<String>(), plan.skippedBeatIds)
        assertEquals(0, plan.pinnedBeatIndex)
    }

    @Test
    fun `skips from a regenerated queue are ignored`() {
        val regenerated = listOf(beat("b4"), beat("b5"))
        val stored = SessionResumePlanner.StoredProgress(
            epochDay = today, queueSignature = signature,
            completedBeatIds = emptySet(), skippedBeatIds = setOf("b1")
        )
        val plan = SessionResumePlanner.plan(stored, regenerated, today)
        assertEquals(emptySet<String>(), plan.skippedBeatIds)
        assertEquals(0, plan.pinnedBeatIndex)
    }

    @Test
    fun `skipped ids not in the current queue are dropped`() {
        val stored = SessionResumePlanner.StoredProgress(
            epochDay = today, queueSignature = signature,
            completedBeatIds = emptySet(), skippedBeatIds = setOf("b1", "stale")
        )
        val plan = SessionResumePlanner.plan(stored, queue, today)
        assertEquals(setOf("b1"), plan.skippedBeatIds)
    }

    // ---- 12 Dec 2026: progress is saved separately for Kurz, Standard and Lang ----

    private val quickQueue = listOf(beat("q1"), beat("q2"))

    @Test
    fun `switching length does not overwrite another length's progress`() {
        var all = emptyMap<SessionLength, SessionResumePlanner.StoredProgress>()
        all = SessionResumePlanner.record(all, SessionLength.STANDARD, queue, "b1", skipped = false, todayEpochDay = today)
        all = SessionResumePlanner.record(all, SessionLength.STANDARD, queue, "b2", skipped = false, todayEpochDay = today)
        // The learner switches to Kurz (different steps) and finishes one.
        all = SessionResumePlanner.record(all, SessionLength.QUICK, quickQueue, "q1", skipped = false, todayEpochDay = today)

        val standard = SessionResumePlanner.plan(SessionResumePlanner.forLength(all, SessionLength.STANDARD), queue, today)
        assertEquals(setOf("b1", "b2"), standard.completedBeatIds)
        assertEquals("resumes at the next unfinished step", 2, standard.pinnedBeatIndex)

        val quick = SessionResumePlanner.plan(SessionResumePlanner.forLength(all, SessionLength.QUICK), quickQueue, today)
        assertEquals(setOf("q1"), quick.completedBeatIds)
        assertEquals(1, quick.pinnedBeatIndex)
    }

    @Test
    fun `a length with no progress starts fresh`() {
        val all = SessionResumePlanner.record(emptyMap(), SessionLength.STANDARD, queue, "b1", skipped = false, todayEpochDay = today)
        val long = SessionResumePlanner.plan(SessionResumePlanner.forLength(all, SessionLength.LONG), queue, today)
        assertEquals(emptySet<String>(), long.completedBeatIds)
        assertEquals(0, long.pinnedBeatIndex)
    }

    @Test
    fun `record ignores a beat that is not in the queue`() {
        val all = SessionResumePlanner.record(emptyMap(), SessionLength.QUICK, quickQueue, "nope", skipped = false, todayEpochDay = today)
        assertTrue(all.isEmpty())
    }

    @Test
    fun `skip never overwrites a completed beat`() {
        var all = SessionResumePlanner.record(emptyMap(), SessionLength.QUICK, quickQueue, "q1", skipped = false, todayEpochDay = today)
        all = SessionResumePlanner.record(all, SessionLength.QUICK, quickQueue, "q1", skipped = true, todayEpochDay = today)
        assertEquals(setOf("q1"), SessionResumePlanner.forLength(all, SessionLength.QUICK).completedBeatIds)
        assertEquals(emptySet<String>(), SessionResumePlanner.forLength(all, SessionLength.QUICK).skippedBeatIds)
    }

    @Test
    fun `standard keeps the legacy unsuffixed storage keys`() {
        assertEquals("", SessionResumePlanner.storageSuffix(SessionLength.STANDARD))
        assertEquals("_quick", SessionResumePlanner.storageSuffix(SessionLength.QUICK))
        assertEquals("_long", SessionResumePlanner.storageSuffix(SessionLength.LONG))
    }

    // --- Bug sweep 12 Dec 2026: a started session keeps its queue when a rebuild renames a beat ---

    @Test
    fun `pin keeps the started queue when a rebuild renames a beat`() {
        val stored = SessionResumePlanner.StoredProgress(today, signature, completedBeatIds = setOf("b1"))
        // After an answer the probe beat id changed (b2 -> b2x) and the order moved.
        val rebuilt = listOf(beat("b3"), beat("b1"), beat("b2x"))
        val known = queue.associateBy { it.id }
        val pinned = SessionResumePlanner.pinnedQueue(stored, rebuilt, known, today)
        assertEquals(listOf("b1", "b2", "b3"), pinned?.map { it.id })
        // The pinned queue restores the progress, so the player resumes at b2 instead of the first beat.
        val plan = SessionResumePlanner.plan(stored, pinned!!, today)
        assertEquals(setOf("b1"), plan.completedBeatIds)
        assertEquals(1, plan.pinnedBeatIndex)
    }

    @Test
    fun `pin prefers the live copy of a beat so its content stays fresh`() {
        val stored = SessionResumePlanner.StoredProgress(today, signature, completedBeatIds = setOf("b1"))
        val fresh = beat("b3").copy(title = "fresh")
        val pinned = SessionResumePlanner.pinnedQueue(stored, listOf(fresh, beat("b1")), queue.associateBy { it.id }, today)
        assertEquals("fresh", pinned!!.last().title)
    }

    @Test
    fun `pin releases when a stored beat cannot be found`() {
        val stored = SessionResumePlanner.StoredProgress(today, signature, completedBeatIds = setOf("b1"))
        val rebuilt = listOf(beat("b1"), beat("b2x"), beat("b3"))
        assertEquals(null, SessionResumePlanner.pinnedQueue(stored, rebuilt, emptyMap(), today))
    }

    @Test
    fun `pin does nothing without progress, on another day, for an unchanged queue or a finished session`() {
        val rebuilt = listOf(beat("b3"), beat("b1"), beat("b2"))
        val known = queue.associateBy { it.id }
        val none = SessionResumePlanner.StoredProgress(today, signature, completedBeatIds = emptySet())
        assertEquals(null, SessionResumePlanner.pinnedQueue(none, rebuilt, known, today))
        val yesterday = SessionResumePlanner.StoredProgress(today - 1, signature, completedBeatIds = setOf("b1"))
        assertEquals(null, SessionResumePlanner.pinnedQueue(yesterday, rebuilt, known, today))
        val started = SessionResumePlanner.StoredProgress(today, signature, completedBeatIds = setOf("b1"))
        assertEquals(null, SessionResumePlanner.pinnedQueue(started, queue, known, today))
        val finished = SessionResumePlanner.StoredProgress(today, signature, setOf("b1", "b3"), setOf("b2"))
        assertEquals(null, SessionResumePlanner.pinnedQueue(finished, rebuilt, known, today))
        assertEquals(null, SessionResumePlanner.pinnedQueue(null, rebuilt, known, today))
    }

    @Test
    fun `a skipped beat alone is enough to pin`() {
        val stored = SessionResumePlanner.StoredProgress(today, signature, emptySet(), skippedBeatIds = setOf("b1"))
        val pinned = SessionResumePlanner.pinnedQueue(stored, listOf(beat("b2"), beat("b1"), beat("b3")), emptyMap(), today)
        assertEquals(listOf("b1", "b2", "b3"), pinned?.map { it.id })
    }
}
