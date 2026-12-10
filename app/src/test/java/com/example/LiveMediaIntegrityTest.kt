package com.example

import com.example.audio.PodcastRssClient
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class LiveMediaIntegrityTest {
    @Test fun unknownFeedCannotSilentlyPlayAnUnrelatedShow() {
        assertThrows(IllegalArgumentException::class.java) { PodcastRssClient.requireFeedForId("not-a-feed") }
    }

    @Test fun tagesschauUsesEpisodeAudioEnclosureAndMatchingTranscript() {
        val feed = PodcastRssClient.requireFeedForId("tagesschau_100s")
        assertTrue(feed.rssUrl.contains("podcast-ts100-audio-100~podcast.xml"))
        val items = PodcastRssClient.parseRssXml("""
            <rss xmlns:podcast="https://podcastindex.org/namespace/1.0"><channel>
            <item><title>Nachrichten vom Testtag</title><pubDate>Sun, 22 Nov 2026</pubDate>
            <enclosure url="https://example.org/actual-episode.mp3" type="audio/mpeg"/>
            <podcast:transcript url="https://example.org/actual-episode.vtt" type="text/vtt"/>
            </item><item><title>Ältere Folge</title>
            <enclosure url="https://example.org/older.mp3" type="audio/mpeg"/>
            </item></channel></rss>
        """.trimIndent(), feed)
        assertEquals(2, items.size)
        assertEquals("Nachrichten vom Testtag", items.first().title)
        assertEquals("https://example.org/actual-episode.mp3", items.first().audioUrl)
        assertEquals("https://example.org/actual-episode.vtt", items.first().transcriptUrl)
        assertNull(items.last().transcriptUrl)
    }
}
