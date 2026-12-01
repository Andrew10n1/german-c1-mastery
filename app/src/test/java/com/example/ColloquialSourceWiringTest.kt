package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.PodcastRssClient
import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.data.resource.GermanResourceFormat
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ColloquialSourceWiringTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    @Test fun approvedSourcesSurviveParsingWithRolesTagsAndCaveats() {
        val (_, resources) = GermanLearningResourceDiscovery.parseSourcesAsset(context)
        val ids = setOf("swr-landesschau-bw", "br-lohnt-sich-das", "deutschland3000", "gemischtes-hack", "swr4-mundarthoerspiel")
        val sources = resources.filter { it.id in ids }
        assertEquals(ids, sources.map { it.id }.toSet())
        assertEquals(3, sources.count { it.practiceTier == "CORE" })
        assertEquals("HARD_MODE", sources.single { it.id == "gemischtes-hack" }.practiceTier)
        assertEquals("SMALL_DOSE_REGIONAL", sources.single { it.id == "swr4-mundarthoerspiel" }.practiceTier)
        sources.forEach {
            assertTrue(it.sourceTags.isNotEmpty())
            assertTrue(it.accessNoteDe.length > 70)
            assertTrue(it.sessionUseDe!!.length > 70)
            assertNull(it.sourceTextContextDe)
        }
        assertEquals(GermanResourceFormat.VIDEO, sources.single { it.id == "br-lohnt-sich-das" }.format)
        assertTrue("WORKPLACE_TECHNICAL" in sources.single { it.id == "br-lohnt-sich-das" }.sourceTags)
    }
    @Test fun verifiedPodcastFeedKeepsTagsAndHasNativePlayerRoute() {
        val (feeds, _) = GermanLearningResourceDiscovery.parseSourcesAsset(context)
        val feed = feeds.single { it.id == "deutschland3000-feed" }
        val parsed = GermanLearningResourceDiscovery.parseFeed("""
            <rss version="2.0"><channel><item><title>Gespräch im Alltag</title>
            <link>https://www.ndr.de/n-joy/test,audio-123.html</link>
            <description>Ein Gespräch mit natürlichen Anschlussfragen.</description></item></channel></rss>
        """.trimIndent(), feed)
        assertEquals(1, parsed.size)
        assertEquals(setOf("GENERAL_COLLOQUIAL"), parsed.single().sourceTags)
        assertEquals("CORE", parsed.single().practiceTier)
        assertEquals(feed.roleDe, parsed.single().roleDe)
        val native = PodcastRssClient.feeds.single { it.id == "deutschland3000" }
        assertEquals(feed.feedUrl, native.rssUrl)
        assertEquals("dlfnova_history", PodcastRssClient.feeds.first().id)
    }
}
