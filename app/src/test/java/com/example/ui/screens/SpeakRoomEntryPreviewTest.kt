package com.example.ui.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.example.SonareRobolectricTestRunner
import com.example.ui.NaturalnessCoachUiState
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class SpeakRoomEntryPreviewTest : RealContentBase() {
    @Test fun realAudioAndScenarioChoicesBeforeScrolling() = runTestBlock {
        val state = realState(returning = false)
        var selected = ""
        compose.setContent {
            GermanC1Theme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f)) {
                    SpeakHomeScreen(
                        controlState = state,
                        naturalnessState = NaturalnessCoachUiState.Idle,
                        onCoachNaturalness = { _, _ -> },
                        onSaveCorrection = { _, _ -> },
                        onResetCoach = {},
                        onOpenBundestag = { selected = "Bundestag" },
                        onOpenLebenstage = { selected = "Lebenstage" },
                    )
                }
            }
        }
        settle()
        compose.onNodeWithTag("speak_back_btn").assertIsDisplayed()
        compose.onNodeWithTag("speak_bundestag_btn").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals("Bundestag", selected) }
        compose.onNodeWithTag("speak_lebenstage_btn").assertIsDisplayed()
            .assertTextContains("Szenen KI-geschrieben · Wendungen echt").performClick()
        compose.runOnIdle { assertEquals("Lebenstage", selected) }
        compose.onNodeWithTag("speak_hero_subtitle", useUnmergedTree = true)
            .assertTextContains("Die Rückmeldung ist eine KI-Einschätzung.")
        compose.onNodeWithTag("live_voice_toggle_btn").assertIsDisplayed()
        shot("sonare_speak_room_entry_large_type")
    }
}
