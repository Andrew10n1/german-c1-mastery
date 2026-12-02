package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackTimeFormatterTest {

    @Test
    fun `formats elapsed minutes and seconds`() {
        assertEquals("0:00", formatPlaybackTimeMs(0))
        assertEquals("0:06", formatPlaybackTimeMs(6_000))
        assertEquals("8:42", formatPlaybackTimeMs(522_000))
        assertEquals("22:16", formatPlaybackTimeMs(1_336_000))
    }

    @Test
    fun `clamps negative milliseconds to zero`() {
        assertEquals("0:00", formatPlaybackTimeMs(-5_000))
    }

    @Test
    fun `keeps elapsed minutes above one hour`() {
        assertEquals("59:59", formatPlaybackTimeMs(3_599_000))
        assertEquals("60:00", formatPlaybackTimeMs(3_600_000))
    }
}
