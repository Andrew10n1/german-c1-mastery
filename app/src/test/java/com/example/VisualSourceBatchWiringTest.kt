package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.PodcastRssClient
import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.data.resource.NativeArticleRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VisualSourceBatchWiringTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val ids = setOf("bpb-zahlen-fakten", "destatis-visualisiert", "swr-handwerkskunst", "br-radiowissen")

    @Test fun fourCardsPreserveLanguageRightsAndOriginalPresentation() {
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
        assertTrue(cards.single { it.id == "destatis-visualisiert" }.accessNoteDe.contains("GENESIS"))
        assertTrue(cards.single { it.id == "swr-handwerkskunst" }.accessNoteDe.contains("10 Minuten"))
        assertTrue(cards.single { it.id == "br-radiowissen" }.companionUrl!!.contains("manuskripte"))
        assertFalse(GermanLearningResourceDiscovery.curatedForExplore(context).any { it.id.contains("kurzgesagt") })
    }
    @Test fun visualProviderCardsAreNotCrowdedOutByThirtyFeedArticles() {
        val cards = GermanLearningResourceDiscovery.curatedForExplore(context)
        val sample = cards.first()
        val live = (1..60).map { sample.copy(id = "live-$it", url = "https://example.org/$it") }
        val catalog = GermanLearningResourceDiscovery.selectExploreCatalog(live, cards)
        assertEquals(30, catalog.size)
        assertTrue(catalog.map { it.id }.containsAll(ids))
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
        assertEquals("ams_moove", PodcastRssClient.feeds.first().id)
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
