package com.example

import com.example.audio.LiveTranscriptText
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PublishedTranscript
import com.example.audio.PublishedTranscriptCue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LiveTranscriptTextTest {
    private val url = "https://example.org/fg100?podlove_transcript=webvtt"
    private val episode = PodcastEpisodeItem(
        feedId = "reg_forschergeist", sourceName = "Forschergeist", title = "FG100 Stellarator",
        audioUrl = "https://example.org/fg100.mp3", pubDate = "", durationLabel = "", summaryDe = "",
        sourceUrl = "https://example.org/fg100/", transcriptUrl = url, transcriptMimeType = "text/vtt"
    )
    private val cues = List(12) { PublishedTranscriptCue("Satz $it über Plasma, Magnetfelder und die Frage, wie lange das noch dauert.", it * 1000L, it * 1000L + 900) }

    @Test fun publisherTranscriptBecomesPlainTextWithCredit() {
        val a = LiveTranscriptText.attachment(episode, PublishedTranscript(url, cues))
        assertNotNull(a); a!!
        assertEquals("FG100 Stellarator", a.title)
        assertEquals("Forschergeist", a.sourceName)
        assertEquals("https://example.org/fg100/", a.sourceUrl)
        assertEquals(false, a.text.contains("\n"))
    }

    @Test fun kiTranscriptShortTextAndForeignUrlAreRejected() {
        assertNull(LiveTranscriptText.attachment(episode, PublishedTranscript(url, cues, provenance = "AI_GENERATED")))
        assertNull(LiveTranscriptText.attachment(episode, PublishedTranscript(url, cues.take(1))))
        assertNull(LiveTranscriptText.attachment(episode, PublishedTranscript("https://other.example/t.vtt", cues)))
    }
}
