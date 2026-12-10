package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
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

/** 8 Dec 2026: the player's transcript slot shows host content under a publisher transcript, never under a KI transcript. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PodcastTranscriptSlotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show(provenance: String?) {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val controller = HybridC1AudioController(context, CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate))
        val mission = MediaImmersionMission(
            id = "slot", title = "Hörprobe", sourceName = "Test", sourceType = "PODCAST", podcastFeedId = "", externalUrl = "",
            contextTrack = ContextTrack.GENERAL, mappedPillar = C1Pillar.KONJUNKTIV, difficulty = "C1", goetheExamPartTag = "",
            listeningMissionDe = "", keyCollocationsToCatch = emptyList(), spokenFeaturesNoteDe = "", checkQuestionDe = "",
            checkOptions = emptyList(), correctOptionIndex = -1, checkExplanationDe = "", activeReactionPromptDe = "", sampleSovereignReactionDe = ""
        )
        val episode = PodcastEpisodeItem(
            feedId = "t", sourceName = "Test", title = "Folge", audioUrl = "https://example.org/a.mp3",
            pubDate = "", durationLabel = "6:00", summaryDe = ""
        )
        val cues = listOf(PublishedTranscriptCue("Heute sprechen wir darüber, wie Forschung den Körper versteht.", 0L, 4_000L))
        val transcript = if (provenance == null) PublishedTranscript("https://example.org/t.vtt", cues)
        else PublishedTranscript("https://example.org/t.vtt", cues, provenance = provenance)
        compose.setContent {
            GermanC1Theme {
                PodcastPlayerCard(
                    mission = mission, audioController = controller, onWordTapped = { _, _, _, _ -> },
                    episodeOverride = episode, showTranscript = true, showWorkflowControls = false,
                    transcriptOverride = transcript,
                    transcriptExtras = { Box(Modifier.testTag("slot_content")) }
                )
            }
        }
        compose.waitForIdle()
    }

    @Test fun publisherTranscriptGetsTheSlot() {
        show(null)
        compose.onNodeWithTag("slot_content").assertExists()
    }

    @Test fun kiTranscriptDoesNot() {
        show("AI_GENERATED")
        compose.onNodeWithTag("slot_content").assertDoesNotExist()
    }
}
