package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.audio.PodcastClipCutter
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PublishedTranscriptCue
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PodcastClipsSectionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val episode = PodcastEpisodeItem(
        feedId = "t", sourceName = "Test", title = "Folge", audioUrl = "https://example.org/clips-test-none.mp3",
        pubDate = "", durationLabel = "10:00", summaryDe = ""
    )
    private val cues = (0 until 40).map {
        PublishedTranscriptCue("Das ist der Satz Nummer $it und wir haben heute darüber ausführlich gesprochen.", it * 5_300L, it * 5_300L + 5_000L)
    }

    private fun show(c: List<PublishedTranscriptCue>?, played: MutableList<PodcastClipCutter.Clip> = mutableListOf()) {
        compose.setContent {
            GermanC1Theme {
                PodcastClipsSection(episode, cues = c, ranks = mapOf("und" to 1, "das" to 2, "ist" to 3), onPlay = { played += it })
            }
        }
        compose.waitForIdle()
    }

    @Test fun noTranscriptShowsTheHonestEmptyState() {
        // No override and nothing cached on this fresh Robolectric device.
        show(null)
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clips_empty") > 0 }
        compose.onNodeWithTag("podcast_clips_empty").assertIsDisplayed()
        compose.onNodeWithTag("podcast_clip_1").assertDoesNotExist()
    }

    @Test fun tooShortTranscriptShowsNoClipsMessage() {
        show(cues.take(4))
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clips_none") > 0 }
        compose.onNodeWithTag("podcast_clips_none").assertIsDisplayed()
    }

    @Test fun listenFirstThenRevealTranscriptWithItsLabel() {
        val played = mutableListOf<PodcastClipCutter.Clip>()
        show(cues, played)
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clip_1") > 0 }
        compose.onNodeWithTag("podcast_clip_1_title").assertIsDisplayed()
        // Before listening: no reveal button and no text.
        compose.onNodeWithTag("podcast_clip_1_reveal").assertDoesNotExist()
        compose.onNodeWithTag("podcast_clip_1_text").assertDoesNotExist()
        compose.onNodeWithTag("podcast_clip_1_play").performClick()
        assertEquals(1, played.size)
        assertTrue(played[0].durationMs in 45_000L..120_500L)
        compose.onNodeWithTag("podcast_clip_1_reveal").performClick()
        compose.onNodeWithTag("podcast_clip_1_text").assertIsDisplayed()
        compose.onNodeWithTag("podcast_clip_1_notice").assertIsDisplayed()
    }

    private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, *>.onAllNodesWithTagCount(tag: String): Int =
        onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().size
}
