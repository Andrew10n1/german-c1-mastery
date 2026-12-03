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
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertCountEquals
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
import org.robolectric.RobolectricTestRunner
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
    protected open val pinnedFill: Boolean = false
    protected open val posterHeroFixture: com.example.ui.components.DomainHero? = com.example.ui.components.DOMAIN_HEROES["ENVIRONMENT_URBAN"]

    protected open fun outcome(): VideoTranscriptIngestion.StudyOutcome = VideoTranscriptIngestion.StudyOutcome.NotServed(
        "Für dieses Video ist noch kein Untertiteltrack kuratiert.",
        VideoTranscriptIngestion.ReviewState.METADATA_ONLY
    )

    protected open val expectCaption: String = "Kein geprüftes Transkript verfügbar"

    protected fun renderNative() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    VideoLearningPlayer(
                        resourceUrl = "https://dw.com/de/video/stadtgruen",
                        directVideoUrl = "https://dw.com/media/stadtgruen.m3u8",
                        title = "Stadtgrün gegen Hitze",
                        transcriptOutcome = outcome(),
                        posterHero = posterHeroFixture,
                        onWordTapped = { _, _ -> },
                        onOpenOriginal = {},
                        fillHeight = pinnedFill,
                        modifier = if (pinnedFill) Modifier.fillMaxSize() else Modifier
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
        fun checkCaption() {
            val caption = compose.onNodeWithText(expectCaption).getUnclippedBoundsInRoot()
            assertTrue("header pill overflows $caption in ${widthDp}dp", caption.left.value >= gutter && caption.right.value <= widthDp - gutter)
        }
        fun shotTo(name: String) {
            val view = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(
                view.width.coerceAtLeast(1), view.height.coerceAtLeast(1),
                Bitmap.Config.ARGB_8888
            )
            compose.runOnUiThread { view.draw(Canvas(bitmap)) }
            val dir = File("build/screenshots").apply { mkdirs() }
            FileOutputStream(File(dir, "$name.png")).use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        if (pinnedFill) {
            // 3 Dec 2026 Berlin (Instinct): the transcript hint line lives in the Quelle & Bild sheet, not on the page.
            compose.onAllNodesWithText(expectCaption).assertCountEquals(0)
            shotTo(frameName)
            compose.onNodeWithTag("video_source_info").performClick()
            compose.mainClock.advanceTimeBy(400)
            compose.waitForIdle()
            compose.onNodeWithTag("source_sheet").assertExists()
            shotTo(frameName + "_sheet")
        } else {
            checkCaption()
            shotTo(frameName)
        }
    }

    @Test
    fun phoneNativeTheatre() = renderNative()
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class VideoNativeFramePhoneTest : VideoNativeFrameBase() {
    override val frameName = "video_native_theatre_390"
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w1280dp-h800dp-xhdpi")
class VideoNativeFrameDesktopTest : VideoNativeFrameBase() {
    override val frameName = "video_native_theatre_1280"
}


@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h1400dp-xxhdpi")
open class VideoServedTranscriptPhoneTest : VideoNativeFrameBase() {
    override val frameName: String = "video_served_transcript_390"
    override val expectCaption: String = "Geprüftes Transkript · Tippe ein Wort für Übersetzung und Wortschatz"
    override fun outcome(): VideoTranscriptIngestion.StudyOutcome = VideoTranscriptIngestion.serveForStudy(
        VideoTranscriptIngestion.CuratedVideoEntry(
            videoId = "stadtgruen",
            titleDe = "Stadtgrün gegen Hitze",
            sourceName = "DW",
            pageUrl = "https://dw.com/de/video/stadtgruen",
            review = VideoTranscriptIngestion.ReviewState.REVIEWED,
            relatedSkills = emptySet(),
            noticeDe = null,
            captionTrackUrl = null,
            transcriptVtt = "WEBVTT\n\n00:00.000 --> 00:04.000\nBäume kühlen die Stadt im Sommer.\n\n00:04.000 --> 00:09.000\nVor allem Straßen mit Schatten bleiben kühler.\n\n00:09.000 --> 00:14.000\nDeshalb pflanzen viele Städte neue Bäume.\n\n00:14.000 --> 00:19.000\nDas senkt auch die Kosten für Klimaanlagen."
        )
    )
}


@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class VideoImmersiveShotTest : VideoServedTranscriptPhoneTest() {
    override val frameName: String = "video_immersive_390"
    override val pinnedFill: Boolean = true
    // Topic-matching bank photo (green forest) as render fixture, not the skyline.
    override val posterHeroFixture: com.example.ui.components.DomainHero? =
        com.example.ui.components.DomainHero(com.example.R.drawable.photo_disc_blackforest, "Foto: Smilla Heckel · CC BY-SA 4.0")
}
