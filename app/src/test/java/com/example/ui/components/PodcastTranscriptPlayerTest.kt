package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PodcastTranscriptPlayerTest {

    @Test
    fun unknownDurationQueuesSeek() {
        assertNull(resolveSeekTarget(45_000, 0))
        assertNull(resolveSeekTarget(45_000, -1))
    }

    @Test
    fun knownDurationClampsSeek() {
        assertEquals(45_000, resolveSeekTarget(45_000, 120_000))
        assertEquals(0, resolveSeekTarget(-5_000, 120_000))
        assertEquals(120_000, resolveSeekTarget(999_000, 120_000))
    }
}
