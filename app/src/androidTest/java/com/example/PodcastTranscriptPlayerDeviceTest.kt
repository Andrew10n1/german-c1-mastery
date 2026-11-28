package com.example

import android.view.ViewGroup
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.audio.HybridC1AudioController
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PodcastLocalAsrRepository
import com.example.audio.PodcastRssClient
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.MediaImmersionMission
import com.example.domain.model.MediaQuizQuestion
import com.example.ui.components.PodcastPlayerCard
import com.example.ui.theme.GermanC1Theme
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PodcastTranscriptPlayerDeviceTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun localTranscriptProvenanceAndWordLookupRenderOnDevice() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val episode = PodcastEpisodeItem(
            feedId = "ams_moove",
            sourceName = "Device test publisher",
            title = "Podcast transcript device probe",
            audioUrl = "https://example.org/device-probe-${System.nanoTime()}.mp3",
            pubDate = "",
            durationLabel = "0:06",
            summaryDe = "A local UI-test transcript; not publisher content.",
            sourceUrl = "https://example.org/device-probe",
        )
        val cue = "Rückgrat trägt eine Gemeinschaft, weil es Zusammenarbeit ermöglicht."
        val cacheDirectory = File(context.filesDir, "podcast-local-asr").apply { mkdirs() }
        val cacheFile = File(cacheDirectory, "${PodcastLocalAsrRepository.cacheKey(episode.audioUrl)}.json")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val audioController = HybridC1AudioController(context, scope)
        val question = MediaQuizQuestion(
            question = "Was stärkt die Gemeinschaft?",
            options = listOf("Zusammenarbeit", "Tempo allein"),
            correctIndex = 0,
            explanation = "Gemeinsame Arbeit ist entscheidend."
        )
        var tappedWord: String? = null
        var tappedSentence: String? = null
        var tappedTitle: String? = null
        var tappedSource: String? = null
        var quizResult: Map<Int, Boolean>? = null

        try {
            cacheFile.writeText(
                JSONObject()
                    .put("engine", PodcastLocalAsrRepository.ENGINE_VERSION)
                    .put("audioUrl", episode.audioUrl)
                    .put(
                        "cues",
                        JSONArray().put(
                            JSONObject()
                                .put("text", cue)
                                .put("startMs", 0)
                                .put("endMs", 6_000)
                        )
                    )
                    .toString()
            )
            composeRule.activity.runOnUiThread {
                val composeView = composeRule.activity
                    .findViewById<ViewGroup>(android.R.id.content)
                    .getChildAt(0) as ComposeView
                composeView.setContent {
                    GermanC1Theme {
                        PodcastPlayerCard(
                            mission = MediaImmersionMission(
                                id = "device-player-probe",
                                title = "Podcast player device probe",
                                sourceName = episode.sourceName,
                                sourceType = "PODCAST",
                                podcastFeedId = "",
                                externalUrl = episode.audioUrl,
                                contextTrack = ContextTrack.GENERAL,
                                mappedPillar = C1Pillar.KONJUNKTIV,
                                difficulty = "C1",
                                goetheExamPartTag = "",
                                listeningMissionDe = "",
                                keyCollocationsToCatch = emptyList(),
                                spokenFeaturesNoteDe = "",
                                checkQuestionDe = "",
                                checkOptions = emptyList(),
                                correctOptionIndex = -1,
                                checkExplanationDe = "",
                                activeReactionPromptDe = "",
                                sampleSovereignReactionDe = ""
                            ),
                            audioController = audioController,
                            onWordTapped = { word, sentence, title, source ->
                                tappedWord = word
                                tappedSentence = sentence
                                tappedTitle = title
                                tappedSource = source
                            },
                            episodeOverride = episode,
                            workflowQuestions = listOf(question),
                            onWorkflowQuizResult = { quizResult = it }
                        )
                    }
                }
            }

            composeRule.onNodeWithText(episode.title).assertIsDisplayed()
            composeRule.onNodeWithText("Abspielen").assertIsDisplayed()
            // Workflow controls live below the player header; scroll them into view.
            composeRule.onNodeWithText("Hörweg – frei wählbar").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Zusammenfassen").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Höre zuerst ohne Transkript.", substring = true).performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Hauptaussage nach dem ersten Hören").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Fragen").performClick()
            composeRule.onNodeWithText(question.question).assertIsDisplayed()
            composeRule.onNodeWithText(question.options[0]).performClick()
            assertEquals(mapOf(0 to true), quizResult)
            composeRule.onNodeWithText(question.options[1]).performClick()
            assertEquals(mapOf(0 to true), quizResult)
            composeRule.onNodeWithText("Zusammenfassen").performClick()
            composeRule.onNodeWithText("Kernaussage in eigenen Worten").assertIsDisplayed()
            composeRule.onNodeWithText("Transkript").performClick()
            composeRule.waitUntil(timeoutMillis = 30_000) {
                composeRule.onAllNodesWithText("KI-generiert").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("KI-generiert").assertIsDisplayed()
            composeRule.onNodeWithText("KI-generiertes Transkript", substring = true).assertIsDisplayed()
            composeRule.onNodeWithText(cue).performScrollTo()
            composeRule.waitForIdle()
            val cueNode = composeRule.onNodeWithTag("podcast_cue_text_0")
            cueNode.performScrollTo()
            val cueSize = cueNode.fetchSemanticsNode().size
            println("CUE_SIZE=$cueSize")
            cueNode.performTouchInput {
                click(Offset(cueSize.width / 2f, cueSize.height / 2f))
            }

            assertTrue("tappedWord=$tappedWord", tappedWord != null)
            assertEquals(cue, tappedSentence)
            assertEquals(episode.title, tappedTitle)
            assertEquals(episode.sourceUrl, tappedSource)
        } finally {
            audioController.release()
            scope.cancel()
            cacheFile.delete()
        }
    }

    @Test
    fun livePodcastControlsSeekChangeSpeedAndLoopSegment() {
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val episode = PodcastRssClient.fetchEpisodes(context, "ams_moove", forceRefresh = true)
                .getOrThrow()
                .first()
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
            val audioController = HybridC1AudioController(context, scope)
            try {
                audioController.togglePodcastStream(episode)
                val playbackDeadline = System.currentTimeMillis() + 60_000
                while (!audioController.isPlaying && System.currentTimeMillis() < playbackDeadline) {
                    assertNull(audioController.errorMessage)
                    delay(250)
                }
                assertTrue(
                    "Live podcast did not start: ${audioController.errorMessage}",
                    audioController.isPlaying
                )
                assertTrue("Episode is too short to test seeking", audioController.durationMs > 10_000)

                composeRule.activity.runOnUiThread {
                    val composeView = composeRule.activity
                        .findViewById<ViewGroup>(android.R.id.content)
                        .getChildAt(0) as ComposeView
                    composeView.setContent {
                        GermanC1Theme {
                            PodcastPlayerCard(
                                mission = MediaImmersionMission(
                                    id = "device-player-controls",
                                    title = "Live podcast controls",
                                    sourceName = episode.sourceName,
                                    sourceType = "PODCAST",
                                    podcastFeedId = "",
                                    externalUrl = episode.audioUrl,
                                    contextTrack = ContextTrack.GENERAL,
                                    mappedPillar = C1Pillar.KONJUNKTIV,
                                    difficulty = "C1",
                                    goetheExamPartTag = "",
                                    listeningMissionDe = "",
                                    keyCollocationsToCatch = emptyList(),
                                    spokenFeaturesNoteDe = "",
                                    checkQuestionDe = "",
                                    checkOptions = emptyList(),
                                    correctOptionIndex = -1,
                                    checkExplanationDe = "",
                                    activeReactionPromptDe = "",
                                    sampleSovereignReactionDe = ""
                                ),
                                audioController = audioController,
                                onWordTapped = { _, _, _, _ -> },
                                showTranscript = false,
                                segmentStartSec = 0,
                                segmentEndSec = 6,
                                episodeOverride = episode,
                                showWorkflowControls = false
                            )
                        }
                    }
                }

                composeRule.onNodeWithText("Pause").assertIsDisplayed()
                composeRule.onNodeWithText("−10 s").assertIsDisplayed()
                val beforeSeek = audioController.positionMs
                composeRule.onNodeWithText("+10 s").performClick()
                composeRule.waitUntil(timeoutMillis = 10_000) {
                    audioController.positionMs >= beforeSeek + 6_000
                }
                val initialSpeed = audioController.playbackSpeed
                composeRule.onNodeWithText("Tempo", substring = true).performClick()
                assertEquals(1.25f, audioController.playbackSpeed, 0.001f)
                assertTrue(
                    "Speed control did not change playback speed",
                    audioController.playbackSpeed != initialSpeed
                )

                composeRule.onNodeWithText("Ausschnitt abspielen (0–6 s)").performClick()
                composeRule.waitUntil(timeoutMillis = 15_000) {
                    !audioController.isPlaying && audioController.positionMs >= 6_000
                }
                composeRule.onNodeWithText("Weiter hören").assertIsDisplayed()
                composeRule.onNodeWithText("Weiter hören").performClick()
                composeRule.waitUntil(timeoutMillis = 10_000) { audioController.isPlaying }
                composeRule.onNodeWithText("Pause").assertIsDisplayed()
            } finally {
                audioController.release()
                scope.cancel()
            }
        }
    }
}
