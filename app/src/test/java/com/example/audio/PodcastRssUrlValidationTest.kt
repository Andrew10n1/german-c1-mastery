package com.example.audio

import java.net.InetAddress

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PodcastRssUrlValidationTest {
    @org.junit.Before
    fun installOfflineDns() = com.example.TestDns.install()

    @Test
    fun acceptsHttpsMediaUrl() {
        assertEquals("https://cdn.example.org/audio.mp3", PodcastRssClient.validHttpsUrl("https://cdn.example.org/audio.mp3"))
    }

    @Test
    fun rejectsCleartextMediaUrl() {
        assertNull(PodcastRssClient.validHttpsUrl("http://cdn.example.org/audio.mp3"))
    }

    @Test
    fun rejectsEmbeddedCredentials() {
        assertNull(PodcastRssClient.validHttpsUrl("https://user:secret@cdn.example.org/audio.mp3"))
    }

    @Test
    fun rejectsNonStandardPort() {
        assertNull(PodcastRssClient.validHttpsUrl("https://cdn.example.org:8080/audio.mp3"))
    }

    @Test
    fun rejectsLocalHostNames() {
        assertNull(PodcastRssClient.validHttpsUrl("https://localhost/audio.mp3"))
        assertNull(PodcastRssClient.validHttpsUrl("https://device.local/audio.mp3"))
    }

    @Test
    fun rejectsPrivateIpv4AndIpv6LiteralMediaHosts() {
        assertNull(PodcastRssClient.validHttpsUrl("https://127.0.0.1/audio.mp3"))
        assertNull(PodcastRssClient.validHttpsUrl("https://192.168.1.10/audio.mp3"))
        assertNull(PodcastRssClient.validHttpsUrl("https://[::1]/audio.mp3"))
    }

    @Test
    fun feedParserSkipsEpisodeWithInsecureEnclosure() {
        val feed = PodcastRssClient.feeds.first()
        val xml = """<rss><channel><item><title>Episode</title><enclosure url="http://example.org/audio.mp3" type="audio/mpeg"/></item></channel></rss>"""
        assertEquals(emptyList<PodcastEpisodeItem>(), PodcastRssClient.parseRssXml(xml, feed))
    }

    @Test
    fun feedParserUsesOnlyValidatedPublisherArtworkFromEpisodeOrChannel() {
        val feed = PodcastRssClient.feeds.first()
        val xml = """<rss xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd"><channel>
            <itunes:image href="https://cdn.example.org/show.jpg"/>
            <item><title>Folge eins</title><enclosure url="https://cdn.example.org/one.mp3" type="audio/mpeg"/>
                <itunes:image href="https://cdn.example.org/episode.jpg"/>
            </item>
            <item><title>Folge zwei</title><enclosure url="https://cdn.example.org/two.mp3" type="audio/mpeg"/></item>
            <item><title>Folge drei</title><enclosure url="https://cdn.example.org/three.mp3" type="audio/mpeg"/>
                <itunes:image href="http://cdn.example.org/insecure.jpg"/>
            </item>
        </channel></rss>""".trimIndent()

        val episodes = PodcastRssClient.parseRssXml(xml, feed)

        assertEquals(3, episodes.size)
        assertEquals("https://cdn.example.org/episode.jpg", episodes[0].artworkUrl)
        assertEquals("https://cdn.example.org/show.jpg", episodes[1].artworkUrl)
        assertEquals("https://cdn.example.org/show.jpg", episodes[2].artworkUrl)
    }

    @Test
    fun feedParserReadsValidatedStandardChannelImageUrl() {
        val feed = PodcastRssClient.feeds.first()
        val xml = """<rss><channel><image><url>https://cdn.example.org/show.jpg</url></image>
            <item><title>Folge</title><enclosure url="https://cdn.example.org/audio.mp3" type="audio/mpeg"/></item>
        </channel></rss>""".trimIndent()

        assertEquals(
            "https://cdn.example.org/show.jpg",
            PodcastRssClient.parseRssXml(xml, feed).single().artworkUrl
        )
    }

    @Test
    fun feedParserResolvesEachTranscriptAndEnclosureHostOnlyOnce() {
        val feed = PodcastRssClient.feeds.first()
        val previousResolver = PodcastRssClient.hostResolver
        val lookups = mutableMapOf<String, Int>()
        PodcastRssClient.hostResolver = { host ->
            lookups[host] = (lookups[host] ?: 0) + 1
            arrayOf(
                InetAddress.getByAddress(
                    host,
                    byteArrayOf(93.toByte(), 184.toByte(), 216.toByte(), 34.toByte())
                )
            )
        }
        try {
            val xml = """<rss><channel><item><title>Folge</title>
                <enclosure url="https://audio.example.org/episode.mp3" type="audio/mpeg"/>
                <transcript url="https://captions.example.org/episode.vtt" type="text/vtt"/>
            </item></channel></rss>""".trimIndent()

            val episode = PodcastRssClient.parseRssXml(xml, feed).single()

            assertEquals("https://audio.example.org/episode.mp3", episode.audioUrl)
            assertEquals("https://captions.example.org/episode.vtt", episode.transcriptUrl)
            assertEquals(
                mapOf("audio.example.org" to 1, "captions.example.org" to 1),
                lookups
            )
        } finally {
            PodcastRssClient.hostResolver = previousResolver
        }
    }

}
