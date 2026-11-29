package com.example.ui.components

import com.example.audio.PublishedTranscriptCue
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

    // §04 LISTEN (29 Nov 2026, UNRUN — no JDK/SDK in this workspace):
    // expression discovery seeks to the first cue that actually speaks the
    // phrase; nothing is found for a blank phrase or a phrase the transcript
    // never speaks.
    @Test
    fun firstCueForPhraseFindsFirstOccurrence() {
        val cues = listOf(
            PublishedTranscriptCue("Wir beginnen mit der Debatte.", 0L, 5_000L),
            PublishedTranscriptCue("Die Energiewende prägt die Debatte.", 5_000L, 11_000L),
            PublishedTranscriptCue("Noch einmal: die Energiewende.", 11_000L, 15_000L)
        )
        assertEquals(1, firstCueIndexForPhrase(cues, "Energiewende"))
        assertEquals(1, firstCueIndexForPhrase(cues, "  energiewende  "))
        assertEquals(0, firstCueIndexForPhrase(cues, "Debatte"))
    }

    @Test
    fun firstCueForPhraseReturnsMinusOneWhenAbsent() {
        val cues = listOf(
            PublishedTranscriptCue("Wir beginnen mit der Debatte.", 0L, 5_000L)
        )
        assertEquals(-1, firstCueIndexForPhrase(cues, "Klimaschutz"))
        assertEquals(-1, firstCueIndexForPhrase(cues, "   "))
        assertEquals(-1, firstCueIndexForPhrase(cues, ""))
        assertEquals(-1, firstCueIndexForPhrase(emptyList(), "Debatte"))
    }
}
