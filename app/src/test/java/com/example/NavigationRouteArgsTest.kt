package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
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
        // 7 Dec 2026 (UX audit P1-5): Coach and Profil are opened from Studio, so Studio stays lit.
        assertEquals(ROUTE_STUDIO, dockRouteFor(ROUTE_COACH))
        assertEquals(ROUTE_STUDIO, dockRouteFor(ROUTE_PROFILE))
        // Everything Studio's tiles open keeps Studio lit.
        listOf(ROUTE_SCHREIBEN_AUFGABEN, ROUTE_LESEN_UEBUNG, ROUTE_AUSSPRACHE, ROUTE_NACHSPRECHEN, ROUTE_FLASHCARDS)
            .forEach { assertEquals(it, ROUTE_STUDIO, dockRouteFor(it)) }
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_ROADMAP))
        assertEquals(ROUTE_HUB, dockRouteFor(ROUTE_FORTSCHRITT))
        listOf(ROUTE_LESESAAL, ROUTE_LESETEXTE, ROUTE_MEINE_QUELLEN, ROUTE_PODCASTS, ROUTE_VIDEO_CATALOGUE, ROUTE_HOERBUCH)
            .forEach { assertEquals(it, ROUTE_EXPLORE, dockRouteFor(it)) }
        assertEquals(ROUTE_EXPLORE, dockRouteFor(ROUTE_EXPLORE))
    }
}
