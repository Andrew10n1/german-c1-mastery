package com.example

import com.example.audio.PodcastFeedSpec
import com.example.audio.PodcastRssClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.net.InetAddress

/**
 * 12 Dec 2026: Podlove feeds (Forschergeist, CRE, LNP) list each transcript twice, as WebVTT and as Podcast Index JSON.
 * The parser keeps VTT whatever the tag order (smaller file, same timing). Fake hosts resolve to a public literal, offline.
 */
class PodloveTranscriptFeedTest {
    private val feed = PodcastFeedSpec(id = "reg_forschergeist", name = "Forschergeist", categoryDe = "Metaebene",
        rssUrl = "https://feeds.example.org/fg/mp3", websiteUrl = "https://forschergeist.example.org/")
    private var previous: ((String) -> Array<InetAddress>)? = null

    @Before fun fakeDns() {
        previous = PodcastRssClient.hostResolver
        PodcastRssClient.hostResolver = { host -> arrayOf(InetAddress.getByAddress(host, byteArrayOf(93, 184.toByte(), 216.toByte(), 34))) }
    }
    @After fun restoreDns() { previous?.let { PodcastRssClient.hostResolver = it } }

    private fun item(title: String, transcripts: String) = """
        <item><title>$title</title><link>https://forschergeist.example.org/podcast/$title/</link>
        <enclosure url="https://forschergeist.example.org/podlove/file/1/s/feed/c/mp3/$title.mp3" type="audio/mpeg" length="1"/>
        $transcripts</item>"""

    private fun parse(vararg items: String) = PodcastRssClient.parseRssXml(
        """<rss xmlns:podcast="https://podcastindex.org/namespace/1.0"><channel><title>FG</title>${items.joinToString("")}</channel></rss>""", feed
    )

    @Test fun vttWinsOverJsonInEitherOrder() {
        val vtt = """<podcast:transcript url="https://forschergeist.example.org/podcast/a/?podlove_transcript=webvtt" type="text/vtt"/>"""
        val json = """<podcast:transcript url="https://forschergeist.example.org/podcast/a/?podlove_transcript=json_podcastindex" type="application/json"/>"""
        val episodes = parse(item("fg100", vtt + json), item("fg099", json + vtt))
        episodes.forEach {
            assertEquals("text/vtt", it.transcriptMimeType)
            assertEquals("https://forschergeist.example.org/podcast/a/?podlove_transcript=webvtt", it.transcriptUrl)
        }
    }

    @Test fun jsonAloneIsKeptAndUnknownTypesAreIgnored() {
        val json = """<podcast:transcript url="https://forschergeist.example.org/t.json" type="application/json"/>"""
        val html = """<podcast:transcript url="https://forschergeist.example.org/t.html" type="text/html"/>"""
        val episodes = parse(item("a", html + json), item("b", html))
        assertEquals("application/json", episodes[0].transcriptMimeType)
        assertEquals("https://forschergeist.example.org/t.json", episodes[0].transcriptUrl)
        assertNull(episodes[1].transcriptUrl)
        assertNull(episodes[1].transcriptMimeType)
    }

    @Test fun insecureTranscriptLinkIsNotTaken() {
        val episodes = parse(item("a", """<podcast:transcript url="http://forschergeist.example.org/t.vtt" type="text/vtt"/>"""))
        assertNull(episodes[0].transcriptUrl)
    }
}

class TolerantVttTest {
    @Test fun badCueIsSkippedNotFatal() {
        val parsed = com.example.audio.PodcastTranscriptRepository.parse("""
            WEBVTT

            1
            00:00:01.000 --> 00:00:03.000
            <v Tim Pritlove>Ja, hallo und herzlich willkommen zur Freak Show.

            2
            00:00:03.000 --> 00:00:03.000
            leer

            3
            00:00:04.000 --> kaputt
            kaputt

            4
            00:00:05.000 --> 00:00:07.500
            <v Linus>Na, das wird ja wieder was heute.
        """.trimIndent(), "text/vtt", "https://example.org/fs.vtt")
        assertEquals(2, parsed.cues.size)
        assertEquals("Ja, hallo und herzlich willkommen zur Freak Show.", parsed.cues[0].text)
        assertEquals(7500L, parsed.cues[1].endMs)
    }
}
