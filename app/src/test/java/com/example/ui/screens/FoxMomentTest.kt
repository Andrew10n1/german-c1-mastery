package com.example.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FoxMomentTest {
    @Test
    fun foxOnlyAtRealStreakMilestones() {
        listOf(3, 7, 30).forEach { assertTrue("day $it", foxStreakMilestone(it)) }
        listOf(-1, 0, 1, 2, 4, 6, 8, 29, 31).forEach { assertFalse("day $it", foxStreakMilestone(it)) }
    }
}
