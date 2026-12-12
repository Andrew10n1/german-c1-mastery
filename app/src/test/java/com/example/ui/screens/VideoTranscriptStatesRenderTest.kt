package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.SonareRobolectricTestRunner
import com.example.audio.PublishedTranscript
import com.example.audio.PublishedTranscriptCue
import com.example.domain.engine.VideoTranscriptIngestion
import com.example.ui.components.DOMAIN_HEROES
import com.example.ui.components.VideoLearningPlayer
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the transcript panel states below the native video stage: loading, lookup error and
 * available. The "available" fixture is layout filler for a screenshot only (never shipped content).
 * Static frames: motion (halo, skeleton pulse) cannot be judged here.
 */
abstract class VideoTranscriptStatesBase {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    protected fun render(name: String, tag: String, outcome: VideoTranscriptIngestion.StudyOutcome?, loading: Boolean, error: Boolean) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg).verticalScroll(rememberScrollState())) {
                    VideoLearningPlayer(
                        resourceUrl = "https://dw.com/de/video/stadtgruen",
                        directVideoUrl = "https://dw.com/media/stadtgruen.m3u8",
                        title = "Stadtgrün gegen Hitze",
                        transcriptOutcome = outcome,
                        transcriptLoading = loading,
                        transcriptError = error,
                        onRetryTranscript = {},
                        posterHero = DOMAIN_HEROES["ENVIRONMENT_URBAN"],
                        watchMode = false
                    )
                }
            }
        }
        repeat(4) { compose.mainClock.advanceTimeBy(400); compose.waitForIdle() }
        compose.onNodeWithTag(tag).assertExists()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class VideoTranscriptLoadingPhoneTest : VideoTranscriptStatesBase() {
    @Test fun loading() = render("video_transcript_loading_390", "video_transcript_state", null, loading = true, error = false)
}

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class VideoTranscriptErrorPhoneTest : VideoTranscriptStatesBase() {
    @Test fun error() = render("video_transcript_error_390", "video_transcript_state", null, loading = false, error = true)
}

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class VideoTranscriptServedPhoneTest : VideoTranscriptStatesBase() {
    @Test fun served() {
        val entry = VideoTranscriptIngestion.CuratedVideoEntry(
            videoId = "layout-fixture", titleDe = "Layout", sourceName = "Test", pageUrl = "https://dw.com/de/video/stadtgruen",
            review = VideoTranscriptIngestion.ReviewState.REVIEWED, relatedSkills = emptySet(),
            noticeDe = null, captionTrackUrl = null, transcriptVtt = null
        )
        val cues = listOf(
            PublishedTranscriptCue("Platzhalter für das Layout, erste Zeile.", 0L, 4_000L),
            PublishedTranscriptCue("Platzhalter für das Layout, zweite Zeile.", 4_000L, 8_000L),
            PublishedTranscriptCue("Platzhalter für das Layout, dritte Zeile.", 8_000L, 12_000L)
        )
        val outcome = VideoTranscriptIngestion.StudyOutcome.Served(
            VideoTranscriptIngestion.VideoStudyTranscript(entry, PublishedTranscript("layout", cues))
        )
        render("video_transcript_served_390", "video_transcript_panel", outcome, loading = false, error = false)
    }
}
