package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.ui.NaturalnessCoachUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render proof for redesign screens that had no shot (4 Dec 2026, Instinct): SpeakHome and Coach hub.
 * PNGs: redesign_speak_home_390.png, redesign_coach_hub_390.png.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class RedesignUnrenderedShotTest : RealContentBase() {
    @Test fun speakHome() = runTestBlock {
        val state = realState(returning = true)
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    SpeakHomeScreen(
                        controlState = state,
                        naturalnessState = NaturalnessCoachUiState.Idle,
                        onCoachNaturalness = { _, _ -> },
                        onSaveCorrection = { _, _ -> },
                        onResetCoach = {},
                    )
                }
            }
        }
        shot("redesign_speak_home_390")
    }

    @Test fun coachHub() = runTestBlock {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    CoachHubScreen(currentPriorityDe = "Konjunktiv II in Hörtexten festigen")
                }
            }
        }
        shot("redesign_coach_hub_390")
    }
}
