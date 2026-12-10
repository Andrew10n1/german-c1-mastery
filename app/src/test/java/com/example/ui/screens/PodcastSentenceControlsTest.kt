package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.audio.HybridC1AudioController
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PublishedTranscript
import com.example.audio.PublishedTranscriptCue
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.MediaImmersionMission
import com.example.ui.components.PodcastPlayerCard
import com.example.ui.theme.GermanC1Theme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** 8 Dec 2026: sentence loop / previous / next show only for transcripts with real timings; speed control stays. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PodcastSentenceControlsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show(cues: List<PublishedTranscriptCue>) {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val controller = HybridC1AudioController(context, CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate))
        val mission = MediaImmersionMission(
            id = "loop", title = "Hörprobe", sourceName = "Test", sourceType = "PODCAST", podcastFeedId = "", externalUrl = "",
            contextTrack = ContextTrack.GENERAL, mappedPillar = C1Pillar.KONJUNKTIV, difficulty = "C1", goetheExamPartTag = "",
            listeningMissionDe = "", keyCollocationsToCatch = emptyList(), spokenFeaturesNoteDe = "", checkQuestionDe = "",
            checkOptions = emptyList(), correctOptionIndex = -1, checkExplanationDe = "", activeReactionPromptDe = "", sampleSovereignReactionDe = ""
        )
        val episode = PodcastEpisodeItem(
            feedId = "t", sourceName = "Test", title = "Folge", audioUrl = "https://example.org/a.mp3",
            pubDate = "", durationLabel = "6:00", summaryDe = ""
        )
        compose.setContent {
            GermanC1Theme {
                PodcastPlayerCard(
                    mission = mission, audioController = controller, onWordTapped = { _, _, _, _ -> },
                    episodeOverride = episode, showTranscript = true, showWorkflowControls = false,
                    transcriptOverride = PublishedTranscript("https://example.org/t.vtt", cues)
                )
            }
        }
        compose.waitForIdle()
    }

    @Test fun timedTranscriptShowsSentenceControlsAndToggleWorks() {
        show(listOf(
            PublishedTranscriptCue("Erster Satz.", 0L, 4_000L),
            PublishedTranscriptCue("Zweiter Satz.", 4_000L, 9_000L)
        ))
        compose.onNodeWithTag("podcast_sentence_prev", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("podcast_sentence_next", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("podcast_sentence_loop", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("podcast_sentence_loop", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("podcast_sentence_loop", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("podcast_speed", useUnmergedTree = true).assertExists()
    }

    @Test fun loopOnOffersRepeatCountThatCyclesAndShowsThePass() {
        show(listOf(
            PublishedTranscriptCue("Erster Satz.", 0L, 4_000L),
            PublishedTranscriptCue("Zweiter Satz.", 4_000L, 9_000L)
        ))
        compose.onNodeWithTag("podcast_sentence_repeats", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("podcast_sentence_loop", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("podcast_sentence_repeats", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Wiederholungen: ∞ · Durchgang 1", substring = true, useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("podcast_sentence_repeats", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Wiederholungen: 2× · Durchgang 1 von 2", substring = true, useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("podcast_sentence_loop", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("podcast_sentence_repeats", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun untimedTranscriptSaysWhyTheLoopIsMissing() {
        show(listOf(PublishedTranscriptCue("Nur Text ohne Zeiten.")))
        compose.onNodeWithTag("podcast_sentence_unavailable", useUnmergedTree = true).assertExists()
    }

    @Test fun untimedTranscriptHidesSentenceControls() {
        show(listOf(PublishedTranscriptCue("Nur Text ohne Zeiten."), PublishedTranscriptCue("Noch ein Satz.")))
        compose.onNodeWithTag("podcast_sentence_prev", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("podcast_sentence_next", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("podcast_sentence_loop", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("podcast_speed", useUnmergedTree = true).assertExists()
    }
}
