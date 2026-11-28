package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.domain.engine.VideoTranscriptIngestion
import com.example.ui.components.VideoLearningPlayer
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.reducedDuration
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Responsive/accessibility verification at 320, 390 and 840 dp (product-wide
 * visual gate). Each width is a separate Robolectric configuration.
 * Screenshots are written to build/screenshots for inspection. This is
 * rendered-layout evidence, not physical-device acceptance.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class VisualResponsiveVerificationTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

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

    private fun renderFallback(autoCaptions: Boolean = false) {
        val outcome = VideoTranscriptIngestion.StudyOutcome.NotServed(
            "Für dieses Video ist noch kein Untertiteltrack kuratiert.",
            if (autoCaptions) VideoTranscriptIngestion.ReviewState.AUTO_FETCHED
            else VideoTranscriptIngestion.ReviewState.METADATA_ONLY
        )
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    VideoLearningPlayer(
                        resourceUrl = "https://unknown.example.org/video/1",
                        title = "Stadtgrün gegen Hitze",
                        transcriptOutcome = outcome,
                        posterHero = com.example.ui.components.DOMAIN_HEROES["ENVIRONMENT_URBAN"],
                        onWordTapped = { _, _ -> },
                        onOpenOriginal = {}
                    )
                }
            }
        }
        compose.onNodeWithText("Externe Quelle", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Beim Anbieter öffnen").assertIsDisplayed()
        compose.onNodeWithTag("video_fallback_cover").assertIsDisplayed()
        compose.onNodeWithText("Stadtgrün gegen Hitze").assertIsDisplayed()
        compose.onNodeWithText("Foto: Pexels · Pixabay").assertIsDisplayed()
        val label = if (autoCaptions) "Auto-Untertitel ungeprüft · nicht als Lerntext"
        else "Kein geprüftes Transkript verfügbar"
        compose.onNodeWithText(label).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w320dp-h720dp-xxhdpi")
    fun videoFallbackAt320dp() {
        renderFallback()
        capture("video_fallback_320dp")
    }

    @Test
    @Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
    fun videoFallbackAt390dp() {
        renderFallback()
        capture("video_fallback_390dp")
    }

    @Test
    @Config(sdk = [35], qualifiers = "w840dp-h1000dp-xxhdpi")
    fun videoFallbackAt840dp() {
        renderFallback()
        capture("video_fallback_840dp")
    }

    @Test
    fun autoCaptionsAreNeverAdvertisedAsStudyText() {
        renderFallback(autoCaptions = true)
    }

    @Test
    fun reducedMotionCollapsesDurationsButKeepsTargets() {
        assertEquals(0, reducedDuration(reducedMotion = true, durationMs = 500))
        assertEquals(500, reducedDuration(reducedMotion = false, durationMs = 500))
        assertEquals(0, reducedDuration(reducedMotion = true, durationMs = 0))
    }

    @Test
    fun fallbackWithoutLicensedImageUsesTypographyAndKeepsProviderAction() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    VideoLearningPlayer(
                        resourceUrl = "https://unknown.example.org/video/1",
                        title = "Gespräch im Stadtrat",
                        onOpenOriginal = {}
                    )
                }
            }
        }
        compose.onNodeWithTag("video_fallback_cover").assertIsDisplayed()
        compose.onNodeWithText("VIDEO").assertIsDisplayed()
        compose.onNodeWithText("Beim Anbieter öffnen").assertIsDisplayed()
    }
}
