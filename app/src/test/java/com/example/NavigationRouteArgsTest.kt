package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NavigationRouteArgsTest {
    @Test
    fun storyRouteEncodesSlashesSpacesAndQuery() {
        assertEquals("story/a%2Fb%20c%3Fd%23e", storyRoute("a/b c?d#e"))
        assertEquals("story/plain_id-1", storyRoute("plain_id-1"))
    }

    @Test
    fun legalRouteEncodesDocument() {
        assertEquals("legal/privacy%20policy", legalRoute("privacy policy"))
    }

    @Test
    fun argumentRoutesDoNotRestoreState() {
        assertFalse(routeRestoresState("story/abc"))
        assertFalse(routeRestoresState("session?startIndex=0"))
        assertFalse(routeRestoresState("legal/privacy"))
        assertTrue(routeRestoresState(ROUTE_STUDIO))
        assertTrue(routeRestoresState(ROUTE_COACH))
    }

    @Test
    fun dockParentMapping() {
        // Audit M4 (3 Dec 2026, Instinct, lane I): Coach and Profil light Heute, their single parent.
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_COACH))
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_PROFILE))
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_ROADMAP))
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_FORTSCHRITT))
        assertEquals(ROUTE_BIBLIOTHEK, dockRouteFor(ROUTE_LESESAAL))
        assertEquals(ROUTE_EXPLORE, dockRouteFor(ROUTE_EXPLORE))
    }
}
