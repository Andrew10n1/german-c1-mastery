package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

/** Pure logic added in UX slices A4/A5 (7 Dec 2026): shadowing round persistence and placement progress (placement: adaptive bar, 8 Dec 2026). */
class Slice45LogicTest {
    @Test
    fun coveragesRoundTripThroughTheSavedString() {
        val values = listOf(83, 100, 0, 57)
        assertEquals(values, decodeCoverages(encodeCoverages(values)))
        assertEquals("", encodeCoverages(emptyList()))
        assertEquals(emptyList<Int>(), decodeCoverages(""))
        assertEquals(emptyList<Int>(), decodeCoverages("   "))
    }

    @Test
    fun decodeIgnoresGarbageEntries() {
        assertEquals(listOf(10, 30), decodeCoverages("10,x,,30"))
    }

    @Test
    fun meanCoverageIsTheIntegerMeanAndZeroWhenNothingScored() {
        assertEquals(0, meanCoverage(emptyList()))
        assertEquals(80, meanCoverage(listOf(100, 60)))
        assertEquals(66, meanCoverage(listOf(100, 50, 50)))
    }

    @Test
    fun placementProgressTracksPrecisionNotAFixedTotal() {
        // 8 Dec 2026: placement is adaptive, so the bar shows how far the level is pinned down.
        assertEquals(0f, placementPrecisionProgress(0.0), 0.0001f)
        assertEquals(0.5f, placementPrecisionProgress(0.5), 0.0001f)
        assertEquals(1f, placementPrecisionProgress(1.0), 0.0001f)
        assertEquals(1f, placementPrecisionProgress(1.7), 0.0001f)
        assertEquals(0f, placementPrecisionProgress(-0.2), 0.0001f)
    }
}
