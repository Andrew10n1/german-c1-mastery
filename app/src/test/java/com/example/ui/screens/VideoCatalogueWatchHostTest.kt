package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import com.example.audio.PodcastEpisodeItem
import com.example.audio.VideoFeedLibrary
import com.example.data.resource.YouTubeFeedResult
import com.example.ui.theme.GermanC1Theme
import com.example.youtube.YouTubeChannelRegistry
import com.example.youtube.YouTubeVideoItem
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class VideoCatalogueWatchHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun byTag(tag: String) = compose.onNodeWithTag(tag)
    private fun await(tag: String) = compose.waitUntil(10_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    private fun snap(label: String) {
        val output = System.getProperty("sonare.host.catalogueWatchFrames")?.let(::File) ?: return
        check(output.isDirectory || output.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(image))
            File(output, "$label.png").outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            image.recycle()
        }
    }

    @Test fun publisherSelectionReturnsToSameEpisodeAndClosesOnOfflineAndBackground() {
        val feed = VideoFeedLibrary.feeds.last()
        val episodes = (1..7).map { i ->
            PodcastEpisodeItem(feed.id, feed.name, if (i == 7) "Wie klingt der Alltag?" else "Testfolge $i", "",
                "18. Dezember", "12 Min.", "Testdaten für die Mediathek.", videoUrl = "https://example.invalid/$i.mp4")
        }
        val target = episodes.last()
        val targetTag = "video_episode_${target.videoUrl.hashCode().toUInt()}"
        val online = mutableStateOf(true)
        val searches = AtomicInteger()
        val mounts = mutableListOf<Triple<String, String, String>>()
        var removed = 0
        var exits = 0
        compose.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, 2f)) {
                GermanC1Theme {
                    EditorialCityCameraHost(EditorialCityRoom.VIDEO_GALLERY) {
                        PodcastsScreen(onBack = { exits++ }, online = online.value, videoOnly = true, videoFeeds = VideoFeedLibrary.feeds,
                            videoEpisodes = { searches.incrementAndGet(); Result.success(episodes) }, catalogueVideoPlayer = { title, source, id ->
                                DisposableEffect(id) {
                                    mounts += Triple(title, source, id)
                                    onDispose { removed++ }
                                }
                                Box(Modifier.fillMaxWidth().height(154.dp).background(Color(0xFF171F39), RoundedCornerShape(16.dp))
                                    .testTag("watch_host_fixture"), contentAlignment = Alignment.Center) {
                                    Text("Testplayer", color = Color.White)
                                }
                            })
                    }
                }
            }
        }
        val feedTag = "video_feed_${feed.id}"
        val back = byTag("podcasts_back").assertIsDisplayed()
        val backBounds = back.fetchSemanticsNode().boundsInRoot
        byTag("podcasts_list").performScrollToNode(hasTestTag(feedTag))
        val catalogueAnchor = byTag(feedTag).fetchSemanticsNode().boundsInRoot
        byTag(feedTag).performClick()
        await(targetTag)
        val episode = byTag(targetTag).performScrollTo().assertIsDisplayed()
        val episodeAnchor = episode.fetchSemanticsNode().boundsInRoot
        episode.performClick()
        byTag("catalogue_watch_title").assertTextEquals(target.title)
        byTag("watch_host_fixture").assertIsDisplayed()
        assertEquals(backBounds, back.fetchSemanticsNode().boundsInRoot)
        assertEquals(listOf(Triple(target.title, feed.name, requireNotNull(target.videoUrl))), mounts)
        byTag(targetTag).assertDoesNotExist()
        snap("01-video-watch-fixture-200")

        compose.runOnIdle { online.value = false }
        byTag("catalogue_watch_offline").assertIsDisplayed()
        byTag("watch_host_fixture").assertDoesNotExist()
        snap("02-video-watch-offline-200")
        compose.runOnIdle { online.value = true }
        byTag("catalogue_watch_reopen").assertIsDisplayed()
        byTag("watch_host_fixture").assertDoesNotExist()
        assertEquals(1, removed)
        byTag("catalogue_watch_reopen").performClick()
        byTag("watch_host_fixture").assertIsDisplayed()
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        byTag("catalogue_watch_reopen").assertIsDisplayed()
        byTag("watch_host_fixture").assertDoesNotExist()
        assertEquals(2, mounts.size)
        assertEquals(2, removed)
        snap("03-video-watch-return-200")

        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        byTag("catalogue_watch_room").assertDoesNotExist()
        assertEquals(episodeAnchor, episode.assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
        assertEquals(1, searches.get())
        back.performClick()
        assertEquals(catalogueAnchor, byTag(feedTag).assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
        assertEquals(0, exits)
        back.performClick()
        assertEquals(1, exits)
    }

    @Test fun unsupportedPublisherStreamShowsRealFallbackAndExactSourceLink() {
        val feed = VideoFeedLibrary.feeds.last()
        val episode = PodcastEpisodeItem(feed.id, feed.name, "Nicht abspielbare Testfolge", "", "", "", "",
            videoUrl = "https://example.invalid/unapproved.mp4", sourceUrl = "https://example.invalid/episode")
        val attempts = mutableListOf<String>()
        val uriHandler = object : UriHandler {
            override fun openUri(uri: String) { attempts += uri; error("Kein Browser im Test") }
        }
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                GermanC1Theme {
                    EditorialCityCameraHost(EditorialCityRoom.VIDEO_GALLERY) {
                        PodcastsScreen(onBack = {}, online = true, videoOnly = true, videoFeeds = listOf(feed),
                            videoEpisodes = { Result.success(listOf(episode)) })
                    }
                }
            }
        }
        byTag("video_feed_${feed.id}").performClick()
        val item = "video_episode_${episode.videoUrl.hashCode().toUInt()}"
        await(item)
        byTag(item).performClick()
        byTag("video_feed_player").assertIsDisplayed()
        byTag("video_fallback_cover").assertIsDisplayed()
        byTag("video_fallback_external_mark").assertIsDisplayed()
        byTag("video_fallback_play").assertDoesNotExist()
        byTag("catalogue_watch_source").performScrollTo().performClick()
        byTag("catalogue_watch_source_error").performScrollTo().assertIsDisplayed()
        assertEquals(listOf(episode.sourceUrl), attempts)
        snap("04-real-video-fallback")
    }

    @Test fun directChannelBackClosesSelectedVideoThenReturnsToOrigin() {
        val channel = YouTubeChannelRegistry.channels.first()
        val video = YouTubeVideoItem("abcdefghijk", channel.channelId, channel.name, "Kurze Gespräche auf Deutsch", "", null, "", false)
        val fetches = AtomicInteger()
        var exited = 0
        var consumed = 0
        val handoff = mutableStateOf<String?>(channel.id)
        compose.setContent {
            GermanC1Theme {
                EditorialCityCameraHost(EditorialCityRoom.VIDEO_GALLERY) {
                    PodcastsScreen(onBack = { exited++ }, videoOnly = true, online = true,
                        youTubeChannels = listOf(channel), initialYouTubeChannelId = handoff.value,
                        onYouTubeChannelConsumed = { consumed++; handoff.value = null },
                        youTubeVideos = {
                            if (fetches.incrementAndGet() == 1) YouTubeFeedResult.Failed("Testfehler")
                            else YouTubeFeedResult.Loaded(listOf(video), stale = false)
                        },
                        catalogueVideoPlayer = { _, source, id -> Text("$source $id", modifier = Modifier.testTag("watch_host_fixture")) })
                }
            }
        }
        await("yt_error")
        byTag("yt_error_retry").performClick()
        await("yt_video_${video.videoId}")
        byTag("yt_video_${video.videoId}").performClick()
        byTag("watch_host_fixture").assertTextEquals("${channel.name} ${video.videoId}")
        byTag("podcasts_back").performClick()
        byTag("yt_video_${video.videoId}").assertIsDisplayed()
        assertEquals(2, fetches.get())
        assertEquals(1, consumed)
        assertEquals(0, exited)
        byTag("podcasts_back").performClick()
        assertEquals(1, exited)
    }
}
