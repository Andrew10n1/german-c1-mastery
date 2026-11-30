package com.example.data.resource

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.PodcastRssClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GermanLearningResourceDiscoveryPodcastMappingTest {

    @Test
    fun curatedPodcastSourcesReceiveTheirMatchingPlayableFeedIds() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val (_, curated) = GermanLearningResourceDiscovery.parseSourcesAsset(context)

        val rasenfunk = curated.first { it.id == "rasenfunk" }
        val moove = curated.first { it.id == "ams_moove" }

        assertEquals("rasenfunk", rasenfunk.podcastFeedId)
        assertEquals("ams_moove", moove.podcastFeedId)
        assertNotNull(PodcastRssClient.feedForId(rasenfunk.podcastFeedId.orEmpty()))
        assertNotNull(PodcastRssClient.feedForId(moove.podcastFeedId.orEmpty()))
    }
}
