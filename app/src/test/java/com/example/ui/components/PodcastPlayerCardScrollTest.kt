package com.example.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.audio.HybridC1AudioController
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PodcastLocalAsrRepository
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.MediaImmersionMission
import com.example.domain.model.MediaQuizQuestion
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalReducedMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Regression test for the device-pass finding of 28 Nov 2026:
 * `PodcastTranscriptPlayerDeviceTest` failed at the "Hörweg – frei wählbar /
 * Zusammenfassen" workflow assertions on both devices — the nodes existed but
 * were not displayed, and `performScrollTo()` reported no parent with a
 * Scroll SemanticsAction, because `PodcastPlayerCard`'s root Column had no
 * scrollable ancestor (the square 1:1 hero alone is ~viewport tall, so the
 * workflow card below it sits off-screen).
 *
 * These tests render the card in a bounded 390×700 dp phone viewport — the
 * size the card actually gets as the device test's sole content — and assert
 * the workflow controls are reachable via `performScrollTo()`. Without a
 * scrollable ancestor `performScrollTo()` throws; with the fix it scrolls
 * the node into view and the assertion passes. The existing
 * [PodcastTranscriptPlayerTest] renders in a 1400 dp box (where everything
 * fits without scrolling), so it cannot catch this.
 */
@RunWith(RobolectricTestRunner::class)
// The window must match the 390x700 dp viewport the tests render: Robolectric's
// default display (320x470 dp) is smaller than that box, so a node that
// performScrollTo() correctly brought into the card's scroll viewport still
// failed assertIsDisplayed() against the smaller window rect (2 Dec 2026 CI).
@Config(sdk = [35], qualifiers = "w390dp-h700dp")
class PodcastPlayerCardScrollTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private fun mission() = MediaImmersionMission(
        id = "player-scroll-test",
        title = "Podcast player scroll probe",
        sourceName = "Device test publisher",
        sourceType = "PODCAST",
        podcastFeedId = "",
        externalUrl = "",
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
    )

    private fun episode(audioUrl: String) = PodcastEpisodeItem(
        feedId = "ams_moove",
        sourceName = "Device test publisher",
        title = "Podcast transcript device probe",
        audioUrl = audioUrl,
        pubDate = "",
        durationLabel = "0:06",
        summaryDe = "A local UI-test transcript; not publisher content.",
        sourceUrl = "https://example.org/device-probe"
    )

    private fun question() = MediaQuizQuestion(
        question = "Was stärkt die Gemeinschaft?",
        options = listOf("Zusammenarbeit", "Tempo allein"),
        correctIndex = 0,
        explanation = "Gemeinsame Arbeit ist entscheidend."
    )

    private fun render(
        ep: PodcastEpisodeItem,
        showTranscript: Boolean = false,
        workflowQuestions: List<MediaQuizQuestion> = emptyList(),
        onWorkflowQuizResult: (Map<Int, Boolean>) -> Unit = {}
    ): HybridC1AudioController {
        val controller = HybridC1AudioController(context, scope)
        // Reduced motion makes the hero aurora static (the LocalReducedMotion
        // branch of auroraWash), so the test clock can AUTO-ADVANCE. The
        // alternative — the frozen clock PodcastTranscriptPlayerTest uses —
        // deadlocks THIS suite: performScrollTo's smooth-scroll animation is
        // driven by the main clock, so with a frozen clock the scroll never
        // finishes and every finder spins inside waitForIdle until the suite
        // cap kills the task (2 Dec 2026 CI: this class OOM'd at 13m47s on the
        // 512 MB default heap, then spun 39m25s once forks got 3 GB).
        compose.setContent {
            GermanC1Theme {
                CompositionLocalProvider(LocalReducedMotion provides true) {
                    // 390×700 dp: a phone viewport, not the 1400 dp box the
                    // other suite uses. The hero alone is ~this tall, so the
                    // workflow card starts off-screen — exactly the device
                    // failure — and only a scrollable ancestor can reach it.
                    Box(modifier = Modifier.requiredSize(DpSize(390.dp, 700.dp))) {
                        PodcastPlayerCard(
                            mission = mission(),
                            audioController = controller,
                            onWordTapped = { _, _, _, _ -> },
                            episodeOverride = ep,
                            showTranscript = showTranscript,
                            showWorkflowControls = true,
                            workflowQuestions = workflowQuestions,
                            onWorkflowQuizResult = onWorkflowQuizResult
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        return controller
    }

    private fun cacheTranscript(ep: PodcastEpisodeItem, cueText: String): File {
        val directory = File(context.filesDir, "podcast-local-asr").apply { mkdirs() }
        val file = File(directory, "${PodcastLocalAsrRepository.cacheKey(ep.audioUrl)}.json")
        file.writeText(
            JSONObject()
                .put("engine", PodcastLocalAsrRepository.ENGINE_VERSION)
                .put("audioUrl", ep.audioUrl)
                .put(
                    "cues",
                    JSONArray().put(
                        JSONObject()
                            .put("text", cueText)
                            .put("startMs", 0)
                            .put("endMs", 6_000)
                    )
                )
                .toString()
        )
        return file
    }

    @Test
    fun `workflow header tabs and mode content are reachable by scrolling in a phone viewport`() {
        val controller = render(ep = episode("https://example.org/scroll-test-header.mp3"))
        try {
            compose.waitForIdle()
            // Pre-fix this threw: no ancestor with a Scroll SemanticsAction.
            compose.onNodeWithText("Hörweg – frei wählbar").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Zusammenfassen").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Höre zuerst ohne Transkript.", substring = true)
                .performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Hauptaussage nach dem ersten Hören")
                .performScrollTo().assertIsDisplayed()
        } finally {
            controller.release()
            scope.cancel()
        }
    }

    @Test
    fun `fragen tab is reachable by scrolling and answers the workflow quiz`() {
        var quizResult: Map<Int, Boolean>? = null
        val controller = render(
            ep = episode("https://example.org/scroll-test-quiz.mp3"),
            workflowQuestions = listOf(question()),
            onWorkflowQuizResult = { quizResult = it }
        )
        try {
            compose.waitForIdle()
            compose.onNodeWithText("Fragen").performScrollTo().performClick()
            compose.onNodeWithText(question().question).performScrollTo().assertIsDisplayed()
            // The tag sits on the clickable Surface; the option's Text node
            // itself carries no click action.
            compose.onNodeWithTag("pilot_media_quiz_0_0").performScrollTo().performClick()
            compose.waitForIdle()
            assertEquals(mapOf(0 to true), quizResult)
        } finally {
            controller.release()
            scope.cancel()
        }
    }

    @Test
    fun `transcript tab and provenance pill are reachable by scrolling in a phone viewport`() {
        val ep = episode("https://example.org/scroll-test-transcript.mp3")
        val cue = "Rückgrat trägt eine Gemeinschaft, weil es Zusammenarbeit ermöglicht."
        val cacheFile = cacheTranscript(ep, cue)
        val controller = render(ep = ep, showTranscript = true)
        try {
            compose.waitForIdle()
            compose.onNodeWithText("Transkript").performScrollTo().performClick()
            compose.waitUntil(timeoutMillis = 30_000) {
                compose.onAllNodesWithText("KI-generiert").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("KI-generiert").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("KI-generiertes Transkript", substring = true)
                .performScrollTo().assertIsDisplayed()
        } finally {
            cacheFile.delete()
            controller.release()
            scope.cancel()
        }
    }
}
