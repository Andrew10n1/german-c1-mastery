package com.example

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.ui.components.VideoLearningPlayer
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Device proof of the production native-video path: a real ZDF page is resolved
 * to its publisher-declared HLS stream, Media3 attaches, and playback position
 * advances. Position advancing proves connect + decode + progress; it does not
 * capture audible output.
 */
@RunWith(AndroidJUnit4::class)
class VideoNativePlaybackDeviceTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    // The overlay auto-hides ~3 s into playback, which also removes the
    // elapsed-time node. A tap on the frame brings it back; the tap only
    // happens when the node is already gone, so it cannot pause playback.
    private fun elapsedText(): String {
        if (runCatching { compose.onNodeWithTag("video_elapsed").fetchSemanticsNode() }.isFailure) {
            runCatching { compose.onNodeWithTag("video_stage").performClick() }
            compose.waitForIdle()
        }
        return runCatching {
            compose.onNodeWithTag("video_elapsed").fetchSemanticsNode()
                .config[SemanticsProperties.Text].joinToString(" ") { it.text }
        }.getOrDefault("")
    }

    @Test
    fun realPublisherStreamReachesNativePlayerAndPlays() {
        compose.setContent {
            GermanC1Theme {
                VideoLearningPlayer(
                    resourceUrl = "https://www.zdf.de/video/explainer/auslandsjournal-global-politix-100/globalpolitix-zoelle-104",
                    title = "Zölle, Zölle, Zölle!"
                )
            }
        }

        compose.waitUntil(timeoutMillis = 90_000) {
            runCatching { compose.onNodeWithText("Native Wiedergabe").assertIsDisplayed() }.isSuccess
        }
        compose.onNodeWithText("Native Wiedergabe").assertIsDisplayed()

        compose.onNodeWithTag("video_play_pause").performClick()

        compose.waitUntil(timeoutMillis = 90_000) {
            elapsedText().isNotBlank() && !elapsedText().startsWith("0:00")
        }
        val elapsed = elapsedText()
        assertFalse("Playback position must advance beyond 0:00, got $elapsed", elapsed.startsWith("0:00"))

        // Rendered device evidence of the native stage, saved to shared Pictures
        // so it survives instrumentation APK cleanup.
        // UIAutomation captures the video Surface too; decorView.draw does not.
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "native_video_device.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/MediaEvidence")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = compose.activity.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
            resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
    }

    @Test
    fun overlayAutoHidesDuringPlaybackAndReturnsOnTap() {
        compose.setContent {
            GermanC1Theme {
                VideoLearningPlayer(
                    resourceUrl = "https://www.zdf.de/video/explainer/auslandsjournal-global-politix-100/globalpolitix-zoelle-104",
                    title = "Zölle, Zölle, Zölle!"
                )
            }
        }

        compose.waitUntil(timeoutMillis = 90_000) {
            runCatching { compose.onNodeWithText("Native Wiedergabe").assertIsDisplayed() }.isSuccess
        }
        compose.onNodeWithTag("video_play_pause").performClick()
        compose.waitUntil(timeoutMillis = 90_000) {
            elapsedText().isNotBlank() && !elapsedText().startsWith("0:00")
        }

        // No further interaction: the overlay must hide itself ~3 s in.
        compose.waitUntil(timeoutMillis = 15_000) {
            runCatching { compose.onNodeWithTag("video_play_pause").assertDoesNotExist() }.isSuccess
        }
        compose.onNodeWithTag("video_stage").performClick()
        compose.onNodeWithTag("video_play_pause").assertIsDisplayed()
        compose.onNodeWithTag("video_seek").assertIsDisplayed()
    }
}
