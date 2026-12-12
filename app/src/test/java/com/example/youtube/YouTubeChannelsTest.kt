package com.example.youtube

import com.example.data.resource.InterestTopics
import com.example.data.resource.LiveVideoPool
import com.example.domain.engine.VideoSourcePolicy
import com.example.domain.model.C1SkillDomain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Registry, feed parsing (real captured feed), embed helper, caption parsing (inline format samples), policy and picker. */
class YouTubeChannelsTest {

    private fun resource(name: String) = javaClass.classLoader!!.getResourceAsStream(name)!!.bufferedReader().readText()

    @Before fun setUp() = LiveVideoPool.clear()
    @After fun tearDown() = LiveVideoPool.clear()

    // ---- registry ----
    @Test fun registryIsWellFormedAndEasyGermanComesFirst() {
        val ch = YouTubeChannelRegistry.channels
        assertEquals("yt_easy_german", ch.first().id)
        assertEquals(ch.size, ch.map { it.id }.toSet().size)
        assertEquals(ch.size, ch.map { it.channelId }.toSet().size)
        ch.forEach {
            assertTrue(it.name, Regex("UC[A-Za-z0-9_-]{22}").matches(it.channelId))
            assertTrue(it.name, it.topics.isNotEmpty() && it.topics.all { t -> t in InterestTopics.ALL })
            assertEquals("https://www.youtube.com/feeds/videos.xml?channel_id=${it.channelId}", it.feedUrl)
        }
        assertTrue("UMGANGSSPRACHE" in YouTubeChannelRegistry.byId("yt_easy_german")!!.tags)
        assertTrue("UMGANGSSPRACHE" in YouTubeChannelRegistry.byId("yt_holzkopf")!!.tags)
    }

    @Test fun dailyPickGivesTwoInformalSlotsAndReachesEveryChannel() {
        val informal = YouTubeChannelRegistry.informal
        assertTrue(informal.size >= 12)
        assertTrue(informal.count { "SCHWAEBISCH" in it.tags } >= 2)
        val seen = mutableSetOf<String>()
        for (day in 0 until 60) {
            val pick = YouTubeChannelRegistry.dailyPick(day)
            assertEquals(3, pick.size)
            assertEquals(3, pick.map { it.id }.toSet().size)
            assertEquals(2, pick.count { it in informal })
            seen += pick.map { it.id }
        }
        assertEquals(YouTubeChannelRegistry.channels.map { it.id }.toSet(), seen)
    }

    @Test fun catalogueLinkOutsMapToInAppChannels() {
        assertEquals("yt_easy_german", YouTubeChannelRegistry.forResourceUrl("https://www.youtube.com/@EasyGerman")?.id)
        assertEquals("yt_arte", YouTubeChannelRegistry.forResourceUrl("https://www.arte.tv/de/")?.id)
        assertEquals("yt_terra_x_history", YouTubeChannelRegistry.forResourceUrl("https://www.zdf.de/doku-wissen/terra-x-100")?.id)
        assertNull(YouTubeChannelRegistry.forResourceUrl("https://www.deutschlandfunk.de/"))
    }

    // ---- feed parsing: real capture of the Easy German feed (see resources/youtube/SOURCE.txt) ----
    @Test fun parsesRealEasyGermanFeed() {
        val videos = YouTubeFeedParser.parse(resource("youtube/easy_german_feed.xml"), "UCbxb2fqe9oNgglAoYqsYOtQ")
        assertEquals(3, videos.size)
        val first = videos[0]
        assertEquals("Hlc-edUW4Fc", first.videoId)
        assertEquals("Smalltalk über Essen", first.title)
        assertEquals("UCbxb2fqe9oNgglAoYqsYOtQ", first.channelId)
        assertEquals("Easy German", first.channelName)
        assertTrue(first.isShort)
        assertTrue(first.published.startsWith("2026-12-08"))
        assertTrue(first.thumbnailUrl!!.startsWith("https://"))
        assertEquals(listOf(true, false, false), videos.map { it.isShort })
        assertEquals("Life in the Alps, Austrian Dialect & Local Food", videos[1].title) // &amp; decoded
        assertTrue(videos.all { YouTubeEmbed.isValidId(it.videoId) })
    }

