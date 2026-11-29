package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodes
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.ui.icons.appIconSet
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
    fun bottomBarExposesCurrentPrimaryDestinations() {
        val destinations = topDestinationsFor(appIconSet())
        val expectedTags = listOf("nav_session", "nav_explore", "nav_speak", "nav_fortschritt", "nav_profile")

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
            hasTestTag("nav_session") or hasTestTag("nav_explore") or hasTestTag("nav_speak") or
                hasTestTag("nav_fortschritt") or hasTestTag("nav_profile")
        ).assertCountEquals(5)
        expectedTags.forEach { compose.onNodeWithTag(it).assertExists() }
    }
}

