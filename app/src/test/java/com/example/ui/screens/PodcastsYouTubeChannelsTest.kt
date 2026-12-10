package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.audio.PodcastCatalogueLoader
import com.example.data.resource.YouTubeFeedResult
import com.example.ui.theme.GermanC1Theme
import com.example.youtube.YouTubeChannelRegistry
import com.example.youtube.YouTubeVideoItem
import org.json.JSONObject
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** YouTube channels (9 Dec 2026): channel cards, video list from the feed seam, honest error state. The WebView player itself is not rendered here. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PodcastsYouTubeChannelsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val catalogue = PodcastCatalogueLoader.parse(JSONObject("""{"shows":[{"id":"s1","title":"Testsendung","publisher":"Testverlag","websiteUrl":"https://example.org/","noteDe":""}],"entries":[{"id":"p1","showId":"s1","title":"x","publisher":"y","language":"de","verification":"needs_verification","verificationNoteDe":"n","attributionDe":"a","mediaKind":"page","pageUrl":"https://example.org/s","transcript":"keins"}]}"""))

    /** The feed lambda is consumed asynchronously: wait for the tag instead of one idle pass (CI timing flake). */
    private fun awaitTag(tag: String) {
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun show(result: YouTubeFeedResult, initial: String? = null) {
        compose.setContent {
            GermanC1Theme {
                PodcastsScreen(
                    onBack = {}, catalogue = catalogue, online = true,
                    youTubeChannels = YouTubeChannelRegistry.channels,
                    initialYouTubeChannelId = initial,
                    youTubeVideos = { result }
                )
            }
        }
        compose.waitForIdle()
    }

    private val videos = YouTubeFeedResult.Loaded(
        listOf(YouTubeVideoItem("Hlc-edUW4Fc", "UCbxb2fqe9oNgglAoYqsYOtQ", "Easy German", "Smalltalk über Essen", "2026-12-08T14:45:58+00:00", null, "", false)),
        stale = false
    )

    @Test fun listHasChannelCardsAndEasyGermanOpensItsVideos() {
        show(videos)
        compose.onNodeWithTag("yt_channels_head").assertExists()
        compose.onNodeWithTag("yt_channel_yt_easy_german").performClick()
        compose.waitForIdle()
        awaitTag("yt_detail_yt_easy_german")
        compose.onNodeWithTag("yt_detail_yt_easy_german").assertExists()
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText("Smalltalk über Essen").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Smalltalk über Essen").assertExists()
        compose.onAllNodesWithTag("yt_player").assertCountEquals(0)
    }

    @Test fun catalogueHandoffOpensTheChannelDirectly() {
        show(videos, initial = "yt_easy_german")
        awaitTag("yt_detail_yt_easy_german")
        compose.onNodeWithTag("yt_detail_yt_easy_german").assertExists()
    }

    @Test fun failedFeedShowsRetryNotAnInventedList() {
        show(YouTubeFeedResult.Failed("Die Videoliste von YouTube lässt sich gerade nicht laden."), initial = "yt_easy_german")
        awaitTag("yt_error")
        compose.onNodeWithTag("yt_error").assertExists()
        compose.onAllNodesWithTag("yt_detail_yt_easy_german").assertCountEquals(0)
    }
}