    @Test fun emptyOrBrokenFeedYieldsNoVideosInsteadOfThrowing() {
        assertTrue(YouTubeFeedParser.parse("").isEmpty())
        assertTrue(YouTubeFeedParser.parse("<html>429</html>").isEmpty())
        assertTrue(YouTubeFeedParser.parse("<entry><yt:videoId>bad</yt:videoId><title>x</title></entry>").isEmpty())
    }

    // ---- embed helper ----
    @Test fun videoIdExtractionAndEmbedUrl() {
        assertEquals("Hlc-edUW4Fc", YouTubeEmbed.videoIdOf("https://www.youtube.com/watch?v=Hlc-edUW4Fc&t=3"))
        assertEquals("Hlc-edUW4Fc", YouTubeEmbed.videoIdOf("https://youtu.be/Hlc-edUW4Fc"))
        assertEquals("Hlc-edUW4Fc", YouTubeEmbed.videoIdOf("https://www.youtube.com/shorts/Hlc-edUW4Fc"))
        assertNull(YouTubeEmbed.videoIdOf("http://www.youtube.com/watch?v=Hlc-edUW4Fc"))
        assertNull(YouTubeEmbed.videoIdOf("https://evil.example.com/watch?v=Hlc-edUW4Fc"))
        assertNull(YouTubeEmbed.videoIdOf("https://www.youtube.com/@EasyGerman"))
        assertEquals("https://www.youtube-nocookie.com/embed/Hlc-edUW4Fc", YouTubeEmbed.embedUrl("Hlc-edUW4Fc"))
    }

    @Test fun playerErrorsMapToTheOpenOnYouTubeFallback() {
        assertEquals(YouTubeEmbed.PlayerError.EMBEDDING_DISABLED, YouTubeEmbed.errorFor(101))
        assertEquals(YouTubeEmbed.PlayerError.EMBEDDING_DISABLED, YouTubeEmbed.errorFor(150))
        assertEquals(YouTubeEmbed.PlayerError.UNAVAILABLE, YouTubeEmbed.errorFor(100))
        assertTrue(YouTubeEmbed.errorFor(101).opensOnYouTube)
        assertFalse(YouTubeEmbed.errorFor(5).opensOnYouTube)
    }

    @Test fun playerHtmlUsesOfficialNocookieIframeApiOnly() {
        val html = YouTubeEmbed.playerHtml("Hlc-edUW4Fc")
        assertTrue("https://www.youtube.com/iframe_api" in html)
        assertTrue("https://www.youtube-nocookie.com" in html)
        assertTrue("videoId:'Hlc-edUW4Fc'" in html)
        assertTrue("SonareYT.onError" in html && "getCurrentTime" in html && "seekTo" in html)
        val bad = runCatching { YouTubeEmbed.playerHtml("x';alert(1)//") }
        assertTrue(bad.isFailure)
    }

    // ---- policy ----
    @Test fun policyAllowsOnlyTheNocookieEmbedNotWatchPages() {
        assertEquals(
            VideoSourcePolicy.PlaybackMode.PUBLISHER_EMBED,
            VideoSourcePolicy.decide(YouTubeEmbed.embedUrl("Hlc-edUW4Fc")).mode
        )
        assertEquals(
            VideoSourcePolicy.PlaybackMode.EXTERNAL_FALLBACK,
            VideoSourcePolicy.decide("https://www.youtube.com/watch?v=Hlc-edUW4Fc").mode
        )
        assertFalse(VideoSourcePolicy.isPermittedDirectMedia(YouTubeEmbed.embedUrl("Hlc-edUW4Fc")))
    }

