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
        // Audit M4 (3 Dec 2026, Instinct, lane I): Coach and Profil light Heute, their single parent.
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_COACH))
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_PROFILE))
        assertEquals(ROUTE_STUDIO, dockRouteFor(ROUTE_SPEAK))
        assertEquals(ROUTE_STUDIO, dockRouteFor(ROUTE_EXAM))
        assertEquals(ROUTE_BIBLIOTHEK, dockRouteFor(ROUTE_LESESAAL))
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
        // Audit M4 (3 Dec 2026, Instinct, lane I): Coach reselects to its parent Heute.
        assertTrue(shouldReturnToDockRoot(ROUTE_COACH, ROUTE_HUB))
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
