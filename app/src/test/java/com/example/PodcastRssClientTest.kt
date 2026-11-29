package com.example

import com.example.audio.PodcastFeedSpec
import com.example.audio.PodcastRssClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * RSS feed validation and parsing contracts (bug-scan fixes D-39, D-40, D-41).
 * Pure parsing — no network is fetched; the literal-IP URLs below are never
 * requested, they only exercise the validator.
 */
class PodcastRssClientTest {

    private val feed = PodcastFeedSpec(
        id = "test", name = "Test", categoryDe = "Test",
        rssUrl = "https://example.org/feed", websiteUrl = "https://example.org"
    )

    @Test
    fun `private literal addresses are rejected, public ones accepted`() {
        // D-39: literal-IP checks (deterministic, no DNS). The hostname path
        // (resolve + require all addresses public, fail closed) is not
        // unit-tested here — it needs live DNS.
        assertNull(PodcastRssClient.validHttpsUrl("https://10.0.0.5/episode.mp3"))
        assertNull(PodcastRssClient.validHttpsUrl("https://192.168.1.1/episode.mp3"))
        assertNull(PodcastRssClient.validHttpsUrl("https://127.0.0.1/episode.mp3"))
        assertNotNull(PodcastRssClient.validHttpsUrl("https://93.184.216.34/episode.mp3"))
    }

    @Test
    fun `enclosure mp3 substring in query does not count as audio`() {
        // D-40: the old code accepted any enclosure whose URL contained ".mp3"
        // anywhere, including the query string; a blank type also counted.
        val xml = """<?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0"><channel><title>Test</title>
            <item><title>Eins</title><pubDate>Mon, 01 Jan 2024 00:00:00 GMT</pubDate>
            <enclosure url="https://93.184.216.34/dl?id=1.mp3" type="" length="1"/>
            </item>
            <item><title>Zwei</title><pubDate>Mon, 01 Jan 2024 00:00:00 GMT</pubDate>
            <enclosure url="https://93.184.216.34/episode.mp3" type="audio/mpeg" length="1"/>
            </item>
            </channel></rss>""".trimIndent()
        val items = PodcastRssClient.parseRssXml(xml, feed)
        assertEquals(listOf("Zwei"), items.map { it.title })
    }

    @Test
    fun `missing duration is not labelled Live-MP3`() {
        // D-41: a missing duration used to be labelled "Live-MP3", implying a
        // live stream that does not exist.
        val xml = """<?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0"><channel><title>Test</title>
            <item><title>Eins</title><pubDate>Mon, 01 Jan 2024 00:00:00 GMT</pubDate>
            <enclosure url="https://93.184.216.34/episode.mp3" type="audio/mpeg" length="1"/>
            </item>
            </channel></rss>""".trimIndent()
        val items = PodcastRssClient.parseRssXml(xml, feed)
        assertEquals("—", items.single().durationLabel)
    }
}
