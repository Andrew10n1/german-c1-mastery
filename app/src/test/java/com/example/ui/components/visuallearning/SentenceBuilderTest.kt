package com.example.ui.components.visuallearning

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Regression tests for the builder selection parsing shared by
 * [SentenceBuilder] and [WordFormationBuilder] (bug-pattern sweep, 29 Nov 2026):
 * a stale or corrupt restored csv must never produce a selection longer than
 * the target, or the empty-slot `repeat(target - selected.size)` loop crashes
 * with a negative count (same class as P0-1 `DsSkeletonLines`).
 */
class SentenceBuilderTest {

    @Test
    fun parseSelectedIndices_dropsDuplicates() {
        assertEquals(listOf(0, 1), parseSelectedIndices("0,0,1", validCount = 3))
    }

    @Test
    fun parseSelectedIndices_dropsOutOfRangeAndNonNumeric() {
        assertEquals(listOf(1), parseSelectedIndices("x,1,7,-2", validCount = 3))
    }

    @Test
    fun parseSelectedIndices_capsAtMaxCount() {
        assertEquals(listOf(0, 1), parseSelectedIndices("0,1,2,3", validCount = 4, maxCount = 2))
    }

    @Test
    fun parseSelectedIndices_emptyCsvIsEmpty() {
        assertEquals(emptyList<Int>(), parseSelectedIndices("", validCount = 3))
    }

    @Test
    fun parseSelectedIndices_negativeMaxCountIsEmpty() {
        assertEquals(emptyList<Int>(), parseSelectedIndices("0,1", validCount = 3, maxCount = -1))
    }
}
