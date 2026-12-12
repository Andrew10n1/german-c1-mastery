package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasText
import com.example.SonareRobolectricTestRunner
import com.example.ui.NaturalnessCoachUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render proof for the Sprechen hub (12 Dec 2026): the fold frame (844dp) and a tall frame
 * (4600dp) with "Mehr Übungen" expanded, so the lower half is captured too.
 * PNGs: speak_hub_fold_390.png, speak_hub_tall_390.png, speak_hub_tall_first_run_390.png.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class SpeakHomeHubShotTest : RealContentBase() {
    private fun show(returning: Boolean) = runTestBlock {
        val state = realState(returning = returning)
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    SpeakHomeScreen(
                        controlState = state,
                        naturalnessState = NaturalnessCoachUiState.Idle,
                        onCoachNaturalness = { _, _ -> },
                        onSaveCorrection = { _, _ -> },
                        onResetCoach = {},
                        onOpenBundestag = {},
                    )
                }
            }
        }
        settle()
    }

    @Test fun fold() { show(returning = true); shot("speak_hub_fold_390") }

    @Test @Config(sdk = [35], qualifiers = "w390dp-h4600dp-xxhdpi")
    fun tall() {
        show(returning = true)
        expandToggleUntilExists("speak_more_btn", hasText("Szenarien", substring = true), "Szenarien section")
        shot("speak_hub_tall_390")
    }

    @Test @Config(sdk = [35], qualifiers = "w390dp-h4600dp-xxhdpi")
    fun tallFirstRun() {
        show(returning = false)
        expandToggleUntilExists("speak_more_btn", hasText("Szenarien", substring = true), "Szenarien section")
        shot("speak_hub_tall_first_run_390")
    }
}
