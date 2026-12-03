package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasTestTag
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
    val compose = createAndroidComposeRule<ComponentActivity>()

    // 30 Nov 2026 overhaul: the shell is four destinations. Coach and Profil
    // are contextual entries (Heute masthead), not dock tabs. This replaces the
    // five-destination contract of §10 (29 Nov 2026), which the request retired.
    @Test
    fun bottomBarExposesFourPrimaryDestinations() {
        val destinations = topDestinationsFor(appIconSet())
        val expectedTags = listOf("nav_session", "nav_explore", "nav_studio", "nav_library")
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
            hasTestTag("nav_session") or hasTestTag("nav_explore") or hasTestTag("nav_studio") or
                hasTestTag("nav_library")
        ).assertCountEquals(4)
        expectedTags.forEach { compose.onNodeWithTag(it).assertExists() }
        compose.onNodeWithText("Studio").assertExists()
        compose.onNodeWithText("Bibliothek").assertExists()
    }

    @Test
    fun practiceSubScreensKeepStudioSelected() {
        listOf(ROUTE_SPEAK, ROUTE_LISTENING, ROUTE_WRITING, ROUTE_UBEN, ROUTE_EXAM)
            .forEach { route ->
                assertEquals(route, ROUTE_STUDIO, dockRouteFor(route))
            }
        assertEquals(ROUTE_BIBLIOTHEK, dockRouteFor(ROUTE_BIBLIOTHEK))
    }

    @Test
    fun reselectingAnActiveDockBranchReturnsToItsRoot() {
        listOf(ROUTE_SPEAK, ROUTE_LISTENING, ROUTE_WRITING, ROUTE_UBEN, ROUTE_EXAM)
            .forEach { route ->
                assertEquals(ROUTE_STUDIO, dockRouteFor(route))
                assertEquals(true, shouldReturnToDockRoot(route, ROUTE_STUDIO))
            }
        // Audit M4 (3 Dec 2026, Instinct, lane I): Profil's dock parent is Heute now.
        assertEquals(true, shouldReturnToDockRoot(ROUTE_PROFILE, ROUTE_HUB))
        assertEquals(false, shouldReturnToDockRoot(ROUTE_PROFILE, ROUTE_STUDIO))
        assertEquals(false, shouldReturnToDockRoot(ROUTE_STUDIO, ROUTE_STUDIO))
        assertEquals(false, shouldReturnToDockRoot(ROUTE_EXPLORE, ROUTE_STUDIO))
    }

    @Test
    fun lesesaalBelongsToBibliothekAndReturnsToItsRoot() {
        assertEquals(ROUTE_BIBLIOTHEK, dockRouteFor(ROUTE_LESESAAL))
        assertEquals(true, shouldReturnToDockRoot(ROUTE_LESESAAL, ROUTE_BIBLIOTHEK))
    }

    @Test
    fun coachAndProfileAreNotDockDestinations() {
        val routes = topDestinationsFor(appIconSet()).map { it.route }
        assertEquals(4, routes.size)
        assertEquals(false, routes.contains(ROUTE_PROFILE))
        assertEquals(false, routes.contains(ROUTE_COACH))
        // Profile and Coach are contextual branches of Heute, not dock roots.
        // The global dock remains available on Profile and keeps Heute selected;
        // Coach also belongs to the Heute branch when opened from its masthead.
        // Audit M4 (3 Dec 2026, Instinct, lane I): the assertions now match that
        // comment — the code mapped both to Studio until today.
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_PROFILE))
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_COACH))
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_ROADMAP))
    }
    @Test
    fun immersiveRoutesHidePrimaryNavigation() {
        listOf(
            ROUTE_EXAM,
            ROUTE_PLACEMENT,
            ROUTE_PAYWALL,
            ROUTE_DEBRIEF,
            ROUTE_LESESAAL,
            ROUTE_LISTENING,
            ROUTE_WRITING,
            ROUTE_SPEAK,
            ROUTE_UBEN,
            "session/active",
            "story/active"
        ).forEach { route ->
            assertEquals("Dock should be hidden for $route", true, shouldHidePrimaryNavigation(route, false))
        }
    }

    @Test
    fun articleReaderOverlayHidesNavigationRegardlessOfUnderlyingRoute() {
        listOf(ROUTE_HUB, ROUTE_EXPLORE, ROUTE_STUDIO, ROUTE_BIBLIOTHEK).forEach { route ->
            assertEquals("Reader overlay on $route", true, shouldHidePrimaryNavigation(route, true))
        }
        assertEquals(false, shouldHidePrimaryNavigation(ROUTE_EXPLORE, false))
    }

    @Test
    fun navigationReturnsAfterImmersiveFlowEnds() {
        assertEquals(false, shouldHidePrimaryNavigation(ROUTE_HUB, false))
        assertEquals(false, shouldHidePrimaryNavigation(ROUTE_EXPLORE, false))
        assertEquals(false, shouldHidePrimaryNavigation(ROUTE_STUDIO, false))
        assertEquals(false, shouldHidePrimaryNavigation(ROUTE_BIBLIOTHEK, false))
    }

}
