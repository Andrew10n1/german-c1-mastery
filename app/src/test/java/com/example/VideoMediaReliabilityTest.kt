package com.example

import com.example.data.resource.ZdfVideoStreamResolver
import com.example.domain.engine.VideoPlayerState
import com.example.domain.engine.VideoSourcePolicy
import com.example.domain.engine.VideoTranscriptIngestion
import org.junit.Assert.*
import org.junit.Test

/**
 * Task 3 / Task 7: source-specific video policy and playback-state reliability.
 * Pure contracts — no device required; real-device verification is separate.
 */
class VideoMediaReliabilityTest {

    // --- Source policy matrix ---

    @Test
    fun `approved direct media URL uses native playback with controls`() {
        val decision = VideoSourcePolicy.decide(
            resourceUrl = "https://www.zdf.de/video/beitrag-100",
            directVideoUrl = "https://utstreaming.zdf.de/media/beitrag.mp4"
        )
        assertEquals(VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT, decision.mode)
        assertTrue(decision.nativeControlsAvailable)
        assertNotNull(decision.playbackUrl)
    }

    @Test
    fun `approved publisher page uses honest embedded playback without native controls`() {
        val decision = VideoSourcePolicy.decide("https://www.zdf.de/video/beitrag-100")
        assertEquals(VideoSourcePolicy.PlaybackMode.PUBLISHER_EMBED, decision.mode)
        assertFalse("Publisher embed must not claim native controls", decision.nativeControlsAvailable)
        assertTrue(decision.reasonDe.contains("Anbieter"))
    }

    @Test
    fun `unapproved or insecure sources fall back honestly`() {
        listOf(
            "http://www.zdf.de/video/beitrag-100",
            "https://unknown.example.org/video/1",
            "file:///sdcard/video.mp4"
        ).forEach { url ->
            val decision = VideoSourcePolicy.decide(url)
            assertEquals("$url must fall back", VideoSourcePolicy.PlaybackMode.EXTERNAL_FALLBACK, decision.mode)
            assertNull(decision.playbackUrl)
            assertFalse(decision.nativeControlsAvailable)
        }
    }

    @Test
    fun `direct media from unapproved host never becomes native playback`() {
        val decision = VideoSourcePolicy.decide(
            resourceUrl = "https://www.zdf.de/video/beitrag-100",
            directVideoUrl = "https://evil.example.net/track.mp4"
        )
        assertNotEquals(VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT, decision.mode)
    }

    @Test
    fun `approved HLS stream from publisher CDN is native playback`() {
        val stream = "https://zdfvod.akamaized.net/i/mp4/none/zdf/25/03/beitrag/v17.mp4.csmil/master.m3u8"
        assertTrue(VideoSourcePolicy.isPermittedDirectMedia(stream))
        val decision = VideoSourcePolicy.decide(
            resourceUrl = "https://www.zdf.de/video/beitrag-100",
            directVideoUrl = stream
        )
        assertEquals(VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT, decision.mode)
        assertTrue(decision.nativeControlsAvailable)
    }

    @Test
    fun `stream resolver accepts only approved hosts and declared VideoObject contentUrl`() {
        val html = """<html><script type="application/ld+json">
            {"@type":"VideoObject","name":"Beitrag","contentUrl":"https://zdfvod.akamaized.net/i/x/master.m3u8"}
            </script><script type="application/ld+json">
            {"@type":"Organization","contentUrl":"https://evil.example.net/x.mp4"}
            </script></html>""".trimIndent()
        assertEquals("https://zdfvod.akamaized.net/i/x/master.m3u8", ZdfVideoStreamResolver.extractContentUrl(html))
        assertNull(
            ZdfVideoStreamResolver.extractContentUrl(
                """<script type="application/ld+json">{"@type":"VideoObject","contentUrl":"https://evil.example.net/x.mp4"}</script>"""
            )
        )
        assertNull(ZdfVideoStreamResolver.extractContentUrl("""<script type="application/ld+json">{"@type":"VideoObject"}</script>"""))
    }

    @Test
    fun `stream resolver continues past a rejected VideoObject to a permitted one`() {
        // D-11: the old code returned null as soon as the first VideoObject's
        // contentUrl failed the policy check, instead of trying the next block.
        val html = """<html><script type="application/ld+json">
            {"@type":"VideoObject","name":"Falsch","contentUrl":"https://evil.example.net/x.mp4"}
            </script><script type="application/ld+json">
            {"@type":"VideoObject","name":"Richtig","contentUrl":"https://zdfvod.akamaized.net/i/x/master.m3u8"}
            </script></html>""".trimIndent()
        assertEquals("https://zdfvod.akamaized.net/i/x/master.m3u8", ZdfVideoStreamResolver.extractContentUrl(html))
    }

    @Test
    fun `approved host page without video evidence falls back honestly`() {
        // D-42: PUBLISHER_EMBED used to be granted to any page on an approved
        // host, including plain articles with no video.
        val article = VideoSourcePolicy.decide("https://www.zdf.de/nachrichten/artikel-100")
        assertEquals(VideoSourcePolicy.PlaybackMode.EXTERNAL_FALLBACK, article.mode)
        assertNull(article.playbackUrl)
        val embed = VideoSourcePolicy.decide("https://www.youtube-nocookie.com/embed/abc123")
        assertEquals(VideoSourcePolicy.PlaybackMode.PUBLISHER_EMBED, embed.mode)
    }

