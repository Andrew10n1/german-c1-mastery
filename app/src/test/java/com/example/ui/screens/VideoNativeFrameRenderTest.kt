package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.domain.engine.VideoTranscriptIngestion
import com.example.ui.components.DOMAIN_HEROES
import com.example.ui.components.VideoLearningPlayer
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * The native theatre is the surface that only ever got inspected through its
 * external-source fallback. This renders the player with a policy-approved direct
 * stream, so the theatre chrome (poster, seek bar, elapsed time, controls) is
 * composed for real and captured.
 *
 * Robolectric has no media codecs, so no decoded video frame can appear here;
 * what this proves is that the native path builds its frame and chrome instead of
 * dropping to the fallback. Decoded playback still needs a device.
 */
abstract class VideoNativeFrameBase {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    protected abstract val frameName: String

    protected fun renderNative() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    VideoLearningPlayer(
                        resourceUrl = "https://dw.com/de/video/stadtgruen",
                        directVideoUrl = "https://dw.com/media/stadtgruen.m3u8",
                        title = "Stadtgrün gegen Hitze",
                        transcriptOutcome = VideoTranscriptIngestion.StudyOutcome.NotServed(
                            "Für dieses Video ist noch kein Untertiteltrack kuratiert.",
                            VideoTranscriptIngestion.ReviewState.METADATA_ONLY
                        ),
                        posterHero = DOMAIN_HEROES["ENVIRONMENT_URBAN"],
                        onWordTapped = { _, _ -> },
                        onOpenOriginal = {}
                    )
                }
            }
        }
        repeat(4) {
            compose.mainClock.advanceTimeBy(400)
            compose.waitForIdle()
        }

        compose.onNodeWithText("Native Wiedergabe").assertExists()
        // The bottom control zone (seek bar, elapsed time) is composed only once
        // playback has started; before the first play the poster owns the frame.
        // Robolectric has no codecs, so it never starts: the centre play button is
        // the control that must be there.
        compose.onNodeWithTag("video_seek").assertDoesNotExist()
        compose.onNodeWithTag("video_elapsed").assertDoesNotExist()
        compose.onNodeWithTag("video_play_pause").assertExists()
        compose.onNodeWithText("Beim Anbieter öffnen").assertDoesNotExist()
        compose.onNodeWithTag("video_poster").assertExists()

        val widthDp = compose.activity.resources.configuration.screenWidthDp.toFloat()
        val gutter = 12f
        val playButton = compose.onNodeWithTag("video_play_pause").getUnclippedBoundsInRoot()
        assertTrue("play button overflows $playButton in ${widthDp}dp", playButton.left.value >= 0f && playButton.right.value <= widthDp)
        val caption = compose.onNodeWithText("Kein geprüftes Transkript verfügbar").getUnclippedBoundsInRoot()
        assertTrue("header pill overflows $caption in ${widthDp}dp", caption.left.value >= gutter && caption.right.value <= widthDp - gutter)

        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(
            view.width.coerceAtLeast(1), view.height.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "$frameName.png")).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun phoneNativeTheatre() = renderNative()
}

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class VideoNativeFramePhoneTest : VideoNativeFrameBase() {
    override val frameName = "video_native_theatre_390"
}

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w1280dp-h800dp-xhdpi")
class VideoNativeFrameDesktopTest : VideoNativeFrameBase() {
    override val frameName = "video_native_theatre_1280"
}

