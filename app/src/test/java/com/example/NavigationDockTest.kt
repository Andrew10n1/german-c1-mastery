package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Dock and back-stack mapping (bug audit item 7, 2 Dec 2026, Instinct). Pure functions, no Android. */
class NavigationDockTest {
    @Test
    fun subScreensLightTheirDockParent() {
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_FORTSCHRITT))
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_ROADMAP))
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_AI_TRAINING))
        // 7 Dec 2026 (UX audit P1-5): Coach and Profil are opened from Studio, so Studio stays lit.
        assertEquals(ROUTE_STUDIO, dockRouteFor(ROUTE_COACH))
        assertEquals(ROUTE_STUDIO, dockRouteFor(ROUTE_PROFILE))
        assertEquals(ROUTE_STUDIO, dockRouteFor(ROUTE_SCHREIBEN_AUFGABEN))
        assertEquals(ROUTE_STUDIO, dockRouteFor(ROUTE_SPEAK))
        assertEquals(ROUTE_STUDIO, dockRouteFor(ROUTE_EXAM))
        assertEquals(ROUTE_EXPLORE, dockRouteFor(ROUTE_LESESAAL))
        assertEquals(ROUTE_STUDIO, dockRouteFor(ROUTE_LESEN_UEBUNG))
    }

    @Test
    fun dockRoutesMapToThemselvesAndUnknownRoutesPassThrough() {
        listOf(ROUTE_HUB, ROUTE_EXPLORE, ROUTE_STUDIO, ROUTE_BIBLIOTHEK).forEach {
            assertEquals(it, dockRouteFor(it))
        }
        assertEquals("story/x", dockRouteFor("story/x"))
        assertNull(dockRouteFor(null))
    }

    @Test
    fun tappingTheParentTabFromASubScreenReturnsToTheDockRoot() {
        // 7 Dec 2026: Coach reselects to its parent Studio (was Heute).
        assertTrue(shouldReturnToDockRoot(ROUTE_COACH, ROUTE_STUDIO))
        assertFalse(shouldReturnToDockRoot(ROUTE_COACH, ROUTE_HUB))
        assertTrue(shouldReturnToDockRoot(ROUTE_FORTSCHRITT, ROUTE_HUB))
        assertFalse(shouldReturnToDockRoot(ROUTE_STUDIO, ROUTE_STUDIO))
        assertFalse(shouldReturnToDockRoot(ROUTE_COACH, ROUTE_EXPLORE))
        assertFalse(shouldReturnToDockRoot(null, ROUTE_HUB))
    }

    @Test
    fun topLevelRoutesIncludeTheFourDockRoutes() {
        listOf(ROUTE_HUB, ROUTE_EXPLORE, ROUTE_STUDIO, ROUTE_BIBLIOTHEK).forEach {
            assertTrue(it in TopLevelRouteSet)
        }
    }
}
