package com.example.ui.screens

import org.junit.Assert.*
import org.junit.Test

class SessionRailLightTest {
    @Test fun lampCentersMatchTheActualEqualSlotsAndGap() {
        assertEquals(48f, SessionRailLight.centerX(396f, 4f, 4, 0f), .001f)
        assertEquals(148f, SessionRailLight.centerX(396f, 4f, 4, 1f), .001f)
        assertEquals(198f, SessionRailLight.centerX(396f, 4f, 4, 1.5f), .001f)
        assertEquals(348f, SessionRailLight.centerX(396f, 4f, 4, 3f), .001f)
    }
    @Test fun oneTrackUsesCenterAndALongerQueueStillReachesItsLastTrack() {
        assertEquals(0f, SessionRailLight.displayPosition(1, 1), .001f)
        assertEquals(162f, SessionRailLight.centerX(324f, 4f, 1, 9f), .001f)
        assertEquals(11f, SessionRailLight.displayPosition(23, 23), .001f)
        assertTrue(SessionRailLight.displayPosition(22, 23) < SessionRailLight.displayPosition(23, 23))
    }
    @Test fun geometryRejectsBadInputAndNeverLeavesTheRail() {
        assertEquals(0f, SessionRailLight.centerX(Float.NaN, 4f, 7, 0f), .001f)
        val xs = (0..12).map { SessionRailLight.centerX(324f, 4f, 7, it/2f) }
        assertTrue(xs.all { it in 0f..324f })
        assertTrue(xs.zipWithNext().all { (a,b) -> b > a })
    }
}
