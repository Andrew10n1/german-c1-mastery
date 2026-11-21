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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.assertEquals
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MainActivityNavigationTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun bottomBarHasExactlyThreeNavigationItems() {
        val destinations = topDestinationsFor(iconSetFor(AppVibeTheme.PORSCHE_911))
        val expectedTags = listOf("nav_hub", "nav_speak", "nav_outcomes")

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
            hasTestTag("nav_hub") or hasTestTag("nav_speak") or hasTestTag("nav_outcomes")
        ).assertCountEquals(3)
        expectedTags.forEach { compose.onNodeWithTag(it).assertExists() }
        compose.onNodeWithTag("nav_explore").assertDoesNotExist()
        listOf("Lernen", "Sprechen", "Fortschritt").forEach {
            compose.onNodeWithText(it).assertExists()
        }
    }
}
