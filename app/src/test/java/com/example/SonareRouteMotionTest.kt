package com.example

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import org.junit.Assert.assertEquals
import org.junit.Test

class SonareRouteMotionTest {
    @Test fun inwardAndOutwardCompanionRoutesKeepTheirOwnChromeStill() {
        listOf(ROUTE_EXPLORE to ROUTE_PODCASTS, ROUTE_COACH to ROUTE_AI_TRAINING,
            ROUTE_PROFILE to ROUTE_LEGAL, ROUTE_PROFILE to ROUTE_PERSONALISATION).forEach { (from, to) ->
            assertEquals(SonareRouteMotion.ROOM, sonareRouteMotion(from, to, true))
            assertEquals(SonareRouteMotion.ROOM, sonareRouteMotion(to, from, true))
        }
    }

    @Test fun staticMotionSuppliesNoEnterOrExitForEveryPageKind() {
        listOf(ROUTE_HUB to ROUTE_STUDIO, ROUTE_EXPLORE to ROUTE_PODCASTS,
            ROUTE_STUDIO to ROUTE_LISTENING, null to ROUTE_HUB).forEach { (from, to) ->
            listOf(false, true).forEach { pop ->
                assertEquals(EnterTransition.None, sonareRouteEnter(from, to, pop, animate = false))
                assertEquals(ExitTransition.None, sonareRouteExit(from, to, pop, animate = false))
            }
        }
    }

    @Test fun unrelatedRoutesRetainExistingTopAndBranchBehavior() {
        assertEquals(SonareRouteMotion.TOP, sonareRouteMotion(ROUTE_HUB, ROUTE_STUDIO, true))
        assertEquals(SonareRouteMotion.BRANCH, sonareRouteMotion(ROUTE_STUDIO, ROUTE_LISTENING, true))
        assertEquals(SonareRouteMotion.BRANCH, sonareRouteMotion(null, ROUTE_HUB, true))
    }

    @Test fun progressLibraryAndToolsUseTheSameRoomMotionButNotUnrelatedStudioTools() {
        assertEquals(SonareRouteMotion.ROOM, sonareRouteMotion(ROUTE_FORTSCHRITT, ROUTE_FEHLERMUSTER, true))
        assertEquals(SonareRouteMotion.ROOM, sonareRouteMotion(ROUTE_GRAMMATIK_BIBLIOTHEK_TOPIC, ROUTE_FEHLERMUSTER, true))
        assertEquals(SonareRouteMotion.BRANCH, sonareRouteMotion(ROUTE_STUDIO, ROUTE_SATZORDNUNG, true))
    }

}
