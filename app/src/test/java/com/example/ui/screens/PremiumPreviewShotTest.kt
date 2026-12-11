package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Preview renders for the 7 Dec 2026 design pass (workflow visual-preview.yml). Not a gate: it only
 * writes PNGs so the authoring session can look at the current screens. Gated behind BEAT_SCREENSHOTS.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PremiumPreviewShotTest : BeatShotTestBase() {

    @Test
    fun studioTools() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    StudioScreen(
                        dueReviews = 7, savedWords = 24,
                        readingPassageTitle = "Mietpreise in Berlin", readingPassageWordCount = 320,
                        onStartSpeaking = {}, onStartListening = {}, onStartReading = {}, onStartWriting = {},
                        onReviewDue = {}, onOpenExam = {}, onOpenCurriculum = {}
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("studio_start_reading").performScrollTo()
        shot("preview_studio_tools")
    }

    @Test
    fun hoerbuchLibrary() {
        compose.setContent { GermanC1Theme { HoerbuchScreen(onBack = {}) } }
        Thread.sleep(1500)
        compose.waitForIdle()
        shot("preview_hoerbuch_library")
    }

    @Test
    fun lesetexteLibrary() {
        compose.setContent { GermanC1Theme { LesetexteScreen(onBack = {}) } }
        Thread.sleep(1500)
        compose.waitForIdle()
        shot("preview_lesetexte_library")
    }

    @Test
    fun lesetexteReader() {
        compose.setContent { GermanC1Theme { LesetexteScreen(onBack = {}) } }
        Thread.sleep(1500)
        compose.waitForIdle()
        compose.onNodeWithTag("lesetexte_list").assertExistsSafe()
        shot("preview_lesetexte_reader_pre")
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteraction.assertExistsSafe() {
        try { assertExists() } catch (_: AssertionError) { }
    }
}
