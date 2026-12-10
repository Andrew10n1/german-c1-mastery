package com.example.watch

import com.example.audio.PublishedTranscriptCue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class WatchModeTest {
    private val cues = listOf(
        PublishedTranscriptCue("Guten Abend.", 1_000L, 3_000L),
        PublishedTranscriptCue("Heute geht es um  die Energiewende.", 3_000L, 7_000L),
        PublishedTranscriptCue("Nur Text."),
    )

    @Test fun clipWindowPadsAndClampsAtZero() {
        assertEquals(750L..3_350L, SentenceMining.clipWindow(cues, 0))
        assertEquals(0L..3_350L, SentenceMining.clipWindow(listOf(PublishedTranscriptCue("A.", 100L, 2_000L)), 0))
    }

    @Test fun clipWindowCapsLengthAndDuration() {
        val long = listOf(PublishedTranscriptCue("Lang.", 0L, 90_000L))
        assertEquals(30_000L, SentenceMining.clipWindow(long, 0)!!.let { it.last - it.first })
        assertEquals(0L..2_500L, SentenceMining.clipWindow(listOf(PublishedTranscriptCue("Kurz.", 0L, 2_400L)), 0, durationMs = 2_500L))
    }

    @Test fun untimedCueHasNoWindowAndNoCard() {
        assertNull(SentenceMining.clipWindow(cues, 2))
        assertNull(SentenceMining.buildCard(cues, 2, "u", "t", null, TranscriptOrigin.ASR))
        assertNull(SentenceMining.buildCard(cues, 9, "u", "t", null, TranscriptOrigin.ASR))
    }

    @Test fun cueIndexAtFindsPlayingCueAndNothingFarPastTheEnd() {
        assertEquals(-1, SentenceMining.cueIndexAt(cues, 500L))
        assertEquals(0, SentenceMining.cueIndexAt(cues, 1_500L))
        assertEquals(1, SentenceMining.cueIndexAt(cues, 3_000L))
        assertEquals(1, SentenceMining.cueIndexAt(cues, 7_500L))
        assertEquals(-1, SentenceMining.cueIndexAt(cues, 20_000L))
    }

    @Test fun cardNormalisesWhitespaceAndKeepsProvenance() {
        val c = SentenceMining.buildCard(cues, 1, "https://x/v.mp4", "Tagesschau", " Today ", TranscriptOrigin.ASR, nowMs = 5L)!!
        assertEquals("Heute geht es um die Energiewende.", c.sentence)
        assertEquals("Today", c.translation)
        assertTrue(c.provenanceDe.contains("Automatische Erkennung"))
        assertTrue(c.provenanceDe.contains("Übersetzung maschinell"))
        assertNull(c.audioClipPath)
    }

    @Test fun sameSentenceGivesSameIdDifferentSentenceDoesNot() {
        val a = SentenceMining.buildCard(cues, 0, "u", "t", null, TranscriptOrigin.PUBLISHER_CAPTIONS)!!
        val b = SentenceMining.buildCard(cues, 0, "u", "t", "x", TranscriptOrigin.PUBLISHER_CAPTIONS)!!
        val c = SentenceMining.buildCard(cues, 1, "u", "t", null, TranscriptOrigin.PUBLISHER_CAPTIONS)!!
        assertEquals(a.id, b.id)
        assertNotEquals(a.id, c.id)
    }

    @Test fun storeRoundTripsDedupesAndDeletes() {
        val dir = Files.createTempDirectory("cards").toFile()
        val store = SentenceCardStore(dir)
        val a = SentenceMining.buildCard(cues, 0, "u", "t", null, TranscriptOrigin.PUBLISHER_CAPTIONS, nowMs = 1L)!!
        val b = SentenceMining.buildCard(cues, 1, "u", "t", "Today", TranscriptOrigin.ASR, nowMs = 2L)!!
        store.put(a); store.put(b.copy(audioClipPath = "/x/b.m4a")); store.put(a.copy(translation = "Good evening"))
        val all = store.all()
        assertEquals(listOf(b.id, a.id), all.map { it.id })
        assertEquals("/x/b.m4a", all[0].audioClipPath)
        assertEquals(TranscriptOrigin.ASR, all[0].origin)
        assertEquals("Good evening", store.get(a.id)!!.translation)
        File(dir, "junk.json").writeText("{")
        assertEquals(2, store.all().size)
        store.delete(a.id)
        assertNull(store.get(a.id))
        assertNotNull(store.get(b.id))
    }
}
