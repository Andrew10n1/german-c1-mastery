package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiktatTransportTest {
    private class Audio : DiktatAudio {
        val callbacks = mutableListOf<(DiktatAudioState) -> Unit>()
        var stopped = 0
        override fun play(cue: DiktatAudioCue, onState: (DiktatAudioState) -> Unit) {
            callbacks += onState
            onState(DiktatAudioState.Loading)
        }
        override fun stop() { stopped++ }
    }

    @Test fun startAndStopAreNotEvidenceAndLateReceiptCannotUnlock() {
        val audio = Audio()
        val transport = DiktatTransport(audio, DiktatAudioCue("example.mp3"))
        transport.toggle()
        assertEquals(DiktatAudioState.Loading, transport.state)
        audio.callbacks.single()(DiktatAudioState.Playing)
        assertFalse(transport.heard)
        transport.toggle()
        assertEquals(1, audio.stopped)
        audio.callbacks.single()(DiktatAudioState.Heard)
        assertFalse(transport.heard)
        assertEquals(DiktatAudioState.Idle, transport.state)
    }

    @Test fun failureIsNotEvidenceAndOnlyCurrentCompletedPlaybackUnlocks() {
        val audio = Audio()
        val transport = DiktatTransport(audio, DiktatAudioCue("example.mp3"))
        transport.toggle()
        audio.callbacks.single()(DiktatAudioState.Failed)
        assertFalse(transport.heard)
        transport.toggle()
        audio.callbacks.first()(DiktatAudioState.Heard)
        assertFalse(transport.heard)
        audio.callbacks.last()(DiktatAudioState.Playing)
        audio.callbacks.last()(DiktatAudioState.Heard)
        assertTrue(transport.heard)
        transport.stop(reset = true)
        assertFalse(transport.heard)
        assertEquals(DiktatAudioState.Idle, transport.state)
    }
}
