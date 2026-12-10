package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.R
import com.example.audio.HybridC1AudioController
import com.example.audio.PodcastEpisodeItem
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.MediaImmersionMission
import com.example.ui.components.PodcastPlayerCard
import com.example.ui.theme.GermanC1Theme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Rendered evidence for the artwork-led listening surface. Layout proof only:
 * no audible playback or real artwork is fetched in a headless test.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class PodcastPlayerVisualShotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @org.junit.Before
    fun screenshotsOnly() {
        // 2 Dec 2026 audit: without BEAT_SCREENSHOTS these tests used to
        // return early from render() and report a silent PASS for doing
        // nothing (unit-test shards in ci.yml). Skip explicitly instead,
        // like every BeatShotTestBase class.
        org.junit.Assume.assumeTrue("screenshot workflow only", System.getenv("BEAT_SCREENSHOTS") != null)
    }

    private fun capture(name: String) {
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(700)
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        lateinit var bitmap: android.graphics.Bitmap
        compose.runOnIdle {
            bitmap = android.graphics.Bitmap.createBitmap(
                view.width.coerceAtLeast(1), view.height.coerceAtLeast(1),
                android.graphics.Bitmap.Config.ARGB_8888
            )
            view.draw(android.graphics.Canvas(bitmap))
        }
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun render(width: Int, name: String, withTranscript: Boolean = false) {
        if (System.getenv("BEAT_SCREENSHOTS") == null) return
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val controller = HybridC1AudioController(context, scope)
        val mission = MediaImmersionMission(
            id = "podcast-shot", title = "Hörprobe", sourceName = "SWR Kultur",
            sourceType = "PODCAST", podcastFeedId = "", externalUrl = "",
            contextTrack = ContextTrack.GENERAL, mappedPillar = C1Pillar.KONJUNKTIV,
            difficulty = "C1", goetheExamPartTag = "", listeningMissionDe = "",
            keyCollocationsToCatch = emptyList(), spokenFeaturesNoteDe = "",
            checkQuestionDe = "", checkOptions = emptyList(), correctOptionIndex = -1,
            checkExplanationDe = "", activeReactionPromptDe = "", sampleSovereignReactionDe = ""
        )
        val episode = PodcastEpisodeItem(
            feedId = "swr_wissen", sourceName = "SWR Kultur · Das Wissen",
            title = "Wie Forschung den Körper versteht",
            audioUrl = "https://example.org/podcast-shot.mp3",
            pubDate = "Mi, 25 Nov 2026", durationLabel = "6:00",
            summaryDe = "Echte Metadaten aus dem Feed.", sourceUrl = "https://example.org/podcast-shot",
            artworkUrl = "android.resource://${context.packageName}/${com.example.uicomponents.R.drawable.img_reader_hero_science}"
        )
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize()) {
                    PodcastPlayerCard(
                        mission = mission,
                        audioController = controller,
                        onWordTapped = { _, _, _, _ -> },
                        episodeOverride = episode,
                        showTranscript = withTranscript,
                        showWorkflowControls = false,
                        transcriptOverride = if (withTranscript) com.example.audio.PublishedTranscript(
                            sourceUrl = "https://example.org/podcast-shot",
                            cues = listOf(
                                com.example.audio.PublishedTranscriptCue("Heute sprechen wir darüber, wie Forschung den Körper versteht.", 0L, 4_000L),
                                com.example.audio.PublishedTranscriptCue("Zunächst geht es um die Frage, was Gesundheit eigentlich bedeutet.", 4_000L, 9_000L),
                                com.example.audio.PublishedTranscriptCue("Viele Studien zeigen, dass Schlaf und Bewegung zusammenhängen.", 9_000L, 14_000L),
                                com.example.audio.PublishedTranscriptCue("Daraus ergibt sich eine neue Sicht auf Vorsorge.", 14_000L, 19_000L)
                            )
                        ) else null
                    )
                }
            }
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("podcast_publisher_artwork_loaded").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("podcast_publisher_artwork_loaded").assertExists()
        compose.onNodeWithText("Cover: SWR Kultur · Das Wissen").assertExists()
        capture(name + "_" + width)
        controller.release()
        scope.cancel()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w320dp-h720dp-xxhdpi")
    fun podcastPlayerAt320() = render(320, "podcast_player_editorial")

    @Test
    @Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
    fun podcastPlayerAt390() = render(390, "podcast_player_editorial")

    @Test
    @Config(sdk = [35], qualifiers = "w840dp-h1000dp-xxhdpi")
    fun podcastPlayerAt840() = render(840, "podcast_player_editorial")

    @Test
    @Config(sdk = [35], qualifiers = "w390dp-h1700dp-xxhdpi")
    fun podcastPlayerWithTranscriptAt390() = render(390, "podcast_player_transcript", withTranscript = true)
}
