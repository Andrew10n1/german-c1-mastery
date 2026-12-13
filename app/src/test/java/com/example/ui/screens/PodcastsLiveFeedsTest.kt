package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import com.example.SonareRobolectricTestRunner
import com.example.audio.LiveFeed
import com.example.audio.PodcastCatalogueLoader
import com.example.audio.PodcastEpisodeItem
import com.example.ui.theme.GermanC1Theme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Live feeds (12 Dec 2026): a card per registry feed, the episode list from the feed, a tap opens the player under the
 * episode. The transcript chip follows the fetched item, not the registry flag. The player is replaced through the
 * `livePlayer` seam (no audio in a unit test).
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PodcastsLiveFeedsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val feed = LiveFeed(
        id = "fg", title = "Forschergeist", publisher = "Metaebene", feedUrl = "https://example.org/fg/mp3",
        websiteUrl = "https://example.org/", register = "gemischt", topicsDe = listOf("Wissenschaft"), priority = 1,
        notesDe = "Lange Gespräche mit Forschenden.", warningDe = null, transcriptInFeed = true, transcriptCheckedOn = "2026-12-12"
    )
    private val withTranscript = PodcastEpisodeItem(
        feedId = "reg_fg", sourceName = "Forschergeist", title = "FG100 Stellarator", audioUrl = "https://example.org/fg100.mp3",
        pubDate = "Sun, 11 Jan 2026", durationLabel = "2:10:00", summaryDe = "Kernfusion im Gespräch.",
        transcriptUrl = "https://example.org/fg100?podlove_transcript=webvtt", transcriptMimeType = "text/vtt"
    )
    private val audioOnly = PodcastEpisodeItem(
        feedId = "reg_fg", sourceName = "Forschergeist", title = "FG099 Mikroorganismen", audioUrl = "https://example.org/fg099.mp3",
        pubDate = "Mon, 27 Feb 2023", durationLabel = "1:50:00", summaryDe = ""
    )
    private val catalogue = PodcastCatalogueLoader.parse(JSONObject("""{"shows":[{"id":"s1","title":"Testsendung","publisher":"Testverlag","websiteUrl":"https://example.org/","noteDe":""}],"entries":[{"id":"p1","showId":"s1","title":"x","publisher":"y","language":"de","verification":"needs_verification","verificationNoteDe":"n","attributionDe":"a","mediaKind":"page","pageUrl":"https://example.org/s","transcript":"keins"}]}"""))

    private fun show(result: Result<List<PodcastEpisodeItem>>, feeds: List<LiveFeed>? = listOf(feed)) {
        compose.setContent {
            GermanC1Theme {
                PodcastsScreen(
                    onBack = {}, catalogue = catalogue, online = true,
                    liveFeeds = feeds, liveEpisodes = { result },
                    livePlayer = { _, ep -> Box(Modifier.testTag("live_player_${ep.title.take(5)}")) }
                )
            }
        }
        compose.waitForIdle()
    }

    @Test fun feedCardOpensEpisodesWithHonestTranscriptChips() {
        show(Result.success(listOf(withTranscript, audioOnly)))
        compose.onNodeWithTag("live_feeds_head").assertExists()
        compose.onNodeWithText(LIVE_FEEDS_TITLE).assertExists()
        compose.onNodeWithTag("live_feed_fg").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("live_feed_detail_fg").assertExists()
        compose.onNodeWithTag(liveEpisodeTag(withTranscript) + "_transcript", useUnmergedTree = true).assertExists()
        compose.onNodeWithText(LIVE_TRANSCRIPT_CHIP, useUnmergedTree = true).assertExists()
        compose.onNodeWithText(LIVE_NO_TRANSCRIPT_CHIP, useUnmergedTree = true).assertExists()
        compose.onAllNodesWithTag("live_player_FG100").assertCountEquals(0)
        compose.onNodeWithTag(liveEpisodeTag(withTranscript)).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("live_player_FG100").assertExists()
        // A second tap closes it again.
        compose.onNodeWithTag(liveEpisodeTag(withTranscript)).performClick()
        compose.waitForIdle()
        compose.onAllNodesWithTag("live_player_FG100").assertCountEquals(0)
    }

    @Test fun failedFetchShowsRetry() {
        show(Result.failure(IllegalStateException("offline")))
        compose.onNodeWithTag("live_feed_fg").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("live_feed_error").assertExists()
    }

    @Test fun fixtureCatalogueWithoutLiveFeedsKeepsTheListUnchanged() {
        show(Result.success(emptyList()), feeds = null)
        compose.onAllNodesWithTag("live_feeds_head").assertCountEquals(0)
    }

    @Test fun longFeedListCollapsesBehindAToggle() {
        val many = (1..9).map { feed.copy(id = "f$it", title = "Sendung $it", feedUrl = "https://example.org/$it") }
        show(Result.success(emptyList()), feeds = many)
        compose.onNodeWithTag("podcasts_list").performScrollToNode(hasTestTag("live_feeds_toggle"))
        compose.onNodeWithText("Alle 9 Sendungen zeigen", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithTag("live_feed_f7").assertCountEquals(0)
        compose.onNodeWithTag("live_feeds_toggle").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("podcasts_list").performScrollToNode(hasTestTag("live_feed_f9"))
        compose.onNodeWithTag("live_feed_f9").assertExists()
        assertEquals("Alle 9 Sendungen zeigen", liveFeedsToggleLabel(9, false))
    }

    @Test fun chipHelpers() {
        assertEquals(listOf("locker bis sachlich", LIVE_TRANSCRIPT_CHIP), liveFeedChips(feed))
        assertEquals(listOf("locker bis sachlich"), liveFeedChips(feed.copy(transcriptInFeed = false)))
        assertEquals(listOf("umgangssprachlich", LIVE_SWABIAN_CHIP, LIVE_TRANSCRIPT_CHIP),
            liveFeedChips(feed.copy(register = "umgangssprachlich", regionDe = "Baden-Württemberg", sourceTag = com.example.audio.SWABIAN_TAG)))
        assertEquals(listOf("locker bis sachlich", "aus Baden-Württemberg"),
            liveFeedChips(feed.copy(transcriptInFeed = null, regionDe = "Baden-Württemberg")))
        assertEquals(LIVE_TRANSCRIPT_CHIP, liveEpisodeTranscriptChip(withTranscript))
        assertEquals(LIVE_NO_TRANSCRIPT_CHIP, liveEpisodeTranscriptChip(audioOnly))
    }
}
