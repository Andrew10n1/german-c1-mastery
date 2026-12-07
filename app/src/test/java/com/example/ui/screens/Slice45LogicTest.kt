package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

/** Pure logic added in UX slices A4/A5 (7 Dec 2026): shadowing round persistence and placement progress. */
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
    fun placementProgressStartsAtZeroAndCountsAnsweredQuestions() {
        assertEquals(0f, placementProgress(0, 14), 0.0001f)
        assertEquals(0.5f, placementProgress(7, 14), 0.0001f)
        assertEquals(1f, placementProgress(14, 14), 0.0001f)
        assertEquals(1f, placementProgress(20, 14), 0.0001f)
        assertEquals(0f, placementProgress(3, 0), 0.0001f)
    }
}
