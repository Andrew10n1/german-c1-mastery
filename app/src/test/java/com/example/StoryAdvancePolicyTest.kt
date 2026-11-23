package com.example

import com.example.domain.engine.StoryAdvancePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryAdvancePolicyTest {
    @Test
    fun `no playing to stopped edge does nothing`() {
        val r = StoryAdvancePolicy.onPlayingStateChanged(false, false, 0, true)
        assertFalse(r.shouldAdvance)
        assertEquals(0, r.remainingSuppressedStops)
    }

    @Test
    fun `natural end advances when no stop pending`() {
        val r = StoryAdvancePolicy.onPlayingStateChanged(true, false, 0, true)
        assertTrue(r.shouldAdvance)
        assertEquals(0, r.remainingSuppressedStops)
    }

    @Test
    fun `suppressed stop consumes one and does not advance`() {
        val r = StoryAdvancePolicy.onPlayingStateChanged(true, false, 1, true)
        assertFalse(r.shouldAdvance)
        assertEquals(0, r.remainingSuppressedStops)
    }

    @Test
    fun `cannot advance on last line even without suppressed stop`() {
        val r = StoryAdvancePolicy.onPlayingStateChanged(true, false, 0, false)
        assertFalse(r.shouldAdvance)
    }
}
