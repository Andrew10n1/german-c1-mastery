package com.example.ui.components.visuallearning

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Regression tests for the [WordFormationBuilder] selection parsing
 * (bug-pattern sweep, 29 Nov 2026): a stale or corrupt restored csv must never
 * produce a selection longer than the morpheme target, or the empty-slot
 * `repeat(targetCount - selected.size)` loop crashes with a negative count
 * (same class as P0-1 `DsSkeletonLines`). The shuffled pool (`parts`) is
 * longer than the target when distractors are present, so the cap below the
 * pool size is the case that matters here.
 */
class WordFormationTableTest {

    @Test
    fun parseSelectedIndices_capsAtMorphemeCountBelowPoolSize() {
        // 4 shuffled parts (2 morphemes + 2 distractors); stale csv selects all 4.
        assertEquals(listOf(0, 1), parseSelectedIndices("0,1,2,3", validCount = 4, maxCount = 2))
    }

    @Test
    fun parseSelectedIndices_dropsDuplicates() {
        assertEquals(listOf(0, 2), parseSelectedIndices("0,0,2", validCount = 4, maxCount = 2))
    }

    @Test
    fun parseSelectedIndices_dropsOutOfRangeIndices() {
        assertEquals(listOf(1), parseSelectedIndices("1,9", validCount = 4, maxCount = 2))
    }
}
