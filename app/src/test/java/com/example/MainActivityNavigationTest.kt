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
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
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
        // 7 Dec 2026 (UX audit P1-5): Profil is opened from Studio; Studio is its dock parent.
        assertEquals(true, shouldReturnToDockRoot(ROUTE_PROFILE, ROUTE_STUDIO))
        assertEquals(false, shouldReturnToDockRoot(ROUTE_PROFILE, ROUTE_HUB))
        assertEquals(false, shouldReturnToDockRoot(ROUTE_STUDIO, ROUTE_STUDIO))
        assertEquals(false, shouldReturnToDockRoot(ROUTE_EXPLORE, ROUTE_STUDIO))
    }

    @Test
    fun lesesaalBelongsToEntdeckenAndReturnsToItsRoot() {
        assertEquals(ROUTE_EXPLORE, dockRouteFor(ROUTE_LESESAAL))
        assertEquals(true, shouldReturnToDockRoot(ROUTE_LESESAAL, ROUTE_EXPLORE))
    }

    @Test fun discoveryShelvesKeepEntdeckenSelected() {
        listOf(ROUTE_HOERBUCH, ROUTE_LESETEXTE, ROUTE_MEINE_QUELLEN, ROUTE_PODCASTS, ROUTE_VIDEO_CATALOGUE).forEach { route ->
            assertEquals(ROUTE_EXPLORE, dockRouteFor(route))
            assertEquals(true, shouldReturnToDockRoot(route, ROUTE_EXPLORE))
        }
        assertEquals(ROUTE_STUDIO, dockRouteFor(ROUTE_LESEN_UEBUNG))
    }

    @Test
    fun coachAndProfileAreNotDockDestinations() {
        val routes = topDestinationsFor(appIconSet()).map { it.route }
        assertEquals(4, routes.size)
        assertEquals(false, routes.contains(ROUTE_PROFILE))
        assertEquals(false, routes.contains(ROUTE_COACH))
        // Profile and Coach are contextual branches, not dock roots. They are opened from
        // Studio's header buttons, so the dock keeps Studio selected (7 Dec 2026, UX audit
        // P1-5; this reverses the 3 Dec 2026 M4 mapping to Heute).
        assertEquals(ROUTE_STUDIO, dockRouteFor(ROUTE_PROFILE))
        assertEquals(ROUTE_STUDIO, dockRouteFor(ROUTE_COACH))
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_ROADMAP))
    }
    @Test
    fun immersiveRoutesHidePrimaryNavigation() {
        listOf(
            ROUTE_EXAM,
            ROUTE_PLACEMENT,
            ROUTE_DEBRIEF,
            ROUTE_LESESAAL,
            ROUTE_LISTENING,
            ROUTE_WRITING,
            ROUTE_SPEAK,
            ROUTE_UBEN,
            ROUTE_NACHSPRECHEN,
            ROUTE_SCHREIBEN_AUFGABEN,
            ROUTE_BUNDESTAG_SPRECHEN,
            ROUTE_HOEREN_UEBUNG,
            ROUTE_AUSSPRACHE,
            ROUTE_DIKTAT,
            ROUTE_SATZORDNUNG,
            "session/active",
            "story/active"
        ).forEach { route ->
            assertEquals("Dock should be hidden for $route", true, shouldHidePrimaryNavigation(route, false))
        }
    }

    @Test
    fun articleReaderOverlayHidesNavigationOnlyOnItsHostRoutes() {
        listOf(ROUTE_EXPLORE, ROUTE_BIBLIOTHEK, ROUTE_SESSION).forEach { route ->
            assertEquals("Reader overlay on $route", true, shouldHidePrimaryNavigation(route, true))
        }
        assertEquals(false, shouldHidePrimaryNavigation(ROUTE_EXPLORE, false))
        assertEquals(false, shouldHidePrimaryNavigation(ROUTE_HUB, true))
        assertEquals(false, shouldHidePrimaryNavigation(ROUTE_STUDIO, true))
    }

    @Test
    fun navigationReturnsAfterImmersiveFlowEnds() {
        assertEquals(false, shouldHidePrimaryNavigation(ROUTE_HUB, false))
        assertEquals(false, shouldHidePrimaryNavigation(ROUTE_EXPLORE, false))
        assertEquals(false, shouldHidePrimaryNavigation(ROUTE_STUDIO, false))
        assertEquals(false, shouldHidePrimaryNavigation(ROUTE_BIBLIOTHEK, false))
    }

}
