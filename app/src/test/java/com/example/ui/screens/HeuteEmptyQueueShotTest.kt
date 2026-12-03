package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Render proof for 3 Dec 2026 (owner decision, relayed): the mascot is
 * removed everywhere. The HEUTE empty queue stands on its own —
 * headline + Entdecken, no Fux typing beside it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class HeuteEmptyQueueShotTest : ScreenCoverageBase() {

    @Test fun heuteEmptyQueueWithoutMascot() = runTestBlock {
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    TodayRoute(
                        queue = emptyList(),
                        onStart = null,
                        startLabel = null,
                        emptyHeadline = "",
                        emptyBadgeText = "",
                        onExplore = {}
                    )
                }
            }
        }
        settle()
        shot("heute_empty_queue_no_mascot_390")
    }
}
