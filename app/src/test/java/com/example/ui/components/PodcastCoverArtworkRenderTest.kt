package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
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
 * The reference's audio player opens on warm artwork. When the feed supplies no
 * cover, the app draws its own light — not a flat card, and never a fabricated
 * publisher image: the artwork layer exists, no publisher credit is claimed, and
 * the frame is captured so the pixels can be looked at.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class PodcastCoverArtworkRenderTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun coverWithoutPublisherArtworkIsWarmArtwork() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            GermanC1Theme {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(LocalVibePalette.current.canvasBg)
                        .padding(18.dp)
                ) {
                    EditorialCoverPanel(
                        title = "Wie Forschung den Körper versteht",
                        pubDate = "Mi, 25 Nov 2026",
                        durationLabel = "6:00",
                        artworkUrl = null,
                        artworkPublisher = "",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        repeat(3) {
            compose.mainClock.advanceTimeBy(200)
            compose.waitForIdle()
        }

        compose.onNodeWithTag("podcast_cover").assertExists()
        // The warm-light layer is drawn when there is no publisher image.
        compose.onNodeWithTag("podcast_cover_artwork").assertExists()
        // No publisher claim may appear without publisher artwork.
        compose.onNodeWithTag("podcast_publisher_artwork").assertDoesNotExist()
        compose.onNodeWithTag("podcast_publisher_artwork_loaded").assertDoesNotExist()
        compose.onNodeWithText("HÖRSTÜCK").assertExists()
        compose.onNodeWithText("Wie Forschung den Körper versteht").assertExists()

        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(
            view.width.coerceAtLeast(1), view.height.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        val dir = File("build/screenshots").apply { mkdirs() }
        val file = File(dir, "podcast_cover_artwork_390.png")
        FileOutputStream(file).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        assertTrue("cover shot was not written", file.length() > 0)
    }
}

