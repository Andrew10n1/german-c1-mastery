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
import org.junit.Assert.assertNull
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MainActivityNavigationTest {
    @get:Rule
    val compose = createComposeRule()

    // 30 Nov 2026 overhaul: the shell is four destinations. Coach and Profil
    // are contextual entries (Heute masthead), not dock tabs. This replaces the
    // five-destination contract of §10 (29 Nov 2026), which the request retired.
    @Test
    fun bottomBarExposesFourPrimaryDestinations() {
        val destinations = topDestinationsFor(appIconSet())
        val expectedTags = listOf("nav_session", "nav_explore", "nav_speak", "nav_library")
        assertEquals(
            listOf("Heute", "Entdecken", "Studio", "Bibliothek"),
            destinations.map { it.label }
        )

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
                hasTestTag("nav_library")
        ).assertCountEquals(4)
        expectedTags.forEach { compose.onNodeWithTag(it).assertExists() }
        compose.onNodeWithText("Studio").assertExists()
        compose.onNodeWithText("Bibliothek").assertExists()
    }

    @Test
    fun practiceSubScreensKeepStudioSelected() {
        listOf(ROUTE_SPEAK, ROUTE_LISTENING, ROUTE_LESESAAL, ROUTE_WRITING, ROUTE_UBEN, ROUTE_EXAM)
            .forEach { route ->
                assertEquals(route, ROUTE_STUDIO, dockRouteFor(route))
            }
        assertEquals(ROUTE_BIBLIOTHEK, dockRouteFor(ROUTE_BIBLIOTHEK))
    }

    @Test
    fun reselectingAnActiveDockBranchReturnsToItsRoot() {
        listOf(ROUTE_SPEAK, ROUTE_LISTENING, ROUTE_LESESAAL, ROUTE_WRITING, ROUTE_UBEN, ROUTE_EXAM)
            .forEach { route ->
                assertEquals(ROUTE_STUDIO, dockRouteFor(route))
                assertEquals(true, shouldReturnToDockRoot(route, ROUTE_STUDIO))
            }
        assertEquals(true, shouldReturnToDockRoot(ROUTE_PROFILE, ROUTE_HUB))
        assertEquals(false, shouldReturnToDockRoot(ROUTE_STUDIO, ROUTE_STUDIO))
        assertEquals(false, shouldReturnToDockRoot(ROUTE_EXPLORE, ROUTE_STUDIO))
    }

    @Test
    fun coachAndProfileAreNotDockDestinations() {
        val routes = topDestinationsFor(appIconSet()).map { it.route }
        assertEquals(4, routes.size)
        assertEquals(false, routes.contains(ROUTE_PROFILE))
        assertEquals(false, routes.contains(ROUTE_COACH))
        // Profil takes the whole screen (a focused sub-screen), so the dock is
        // never visible there; if it ever were, Heute must stay lit rather than
        // nothing. Coach is reached from the Heute masthead and keeps Heute lit.
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_PROFILE))
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_COACH))
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_ROADMAP))
    }
}
