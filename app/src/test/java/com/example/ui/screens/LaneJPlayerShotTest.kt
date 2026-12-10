package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.audio.HybridC1AudioController
import com.example.audio.PodcastEpisodeItem
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.MediaImmersionMission
import com.example.ui.components.PodcastPlayerCard
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.daylightIvoryCardPalette
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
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
 * Lane J (3 Dec 2026 Berlin, Instinct): render proof of the in-session Hören player on the charcoal
 * canvas with the dark card palette, mirroring how VisualSessionBeat mounts it. Layout only: no audio plays.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class LaneJPlayerShotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @org.junit.Before
    fun screenshotsOnly() {
        org.junit.Assume.assumeTrue("screenshot workflow only", System.getenv("BEAT_SCREENSHOTS") != null)
    }

    @Test
    fun sessionListeningPlayer() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val controller = HybridC1AudioController(context, scope)
        val mission = MediaImmersionMission(
            id = "lesson_player_shot", title = "Spieltrieb · Vom FUNino ins Kleinfeld", sourceName = "Spieltrieb",
            sourceType = "PODCAST_EPISODE", podcastFeedId = "", externalUrl = "",
            contextTrack = ContextTrack.GENERAL, mappedPillar = C1Pillar.KONJUNKTIV,
            difficulty = "C1", goetheExamPartTag = "", listeningMissionDe = "Wähle eine genannte Spielform-Regel",
            keyCollocationsToCatch = emptyList(), spokenFeaturesNoteDe = "",
            checkQuestionDe = "", checkOptions = emptyList(), correctOptionIndex = -1,
            checkExplanationDe = "", activeReactionPromptDe = "", sampleSovereignReactionDe = ""
        )
        val episode = PodcastEpisodeItem(
            feedId = "curated_lesson", sourceName = "Spieltrieb",
            title = "Spieltrieb · Vom FUNino ins Kleinfeld",
            audioUrl = "https://example.org/player-shot.mp3",
            pubDate = "", durationLabel = "Episoden-Audio",
            summaryDe = "Wähle eine genannte Spielform-Regel", sourceUrl = "https://example.org/player-shot"
        )
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(DaylightColors.Charcoal).padding(horizontal = 18.dp)) {
                    CompositionLocalProvider(LocalVibePalette provides daylightIvoryCardPalette(LocalVibePalette.current), com.example.ui.ds.LocalFlatCards provides true) {
                      androidx.compose.material3.MaterialTheme(colorScheme = androidx.compose.material3.MaterialTheme.colorScheme.copy(primary = DaylightColors.Ember)) {
                        PodcastPlayerCard(
                            mission = mission,
                            audioController = controller,
                            onWordTapped = { _, _, _, _ -> },
                            episodeOverride = episode,
                            scrollableContent = true
                        )
                      }
                    }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(700)
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        lateinit var bitmap: android.graphics.Bitmap
        compose.runOnIdle {
            bitmap = android.graphics.Bitmap.createBitmap(
                view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888
            )
            view.draw(android.graphics.Canvas(bitmap))
        }
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "lane_j_player.png")).use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        controller.release()
        scope.cancel()
    }
}
