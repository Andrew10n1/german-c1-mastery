package com.example.ui

import com.example.domain.engine.SessionLength
import com.example.domain.engine.SessionResumePlanner.StoredProgress
import org.junit.Assert.*
import org.junit.Test

class SessionPlaceWritesTest {
    private val standard = SessionLength.STANDARD
    private val short = SessionLength.entries.first { it != standard }
    private val start = StoredProgress(40, "a|b|c", emptySet())
    private val first = start.copy(completedBeatIds = setOf("a"))
    private val later = first.copy(skippedBeatIds = setOf("b"))

    @Test fun olderDiskEmissionCannotMoveTheLearnerBackAfterTwoTaps() {
        val ledger = SessionPlaceWrites()
        ledger.observe(mapOf(standard to start))
        val previous = requireNotNull(ledger.stage(standard, first, 3))
        val latest = requireNotNull(ledger.stage(standard, later, 3))
        assertFalse(ledger.owns(previous))
        ledger.observe(mapOf(standard to first))
        ledger.fail(previous)
        assertEquals(later, ledger.visible.getValue(standard))
        assertEquals(SessionPlaceWriteState.Saving, ledger.writeStates[standard])
        ledger.observe(mapOf(standard to later))
        assertFalse(ledger.owns(latest))
        assertEquals(emptyMap<SessionLength, SessionPlaceWriteState>(), ledger.writeStates)
        assertEquals(setOf("a"), ledger.visible.getValue(standard).completedBeatIds)
        assertEquals(setOf("b"), ledger.visible.getValue(standard).skippedBeatIds)
    }

    @Test fun failureKeepsMemorySeparateFromWhatTheNextProcessCanRestore() {
        val ledger = SessionPlaceWrites()
        ledger.observe(mapOf(standard to first))
        val failed = requireNotNull(ledger.stage(standard, later, 3))
        ledger.fail(failed)
        assertEquals(later, ledger.visible[standard])
        assertEquals(SessionPlaceWriteState.Failed, ledger.writeStates[standard])
        val restarted = SessionPlaceWrites()
        restarted.observe(mapOf(standard to first))
        assertEquals(first, restarted.visible[standard])
        val retry = requireNotNull(ledger.retry(standard))
        assertNotEquals(failed, retry)
        assertNull(ledger.retry(standard))
        assertEquals(SessionPlaceWriteState.Saving, ledger.writeStates[standard])
        ledger.observe(mapOf(standard to later))
        assertEquals(later, ledger.visible[standard])
        assertTrue(ledger.writeStates.isEmpty())
    }

    @Test fun lengthsRemainIndependentAndAnExplicitWipeDisownsQueuedSaves() {
        val ledger = SessionPlaceWrites()
        val a = requireNotNull(ledger.stage(standard, first, 3))
        val b = requireNotNull(ledger.stage(short, start, 1))
        ledger.observe(mapOf(standard to first))
        assertFalse(ledger.owns(a))
        assertTrue(ledger.owns(b))
        ledger.abandonPending()
        assertFalse(ledger.owns(b))
        ledger.observe(emptyMap())
        assertTrue(ledger.visible.isEmpty())
        assertTrue(ledger.writeStates.isEmpty())
    }
}
