package com.example

import com.example.audio.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class PublishedTranscriptTest {
    @Test fun podcastFeedCarriesPublishedTranscriptWithoutInventingOne() {
        val feed = PodcastRssClient.feeds.last()
        val episodes = PodcastRssClient.parseRssXml("""
            <rss xmlns:podcast="https://podcastindex.org/namespace/1.0"><channel><item>
            <title>Gespräch</title><link>https://example.org/episode</link>
            <enclosure url="https://example.org/audio.mp3" type="audio/mpeg"/>
            <podcast:transcript url="https://example.org/transcript.vtt" type="text/vtt"/>
            </item><item><title>Ohne Transkript</title><description>Nur Beschreibung</description>
            <enclosure url="https://example.org/other.mp3" type="audio/mpeg"/></item></channel></rss>
        """.trimIndent(), feed)
        assertEquals("https://example.org/transcript.vtt", episodes[0].transcriptUrl)
        assertEquals("https://example.org/episode", episodes[0].sourceUrl)
        assertNull(episodes[1].transcriptUrl)
    }
    @Test fun captionsPreserveRealTimingAndWordText() {
        val parsed = PodcastTranscriptRepository.parse("""
            WEBVTT

            00:01.000 --> 00:03.500
            Wo schaffst du eigentlich?

            00:04.000 --> 00:06.000
            Ich arbeite in Stuttgart.
        """.trimIndent(), "text/vtt", "https://example.org/captions.vtt")
        assertEquals(1000L, parsed.cues.first().startMs)
        assertEquals(3500L, parsed.cues.first().endMs)
        assertTrue(parsed.text.contains("schaffst"))
        assertEquals("PUBLISHER_SUPPLIED_UNVERIFIED_TRANSCRIPT", parsed.provenance)
    }
    @Test fun webpageCannotMasqueradeAsTranscript() {
        assertThrows(IllegalArgumentException::class.java) {
            PodcastTranscriptRepository.parse("<html>Login required to read this page</html>", "text/plain", "https://example.org")
        }
    }
}
