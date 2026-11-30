package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.example.ROUTE_FORTSCHRITT
import com.example.dockRouteFor
import com.example.topDestinationsFor
import com.example.ui.theme.FloatingDockNavigationBar
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class HomeAndDockShotTest : BeatShotTestBase() {
    @Test fun homeScoreTilesWithoutEvidenceShowOffen() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    Column(Modifier.padding(16.dp)) {
                        HomeStatRow(c1Evidence = false, c1Index = 52, readinessEvidence = false, readiness = 0)
                    }
                }
            }
        }
        settle()
        compose.onAllNodesWithText("Offen", substring = true, useUnmergedTree = true).assertCountEquals(2)
        shot("home_score_no_evidence")
    }

    @Test fun dockKeepsHeuteSelectedOnRoadmap() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg), contentAlignment = Alignment.BottomCenter) {
                    FloatingDockNavigationBar(
                        destinations = topDestinationsFor(LocalVibePalette.current.iconSet),
                        currentRoute = dockRouteFor("roadmap"),
                        onSelect = {}
                    )
                }
            }
        }
        settle()
        // 30 Nov 2026: Coach is a Heute branch, so Roadmap keeps Heute lit.
        compose.onNodeWithText("Heute").assertIsDisplayed()
        compose.onNodeWithText("Bibliothek").assertIsDisplayed()
        shot("dock_roadmap_selects_heute")
    }
}