    @Test
    fun `extension-less media on a dedicated media CDN is native playback`() {
        // D-43: isPermittedDirectMedia used to reject every extension-less URL,
        // including real streams on hosts that serve media, not web pages.
        val stream = "https://zdfvod.akamaized.net/i/mp4/none/zdf/beitrag/master"
        assertTrue(VideoSourcePolicy.isPermittedDirectMedia(stream))
        val decision = VideoSourcePolicy.decide(
            resourceUrl = "https://www.zdf.de/video/beitrag-100",
            directVideoUrl = stream
        )
        assertEquals(VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT, decision.mode)
        // ...but an extension-less URL on a general publisher host is not media.
        assertFalse(VideoSourcePolicy.isPermittedDirectMedia("https://www.zdf.de/video/beitrag-100"))
        // ...and a web page on a media CDN is not media either.
        assertFalse(VideoSourcePolicy.isPermittedDirectMedia("https://zdfvod.akamaized.net/index.html"))
        assertFalse(VideoSourcePolicy.isPermittedDirectMedia("https://zdfvod.akamaized.net/"))
    }

    @Test
    fun `only approved publisher pages are eligible for stream resolution`() {
        assertTrue(VideoSourcePolicy.isApprovedPublisherPage("https://www.zdf.de/video/beitrag-100"))
        assertFalse(VideoSourcePolicy.isApprovedPublisherPage("https://evil.example.net/video/1"))
        assertFalse(VideoSourcePolicy.isApprovedPublisherPage("http://www.zdf.de/video/beitrag-100"))
    }

    @Test
    fun `caption claims reflect only reviewed study transcripts`() {
        val reviewed = VideoTranscriptIngestion.StudyOutcome.NotServed(
            "reason", VideoTranscriptIngestion.ReviewState.REVIEWED
        )
        val auto = VideoTranscriptIngestion.StudyOutcome.NotServed(
            "reason", VideoTranscriptIngestion.ReviewState.AUTO_FETCHED
        )
        assertTrue(VideoSourcePolicy.captionLabel(auto).contains("ungeprüft"))
        assertTrue(VideoSourcePolicy.captionLabel(reviewed).contains("nicht lesbar"))
        assertFalse("Auto captions must never be advertised as study text", VideoSourcePolicy.captionLabel(auto).contains("antippbar"))
    }

    // --- Playback state machine ---

    @Test
    fun `playback requires a source and no error`() {
        val noSource = VideoPlayerState()
        assertEquals(noSource, VideoPlayerState.onPlay(noSource))
        val errored = VideoPlayerState.onError(VideoPlayerState.forSource("s"), "boom")
        assertEquals(errored, VideoPlayerState.onPlay(errored))
    }

    @Test
    fun `play pause buffering and recovery transitions are defined`() {
        val s = VideoPlayerState.forSource("s")
        assertTrue(VideoPlayerState.onPlay(s).isPlaying)
        assertFalse(VideoPlayerState.onPause(VideoPlayerState.onPlay(s)).isPlaying)
        val buffering = VideoPlayerState.onBuffering(s)
        assertTrue(buffering.isBuffering)
        assertFalse(buffering.isPlaying)
        val error = VideoPlayerState.onError(buffering, "netzwerk")
        assertEquals("netzwerk", error.errorMessage)
        assertFalse(error.isPlaying)
        assertNull(VideoPlayerState.onRecovered(error).errorMessage)
    }

    @Test
    fun `seek is clamped to duration and ignored without a source`() {
        val s = VideoPlayerState.forSource("s").copy(durationMs = 120_000)
        assertEquals(120_000, VideoPlayerState.seek(s, 999_999).positionMs)
        assertEquals(0, VideoPlayerState.seek(s, -50).positionMs)
        assertEquals(VideoPlayerState(), VideoPlayerState.seek(VideoPlayerState(), 1000))
    }

    @Test
    fun `duration update clamps carried seek position`() {
        val s = VideoPlayerState.forSource("s").copy(positionMs = 5000)
        val updated = VideoPlayerState.withDuration(s, 2000)
        assertEquals(2000, updated.positionMs)
        assertEquals(2000, updated.durationMs)
        assertFalse(updated.isBuffering)
    }

    @Test
    fun `speed cycles through all declared rates`() {
        var s = VideoPlayerState.forSource("s")
        val seen = mutableSetOf<Float>()
        repeat(VideoPlayerState.SPEEDS.size + 1) {
            seen += VideoPlayerState.speedAt(s.speedIndex)
            s = VideoPlayerState.cycleSpeed(s)
        }
        assertEquals(VideoPlayerState.SPEEDS.toSet(), seen)
    }

    @Test
    fun `source switch and release reset transient playback state`() {
        val s = VideoPlayerState.forSource("old").copy(isPlaying = true, positionMs = 4000, isFullscreen = true)
        val switched = VideoPlayerState.switchSource(s, "new")
        assertEquals("new", switched.sourceKey)
        assertEquals(0, switched.positionMs)
        assertFalse(switched.isPlaying)
        assertFalse(switched.isFullscreen)
        assertEquals(1, switched.generation)
        val released = VideoPlayerState.released(switched.copy(isPlaying = true, positionMs = 1000))
        assertFalse(released.isPlaying)
        assertEquals(0, released.positionMs)
        assertEquals(0, released.durationMs)
        assertEquals(2, released.generation)
    }

    @Test
    fun `fullscreen toggles without affecting playback`() {
        val s = VideoPlayerState.onPlay(VideoPlayerState.forSource("s"))
        val full = VideoPlayerState.toggleFullscreen(s)
        assertTrue(full.isFullscreen)
        assertTrue(full.isPlaying)
        assertFalse(VideoPlayerState.toggleFullscreen(full).isFullscreen)
    }
}
