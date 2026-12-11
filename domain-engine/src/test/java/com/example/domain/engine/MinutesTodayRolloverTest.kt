package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Test

/** Engine audit finding 1: stored minutes only count on the day they were recorded. */
class MinutesTodayRolloverTest {
    @Test fun sameDayKeepsMinutes() =
        assertEquals(20, DiagnosticController.minutesTodayOn(20, lastActiveEpochDay = 100, today = 100))

    @Test fun nextMorningIsZero() =
        assertEquals(0, DiagnosticController.minutesTodayOn(20, lastActiveEpochDay = 100, today = 101))

    @Test fun clockMovedBackwardsIsZero() =
        assertEquals(0, DiagnosticController.minutesTodayOn(20, lastActiveEpochDay = 105, today = 101))
}
