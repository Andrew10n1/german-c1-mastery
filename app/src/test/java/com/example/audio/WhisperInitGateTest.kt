package com.example.audio

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhisperInitGateTest {
    @Test fun releaseDuringInitIsRemembered() {
        val gate = WhisperInitGate()
        gate.beginInit()
        assertTrue(gate.requestReleaseIfInitializing())
        assertTrue(gate.releaseWasRequested())
        gate.endInit()
    }

    @Test fun releaseWithoutInitIsNotRecorded() {
        val gate = WhisperInitGate()
        assertFalse(gate.requestReleaseIfInitializing())
        gate.beginInit()
        assertFalse(gate.releaseWasRequested())
    }

    @Test fun staleReleaseDoesNotAbortTheNextInit() {
        val gate = WhisperInitGate()
        gate.beginInit(); gate.requestReleaseIfInitializing(); gate.endInit()
        gate.beginInit()
        assertFalse(gate.releaseWasRequested())
    }
}
