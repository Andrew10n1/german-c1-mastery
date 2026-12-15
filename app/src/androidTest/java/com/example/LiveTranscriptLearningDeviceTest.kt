package com.example

import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.audio.LiveFeedRegistryLoader
import com.example.audio.PodcastRssClient
import com.example.domain.engine.FastSpeechDictation
import com.example.audio.PodcastTranscriptRepository
import com.example.ui.screens.LiveFeedDetail
import com.example.ui.screens.LocalTranscriptExerciseAnswered
import com.example.ui.screens.liveEpisodeTag
import com.example.ui.theme.GermanC1Theme
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Opt-in public publisher evidence only. Nothing from the fetched transcript is persisted in the repository. */
@RunWith(AndroidJUnit4::class)
class LiveTranscriptLearningDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun waitFor(tag: String) = compose.waitUntil(35_000) {
        compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    }

    @Test fun fetchedPublisherTranscriptProducesARealFreeExercise() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val feeds = LiveFeedRegistryLoader.load(context).getOrThrow().feeds
        // The ordered regional sources are part of the app catalogue, not test-generated audio or text.
        val picked = runBlocking {
            for (id in listOf("sag_bloss", "podcannstatt")) {
                val feed = feeds.firstOrNull { it.id == id } ?: continue
                val episodes = PodcastRssClient.fetchFeed(context, feed.toFeedSpec(), forceRefresh = true).getOrNull() ?: continue
                val episode = episodes.firstOrNull { it.transcriptMimeType == "text/vtt" } ?: continue
                val transcript = PodcastTranscriptRepository.load(episode).getOrNull() ?: continue
                if (FastSpeechDictation.lines(transcript.cues).isNotEmpty()) return@runBlocking feed to episode
            }
            null
        } ?: error("No regional publisher currently returned a usable timed transcript")
        val (feed, episode) = picked
        val answers = AtomicInteger()
        compose.activity.runOnUiThread {
            val view = compose.activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0) as ComposeView
            view.setContent {
                GermanC1Theme {
                    androidx.compose.runtime.CompositionLocalProvider(
                        LocalTranscriptExerciseAnswered provides { _, _, _ -> answers.incrementAndGet(); Unit }
                    ) {
                        LiveFeedDetail(feed, online = true, episodesSource = { Result.success(listOf(episode)) },
                            player = null, onWordTapped = { _, _, _, _ -> })
                    }
                }
            }
        }
        waitFor(liveEpisodeTag(episode))
        compose.onNodeWithTag(liveEpisodeTag(episode)).performScrollTo().performClick()
        waitFor("article_exercises_start")
        compose.onNodeWithTag("article_exercises_start").performScrollTo().assertIsDisplayed().performClick()
        waitFor("article_exercise_option_0")
        compose.onNodeWithTag("article_exercise_option_0").performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithTag("article_exercise_solution").performScrollTo().assertIsDisplayed()
        assertEquals(1, answers.get())
        compose.onNodeWithTag("fast_diktat_start").assertExists()
        compose.onNodeWithTag("transcript_questions").assertDoesNotExist()
        compose.onNodeWithTag("living_exercise_generate").assertDoesNotExist()
    }
}
