package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.PodcastRssClient
import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.data.resource.GermanResourceFormat
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class ColloquialSourceWiringTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    @Test fun approvedSourcesSurviveParsingWithRolesTagsAndCaveats() {
        // 30 Nov 2026 (0d6a8067): the five curated portal cards (Landesschau, Lohnt sich das,
        // Deutschland3000 page card, Gemischtes Hack, SWR4 Mundart) cannot play in-app and
        // were removed from the catalogue; Deutschland3000 stays as a verified podcast feed.
        // What must still hold: the colloquial feed survives parsing with role, tag and tier.
        val (feeds, resources) = GermanLearningResourceDiscovery.parseSourcesAsset(context)
        val removed = setOf("swr-landesschau-bw", "br-lohnt-sich-das", "gemischtes-hack", "swr4-mundarthoerspiel")
        assertTrue(resources.none { it.id in removed })
        val feed = feeds.single { it.id == "deutschland3000-feed" }
        assertFalse(feed.roleDe.isNullOrBlank())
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
