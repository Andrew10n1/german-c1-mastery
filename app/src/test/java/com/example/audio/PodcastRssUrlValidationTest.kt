package com.example.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PodcastRssUrlValidationTest {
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
}
