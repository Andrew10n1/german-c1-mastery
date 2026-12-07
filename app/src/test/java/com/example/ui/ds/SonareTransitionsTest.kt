package com.example.ui.ds

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Page-transition tokens (7 Dec 2026): the slide distance is 8 % and every transition can be built. */
class SonareTransitionsTest {

    @Test
    fun slideDistanceIsEightPercentOfTheHeight() {
        assertEquals(0, SonareTransitions.slideDistance(0))
        assertEquals(80, SonareTransitions.slideDistance(1000))
        assertEquals(160, SonareTransitions.slideDistance(2000))
    }

    @Test
    fun everyTransitionIsConstructible() {
        assertNotNull(SonareTransitions.topLevelEnter())
        assertNotNull(SonareTransitions.topLevelExit())
        assertNotNull(SonareTransitions.pushEnter())
        assertNotNull(SonareTransitions.pushExit())
        assertNotNull(SonareTransitions.popEnter())
        assertNotNull(SonareTransitions.popExit())
    }

    @Test
    fun durationsFollowTheSpec() {
        assertEquals(160, SonareMotion.PAGE_TOP_LEVEL_MS)
        assertEquals(240, SonareMotion.ENTER_MS)
        assertTrue("exit is shorter than enter", SonareMotion.EXIT_MS < SonareMotion.ENTER_MS)
    }
}