    // ---- captions: INLINE FORMAT SAMPLES written from the documented json3 / track-list shape.
    // No real capture was obtainable (timedtext answered with an empty body), so these prove the parser, not YouTube's behaviour. ----
    private val json3Sample = """{"wireMagic":"pb3","events":[
      {"tStartMs":0,"dDurationMs":2000,"id":1,"wpWinPosId":1},
      {"tStartMs":640,"dDurationMs":2500,"segs":[{"utf8":"Hallo und"},{"utf8":" willkommen","tOffsetMs":400}]},
      {"tStartMs":3200,"dDurationMs":2000,"aAppend":1,"segs":[{"utf8":"\n"}]},
      {"tStartMs":3300,"dDurationMs":3000,"segs":[{"utf8":"bei Easy\nGerman."}]}]}"""

    @Test fun parsesJson3IntoTimedCues() {
        val cues = YouTubeCaptionParser.parseJson3(json3Sample)
        assertEquals(listOf("Hallo und willkommen", "bei Easy German."), cues.map { it.text })
        assertEquals(640L, cues[0].startMs)
        assertEquals(3140L, cues[0].endMs)
        assertEquals(-1, YouTubeCaptionParser.activeIndex(cues, 100))
        assertEquals(0, YouTubeCaptionParser.activeIndex(cues, 1000))
        assertEquals(1, YouTubeCaptionParser.activeIndex(cues, 4000))
    }

    @Test fun emptyOrUnreadableCaptionResponsesAreRejectedNeverInvented() {
        assertTrue(runCatching { YouTubeCaptionParser.parseJson3("") }.isFailure)          // what the sandbox actually received
        assertTrue(runCatching { YouTubeCaptionParser.parseJson3("""{"events":[]}""") }.isFailure)
        assertTrue(runCatching { YouTubeCaptionParser.parseJson3("<html>") }.isFailure)
    }

    @Test fun trackListPrefersUploaderCaptionsAndLabelsKindsApart() {
        val list = """<transcript_list docid="1"><track id="0" name="" lang_code="de" kind="asr"/><track id="1" name="" lang_code="de"/><track id="2" lang_code="en"/></transcript_list>"""
        val tracks = YouTubeCaptionParser.parseTrackList(list)
        assertEquals(3, tracks.size)
        assertEquals(YouTubeCaptionKind.MANUAL, YouTubeCaptionParser.pickGerman(tracks)!!.kind)
        val onlyAuto = YouTubeCaptionParser.parseTrackList("""<track id="0" lang_code="de" kind="asr"/>""")
        assertEquals(YouTubeCaptionKind.AUTO, YouTubeCaptionParser.pickGerman(onlyAuto)!!.kind)
        assertNull(YouTubeCaptionParser.pickGerman(YouTubeCaptionParser.parseTrackList("""<track id="0" lang_code="en"/>""")))
        assertNull(YouTubeCaptionParser.pickGerman(YouTubeCaptionParser.parseTrackList("")))
        assertEquals("Untertitel des Kanals", YouTubeCaptionKind.MANUAL.labelDe)
        assertEquals("automatische YouTube-Untertitel", YouTubeCaptionKind.AUTO.labelDe)
        assertTrue(YouTubeCaptionParser.timedTextUrl("Hlc-edUW4Fc", YouTubeCaptionKind.AUTO).endsWith("&kind=asr"))
        assertFalse(YouTubeCaptionParser.timedTextUrl("Hlc-edUW4Fc", YouTubeCaptionKind.MANUAL).contains("kind=asr"))
    }

    @Test fun transcriptCarriesItsProvenanceLabel() {
        val t = YouTubeTranscript("Hlc-edUW4Fc", YouTubeCaptionKind.AUTO, YouTubeCaptionParser.parseJson3(json3Sample)).toPublished()
        assertEquals("YOUTUBE_AUTO_CAPTIONS", t.provenance)
        assertTrue("ungeprüft" in t.noticeDe)
    }

