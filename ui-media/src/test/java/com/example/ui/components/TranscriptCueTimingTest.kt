package com.example.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TranscriptCueTimingTest {

    @Test
    fun startIsInclusiveAndEndIsExclusive() {
        assertTrue(isTranscriptCueActive(1_000L, 2_000L, 1_000L, true))
        assertTrue(isTranscriptCueActive(1_000L, 2_000L, 1_999L, true))
        assertFalse(isTranscriptCueActive(1_000L, 2_000L, 2_000L, true))
    }

    @Test
    fun missingTimestampsNeverActivateACue() {
        assertFalse(isTranscriptCueActive(null, 2_000L, 1_500L, true))
        assertFalse(isTranscriptCueActive(1_000L, null, 1_500L, true))
    }

    @Test
    fun inactivePlayerDoesNotHighlightItsCue() {
        assertFalse(isTranscriptCueActive(1_000L, 2_000L, 1_500L, false))
    }

    @Test
    fun playheadOutsideCueDoesNotActivateIt() {
        assertFalse(isTranscriptCueActive(1_000L, 2_000L, 999L, true))
        assertFalse(isTranscriptCueActive(1_000L, 2_000L, 2_001L, true))
    }
}
