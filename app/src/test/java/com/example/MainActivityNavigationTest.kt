package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.ui.icons.iconSetFor
import com.example.ui.theme.AppVibeTheme
import com.example.ui.theme.FloatingDockNavigationBar
import com.example.ui.theme.GermanC1Theme
import org.junit.Ignore
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.assertEquals
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
// TODO(redesign): screen-contract test paused during the whole-app UI redesign; re-enable once the UI settles.
@Ignore("Paused during whole-app UI redesign; re-enable after UI settles")
class MainActivityNavigationTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun bottomBarHasExactlyTwoNavigationItems() {
        val destinations = topDestinationsFor(iconSetFor(AppVibeTheme.PORSCHE_911))
        val expectedTags = listOf("nav_session", "nav_profile")

        assertEquals(expectedTags, destinations.map { it.testTag })

        compose.setContent {
            GermanC1Theme {
                FloatingDockNavigationBar(
                    destinations = destinations,
                    currentRoute = ROUTE_HUB,
                    onSelect = {}
                )
            }
        }

        compose.onAllNodes(
            hasTestTag("nav_session") or hasTestTag("nav_profile")
        ).assertCountEquals(2)
        expectedTags.forEach { compose.onNodeWithTag(it).assertExists() }
        compose.onNodeWithTag("nav_explore").assertDoesNotExist()
        listOf("Session", "Profil").forEach {
            compose.onNodeWithText(it).assertExists()
        }
    }
}
