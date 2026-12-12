package com.example

import com.example.audio.PublishedTranscriptCue
import com.example.domain.engine.FastSpeechDictation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 12 Dec 2026: fast-speech dictation picks the fastest usable timed cues, publisher text unchanged. */
class FastSpeechDictationTest {
    private fun cue(text: String, s: Long, e: Long) = PublishedTranscriptCue(text, s, e)

    @Test fun fastestUsableLinesFirstAndTextUnchanged() {
        val cues = listOf(
            cue("Na ja, das hab ich mir halt so gedacht, ne?", 0, 2_500),           // 9 words / 2.5 s = 3.6 w/s
            cue("Und dann sind wir einfach los, weißte?", 3_000, 5_000),             // 7 / 2 s = 3.5
            cue("Das ist ein langsam gelesener Satz.", 6_000, 12_000),              // 6 / 6 s = 1.0 (too slow)
            cue("[Musik]", 12_000, 14_000),
            cue("Ja.", 14_000, 14_400),
            cue("Zero length line with many words here", 0, 0)
        ) + PublishedTranscriptCue("Kein Zeitstempel, aber genug Wörter hier drin.")
        val lines = FastSpeechDictation.lines(cues)
        assertEquals(listOf("Na ja, das hab ich mir halt so gedacht, ne?", "Und dann sind wir einfach los, weißte?"), lines.map { it.text })
        assertTrue(lines.first().rate > lines.last().rate)
    }

    @Test fun capAndDuplicates() {
        val cues = (0 until 30).map { cue("Das gibt's doch gar nicht, oder? Nummer $it", it * 3_000L, it * 3_000L + 2_000) } +
            cue("Das gibt's doch gar nicht, oder? Nummer 0", 100_000, 102_000)
        val lines = FastSpeechDictation.lines(cues, max = 12)
        assertEquals(12, lines.size)
        assertEquals(lines.size, lines.map { it.text.lowercase() }.toSet().size)
    }
}
