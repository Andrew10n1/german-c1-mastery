package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.example.ROUTE_HUB
import com.example.SonareRobolectricTestRunner
import com.example.topDestinationsFor
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareSpace
import com.example.ui.theme.FloatingDockNavigationBar
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h720dp-xxhdpi")
class SonareSharedControlsPreviewTest : BeatShotTestBase() {
    @Test fun dockSelectionAndButtonStatesAtNarrowLargeType() {
        compose.setContent {
            GermanC1Theme {
                val density = LocalDensity.current.density
                var selection by remember { mutableStateOf(ROUTE_HUB) }
                var actionLabel by remember { mutableStateOf("Anhören") }
                val destinations = topDestinationsFor(LocalVibePalette.current.iconSet).map {
                    if (it.testTag == "nav_library") it.copy(badge = true) else it
                }
                CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 1.3f)) {
                    Box(Modifier.fillMaxSize().background(SonareColor.Canvas)) {
                        Column(Modifier.padding(SonareSpace.screenMargin), verticalArrangement = Arrangement.spacedBy(SonareSpace.md)) {
                            AppButton(actionLabel, { actionLabel = "Nochmal anhören" }, tag = "shared_controls_primary")
                            AppButton("Noch nicht verfügbar", {}, enabled = false, tag = "shared_controls_disabled")
                            AppButton("Zu den Fragen", {}, style = AppButtonStyle.Secondary, tag = "shared_controls_secondary")
                            AppButton("Quelle", {}, style = AppButtonStyle.Tertiary, tag = "shared_controls_tertiary")
                        }
                        FloatingDockNavigationBar(destinations, selection, { selection = it }, Modifier.align(Alignment.BottomCenter))
                    }
                }
            }
        }
        settle()
        compose.onNodeWithTag("nav_session").assertIsSelected()
        compose.onNodeWithTag("nav_explore").assertIsNotSelected()
        compose.onNodeWithTag("nav_library").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        compose.onNodeWithTag("nav_library").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Wiederholung fällig"))
        compose.onNodeWithTag("shared_controls_disabled").assertIsNotEnabled()
        shot("sonare_shared_controls_today")
        compose.onNodeWithTag("nav_explore").performClick()
        compose.onNodeWithTag("shared_controls_primary").performClick()
        settle()
        compose.onNodeWithTag("nav_explore").assertIsSelected()
        compose.onNodeWithTag("nav_session").assertIsNotSelected()
        compose.onNodeWithTag("shared_controls_primary").assertTextEquals("Nochmal anhören")
        shot("sonare_shared_controls_explore")
    }
}
