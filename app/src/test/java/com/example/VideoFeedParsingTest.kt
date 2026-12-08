package com.example

import com.example.audio.PodcastFeedSpec
import com.example.audio.PodcastRssClient
import com.example.audio.VideoFeedLibrary
import com.example.domain.engine.VideoSourcePolicy
import java.net.InetAddress
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Video feeds (8 Dec 2026): video enclosures become [com.example.audio.PodcastEpisodeItem.videoUrl] only for video feeds on permitted hosts. */
class VideoFeedParsingTest {
    private val previous = PodcastRssClient.hostResolver

    @Before fun dns() {
        val public = byteArrayOf(93.toByte(), 184.toByte(), 216.toByte(), 34.toByte())
        PodcastRssClient.hostResolver = { host -> arrayOf(InetAddress.getByAddress(host, public)) }
    }

    @After fun restore() { PodcastRssClient.hostResolver = previous }

    private fun spec(video: Boolean) = PodcastFeedSpec(
        id = "v", name = "Video", categoryDe = "Nachrichten", rssUrl = "https://www.tagesschau.de/feed.xml",
        websiteUrl = "https://www.tagesschau.de", video = video
    )

    private val xml = """<?xml version="1.0" encoding="UTF-8"?>
        <rss version="2.0"><channel><title>tagesschau</title>
        <item><title>Sendung eins</title><link>https://www.tagesschau.de/eins</link><pubDate>Mon, 07 Dec 2026 20:00:00 +0100</pubDate>
        <enclosure url="https://tagesschau-progressive.ard-mcdn.de/video/2026/1207/a.webxl.h264.mp4" type="video/mp4" length="1"/></item>
        <item><title>Fremder Host</title><pubDate>Mon, 07 Dec 2026 20:00:00 +0100</pubDate>
        <enclosure url="https://cdn.unknown-video-host.net/b.mp4" type="video/mp4" length="1"/></item>
        </channel></rss>""".trimIndent()

    @Test fun videoFeedKeepsPermittedVideoEnclosuresOnly() {
        val items = PodcastRssClient.parseRssXml(xml, spec(video = true))
        assertEquals(listOf("Sendung eins"), items.map { it.title })
        assertEquals("https://tagesschau-progressive.ard-mcdn.de/video/2026/1207/a.webxl.h264.mp4", items[0].videoUrl)
        assertEquals("", items[0].audioUrl)
    }

    @Test fun audioFeedIgnoresVideoOnlyItems() {
        assertTrue(PodcastRssClient.parseRssXml(xml, spec(video = false)).isEmpty())
    }

    @Test fun audioItemsInAnAudioFeedHaveNoVideoUrl() {
        val audio = xml.replace("type=\"video/mp4\"", "type=\"audio/mpeg\"").replace(".mp4", ".mp3")
        val items = PodcastRssClient.parseRssXml(audio, spec(video = false))
        assertTrue(items.isNotEmpty())
        assertNull(items[0].videoUrl)
    }

    @Test fun everyLibraryFeedIsAVideoFeedOnHttps() {
        assertTrue(VideoFeedLibrary.feeds.isNotEmpty())
        VideoFeedLibrary.feeds.forEach { f ->
            assertTrue(f.id, f.video)
            assertTrue(f.id, f.rssUrl.startsWith("https://"))
            assertTrue(f.id, f.id.startsWith("video_"))
        }
        assertEquals(VideoFeedLibrary.feeds.size, VideoFeedLibrary.feeds.map { it.id }.toSet().size)
        assertTrue(VideoFeedLibrary.mediaHosts.all { VideoSourcePolicy.isPermittedDirectMedia("https://$it/x.mp4") })
    }
}
