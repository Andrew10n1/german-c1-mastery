package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SentenceLoopControllerTest {
    private val segs = listOf(LoopSegment(0, 0, 4_000), LoopSegment(1, 4_000, 9_000), LoopSegment(2, 9_000, 15_000))
    private val seeks = mutableListOf<Long>()
    private fun controller() = SentenceLoopController { seeks.add(it) }.also { it.setSegments(segs) }

    @Test fun withoutSegmentsNothingCanBeEnabled() {
        val c = SentenceLoopController { seeks.add(it) }
        assertFalse(c.available)
        assertFalse(c.enableAt(1_000))
        assertFalse(c.enabled)
        assertFalse(c.tick(5_000))
        assertNull(c.next(0)); assertNull(c.previous(0))
        assertTrue(seeks.isEmpty())
    }

    @Test fun unlimitedLoopRestartsAtEndEveryTime() {
        val c = controller()
        assertTrue(c.enableAt(5_000))
        assertEquals(1, c.lockedIndex)
        assertFalse(c.tick(8_900))
        repeat(10) { assertTrue(c.tick(9_000)) }
        assertEquals(List(10) { 4_000L }, seeks)
        assertTrue(c.enabled)
        assertEquals(11, c.pass)
    }

    @Test fun finiteLimitPlaysNTimesThenContinues() {
        val c = controller()
        c.setRepeatLimit(3)
        c.enableAt(1_000)
        assertEquals(1, c.pass)
        assertTrue(c.tick(4_000)); assertEquals(2, c.pass)
        assertTrue(c.tick(4_010)); assertEquals(3, c.pass)
        assertFalse(c.tick(4_020)) // third pass finished: no seek, loop off
        assertFalse(c.enabled)
        assertEquals(listOf(0L, 0L), seeks)
        assertFalse(c.tick(9_500)) // off: later sentences untouched
    }

    @Test fun learnerSeekRelocksAndResetsPassCount() {
        val c = controller()
        c.setRepeatLimit(2)
        c.enableAt(1_000)
        c.tick(4_000)
        assertEquals(2, c.pass)
        assertFalse(c.tick(12_000)) // dragged far past the end
        assertEquals(2, c.lockedIndex)
        assertEquals(1, c.pass)
        assertTrue(seeks.size == 1)
    }

    @Test fun previousAndNextKeepLoopStateAndResetPass() {
        val c = controller()
        c.enableAt(5_000)
        c.tick(9_000)
        assertEquals(9_000L, c.next(6_000))
        assertEquals(2, c.lockedIndex); assertEquals(1, c.pass)
        assertNull(c.next(14_000))
        assertEquals(4_000L, c.previous(9_500)) // within 1.5 s of the start -> sentence before
        assertEquals(1, c.lockedIndex)
    }

    @Test fun jumpsWhileOffDoNotEnableTheLoop() {
        val c = controller()
        assertEquals(4_000L, c.next(1_000))
        assertFalse(c.enabled)
        assertEquals(0, c.pass)
    }

    @Test fun repeatLimitCyclesAndRejectsUnknownValues() {
        val c = controller()
        val seen = (1..4).map { c.cycleRepeatLimit(); c.repeatLimit }
        assertEquals(listOf(2, 3, 5, 0), seen)
        c.setRepeatLimit(7)
        assertEquals(SentenceLoopController.UNLIMITED, c.repeatLimit)
    }

    @Test fun disableAndSegmentChangesAreSafe() {
        val c = controller()
        c.enableAt(10_000)
        c.setSegments(segs.take(1))
        assertEquals(0, c.lockedIndex)
        c.setSegments(emptyList())
        assertFalse(c.enabled)
    }

    @Test fun labels() {
        assertEquals("∞", SentenceLoopController.limitLabel(0))
        assertEquals("3×", SentenceLoopController.limitLabel(3))
        assertEquals("Durchgang 2 von 3", SentenceLoopController.passLabel(2, 3))
        assertEquals("Durchgang 4", SentenceLoopController.passLabel(4, 0))
        assertEquals("unbegrenzt", SentenceLoopController.limitSpoken(0))
    }
}
