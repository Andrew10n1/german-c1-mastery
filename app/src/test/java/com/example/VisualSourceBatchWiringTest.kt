package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.PodcastRssClient
import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.NativeArticleRepository
import com.example.ui.screens.ExploreOpenRoute
import com.example.ui.screens.exploreOpenRoute
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class VisualSourceBatchWiringTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val ids = setOf("bpb-zahlen-fakten")

    @Test fun visualProviderCardsPreserveLanguageRightsAndOriginalPresentation() {
        val cards = GermanLearningResourceDiscovery.curatedForExplore(context).filter { it.id in ids }
        assertEquals(ids, cards.map { it.id }.toSet())
        cards.forEach {
            assertTrue(it.preferOriginal)
            assertTrue("NATIVE_GERMAN" in it.sourceTags)
            assertTrue(it.licenceUrl!!.startsWith("https://"))
            assertTrue(it.accessNoteDe.length > 100)
            assertTrue(it.sessionUseDe!!.length > 100)
        }
        assertTrue(cards.single { it.id == "bpb-zahlen-fakten" }.accessNoteDe.contains("CC BY-NC-ND 3.0 DE"))
        assertFalse(GermanLearningResourceDiscovery.curatedForExplore(context).any { it.id.contains("kurzgesagt") })
    }
    @Test fun visualProviderCardsAreNotCrowdedOutByThirtyFeedArticles() {
        val cards = GermanLearningResourceDiscovery.curatedForExplore(context)
        val sample = cards.first()
        val live = (1..60).map { sample.copy(id = "live-$it", url = "https://example.org/$it") }
        val catalog = GermanLearningResourceDiscovery.selectExploreCatalog(live, cards)
        // 30 Nov 2026: the explore catalogue cap is 90 (provider cards first), not 30.
        assertTrue(catalog.size <= 90)
        assertTrue(catalog.map { it.id }.containsAll(ids))
    }
    @Test fun installedAssetKeepsInAppVideoChannelsEvenWhenNewsCrowdsTheCatalogue() {
        val cards = GermanLearningResourceDiscovery.curatedForExplore(context)
        val videos = cards.filter { it.format == GermanResourceFormat.VIDEO }
        assertEquals(setOf("easy-german", "arte", "zdf-terra-x"), videos.map { it.id }.toSet())
        assertTrue(videos.all { exploreOpenRoute(it) == ExploreOpenRoute.YOUTUBE_CHANNEL })
        val sample = cards.first { it.format == GermanResourceFormat.ARTICLE }
        val live = (1..130).map { sample.copy(id = "live-$it", url = "https://example.org/$it") }
        val catalog = GermanLearningResourceDiscovery.selectExploreCatalog(live, cards)
        assertTrue(catalog.containsAll(videos))
        assertTrue(catalog.size <= 90)
    }

    @Test fun zdfNewsIsTextUnlessAnItemActuallyHasAVideoUrl() {
        val (feeds, _) = GermanLearningResourceDiscovery.parseSourcesAsset(context)
        val results = GermanLearningResourceDiscovery.parseFeed("""
            <rss><channel>
            <item><title>Text</title><link>https://www.zdfheute.de/politik/text.html</link></item>
            <item><title>Video</title><link>https://www.zdfheute.de/video/beitrag.html</link></item>
            </channel></rss>
        """.trimIndent(), feeds.single { it.id == "zdfheute" })
        assertEquals(listOf(GermanResourceFormat.ARTICLE, GermanResourceFormat.VIDEO), results.map { it.format })
    }

    @Test fun graphicsDoNotSilentlyBecomeTextOnlyReading() = runBlocking {
        val visual = GermanLearningResourceDiscovery.curatedForExplore(context).single { it.id == "bpb-zahlen-fakten" }
        val result = NativeArticleRepository.load(visual)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()!!.message!!.contains("Grafiken"))
    }
    @Test fun bpbFeedPreservesOriginalProviderRouteAndNativeLanguage() {
        val (feeds, _) = GermanLearningResourceDiscovery.parseSourcesAsset(context)
        val feed = feeds.single { it.id == "bpb-online-feed" }
        val parsed = GermanLearningResourceDiscovery.parseFeed("""
            <rss><channel><item><title>Gesellschaft und Zahlen</title>
            <link>https://www.bpb.de/themen/test/</link><description>Text mit Originalabbildung</description>
            </item></channel></rss>
        """.trimIndent(), feed).single()
        assertTrue(parsed.preferOriginal)
        assertTrue("NATIVE_GERMAN" in parsed.sourceTags)
        assertTrue(parsed.accessNoteDe.contains("nicht nur Grafiken"))
    }
    @Test fun radiowissenDisablesFeedArchivingAndKeepsManuscriptsExternal() {
        val feed = PodcastRssClient.feeds.single { it.id == "br_radiowissen" }
        assertFalse(feed.allowFeedDiskCache)
        assertEquals("https://feeds.br.de/radiowissen/feed.xml", feed.rssUrl)
        assertTrue(feed.companionUrl!!.contains("manuskripte"))
        assertTrue(feed.accessNoteDe!!.contains("nichtkommerziell"))
        assertEquals("dlfnova_history", PodcastRssClient.feeds.first().id)
    }
    /** §47.19 keeps every article-like source in-app, but the reader refuses a
     *  text-reduced copy of preferOriginal sources (NativeArticleRepository
     *  .load). Sending those to the reader would answer every tap with its
     *  failure state, so they must open the study card instead. */
    @Test fun rightsProtectedArticlesOpenTheStudyCardNeverTheRefusingReader() {
        val curated = GermanLearningResourceDiscovery.curatedForExplore(context)
        val visual = curated.single { it.id == "bpb-zahlen-fakten" }
        assertEquals(ExploreOpenRoute.STUDY_CARD, exploreOpenRoute(visual))
        assertEquals(
            ExploreOpenRoute.STUDY_CARD,
            exploreOpenRoute(visual.copy(format = GermanResourceFormat.ARTICLE)),
        )
        assertEquals(ExploreOpenRoute.READER, exploreOpenRoute(visual.copy(preferOriginal = false)))
        assertTrue(runBlocking { NativeArticleRepository.load(visual) }.isFailure)
    }
    @Test fun podcastParserStopsAfterEightCompleteEntriesWithoutReadingHugeTail() {
        val feed = PodcastRssClient.feeds.single { it.id == "br_radiowissen" }
        val xml = "<rss><channel>" + (1..8).joinToString("") {
            "<item><title>Folge $it</title><enclosure url=\"https://example.org/$it.mp3\" type=\"audio/mpeg\"/></item>"
        } + "<broken-tail"
        val episodes = PodcastRssClient.parseRssXml(xml, feed)
        assertEquals(8, episodes.size)
        assertTrue(episodes.all { it.transcriptUrl == null })
    }
}
