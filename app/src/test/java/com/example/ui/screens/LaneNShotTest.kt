package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DaylightEmptyVisual
import com.example.ui.ds.DaylightRadar
import com.example.ui.ds.DsActionTile
import com.example.ui.icons.AppIcon
import com.example.ui.ds.DaylightSplitBar
import com.example.ui.ds.EmptyVisualKind
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Render proof for lane N, text diet (3 Dec 2026, Instinct): Fortschritt, Profil, Üben and Coach after copy cuts. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class LaneNShotTest : ScreenCoverageBase() {
    @Test fun fortschritt() = checkFortschritt("lane_n_390")
    @Test fun profile() = checkProfile("lane_n_390")
    @Test fun ueben() = checkUeben("lane_n_390")
    @Test fun coach() = checkCoach("lane_n_390")

    @Test fun emptyVisualsAndSplitBar() = runTestBlock {
        compose.setContent {
            GermanC1Theme {
                Column(
                    Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    DaylightEmptyVisual(EmptyVisualKind.WORDS)
                    DaylightEmptyVisual(EmptyVisualKind.EAR)
                    DaylightEmptyVisual(EmptyVisualKind.CURVE)
                    DaylightSplitBar(listOf(70f, 40f, 80f, 15f))
                    DaylightRadar(listOf(0.8f, 0.45f, 0.6f, 0.25f, 0.7f, 0.5f))
                    DsActionTile(text = "KI-Training öffnen", icon = AppIcon.ADAPTATION, onClick = {})
                }
            }
        }
        settle()
        shot("lane_n_empty_visuals_390")
    }
}