    // ---- picker / daily session pool ----
    private val listening = setOf(C1SkillDomain.LISTENING)

    private fun feed(channelId: String): List<YouTubeVideoItem> = (1..3).map {
        YouTubeVideoItem("${channelId.take(3)}abcdefg$it".padEnd(11, 'x').take(11), "UC$channelId", "n", "Video $it", "2026-12-0$it", null, "", isShort = false)
    }

    @Test fun youTubeItemsAreOfferedWithEmbedUrlAndNeverShorts() {
        val ch = YouTubeChannelRegistry.byId("yt_easy_german")!!
        val parsed = YouTubeFeedParser.parse(resource("youtube/easy_german_feed.xml"))
        LiveVideoPool.updateFromYouTube(parsed, ch)
        val snap = LiveVideoPool.snapshot()
        assertEquals(2, snap.size) // the Short is dropped
        assertTrue(snap.all { it.youTubeId != null && it.videoUrl.startsWith("https://www.youtube-nocookie.com/embed/") })
        assertTrue(snap.all { "YouTube" in it.sourceName })
        assertNotNull(LiveVideoPool.attachmentFor(listening, 1))
        assertNull(LiveVideoPool.attachmentFor(setOf(C1SkillDomain.READING), 1))
    }

    @Test fun interestsSelectChannelsAndVarietyDayIgnoresThem() {
        val sci = YouTubeChannelRegistry.byId("yt_dinge_erklaert")!!   // Wissenschaft, Technologie
        val pol = YouTubeChannelRegistry.byId("yt_extra3")!!           // Politik, Gesellschaft
        LiveVideoPool.updateFromYouTube(feed("AAAAAAAAAAAAAAAAAAAAAA"), sci)
        LiveVideoPool.updateFromYouTube(feed("BBBBBBBBBBBBBBBBBBBBBB"), pol)
        assertEquals(6, LiveVideoPool.snapshot().size)
        for (rot in listOf(1, 2, 3, 5, 6, 7)) {
            val pick = LiveVideoPool.attachmentFor(listening, rot, setOf("Politik"))!!
            assertTrue("rotation $rot", pick.sourceName.startsWith("extra 3"))
        }
        // VARIETY_PERIOD: rotation 0 and 4 ignore interests, so over the whole pool both channels appear
        val varietyPicks = (0 until 12 step InterestTopics.VARIETY_PERIOD).map { LiveVideoPool.attachmentFor(listening, it, setOf("Politik"))!!.sourceName }
        assertTrue(varietyPicks.isNotEmpty())
        val all = (0 until 12).map { LiveVideoPool.attachmentFor(listening, it, emptySet())!!.sourceName }.toSet()
        assertEquals(2, all.size)
    }

    @Test fun refreshOfOneChannelReplacesItsOwnItemsOnlyAndKeepsPoolOnEmptyUpdate() {
        val a = YouTubeChannelRegistry.byId("yt_dinge_erklaert")!!
        val b = YouTubeChannelRegistry.byId("yt_extra3")!!
        LiveVideoPool.updateFromYouTube(feed("AAAAAAAAAAAAAAAAAAAAAA"), a)
        LiveVideoPool.updateFromYouTube(feed("BBBBBBBBBBBBBBBBBBBBBB"), b)
        LiveVideoPool.updateFromYouTube(feed("CCCCCCCCCCCCCCCCCCCCCC"), a)
        assertEquals(6, LiveVideoPool.snapshot().size)
        LiveVideoPool.updateFromYouTube(emptyList(), a)
        assertEquals(6, LiveVideoPool.snapshot().size)
        LiveVideoPool.updateFromYouTube(listOf(YouTubeVideoItem("bad", "UC", "n", "t", "", null, "", false)), a)
        assertEquals(6, LiveVideoPool.snapshot().size)
    }
}
