package com.example

import org.junit.Assert.assertEquals
import org.junit.Test

/** Lane O audit M5 (3 Dec 2026, Instinct): the six Lane H tool routes keep Heute lit in the dock. */
class LaneHDockRouteTest {
    @Test
    fun laneHToolRoutesMapToHub() {
        listOf(
            ROUTE_FEHLER_JOURNAL, ROUTE_SCHWACHSTELLEN, ROUTE_WORT_SICHTUNGEN, ROUTE_DIKTAT,
            ROUTE_REGISTER_LEITER, ROUTE_SRS_PROGNOSE, ROUTE_WOCHEN_BRIEF,
        ).forEach { assertEquals(it, ROUTE_HUB, dockRouteFor(it)) }
    }
}
