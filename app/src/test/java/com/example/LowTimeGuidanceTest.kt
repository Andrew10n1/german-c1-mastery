package com.example

import com.example.ui.screens.LowTimeGuidance
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Low-time honesty onboarding copy (4 Dec 2026, Instinct; owner-approved). */
class LowTimeGuidanceTest {

    @Test
    fun tenMinutesOrLessShowsHonestCopy() {
        val text = LowTimeGuidance.honestyTextDe(10)
        assertTrue(text != null)
        assertTrue(text!!.contains("hältst du dein Deutsch frisch"))
        assertTrue(text.contains("20 Minuten"))
    }

    @Test
    fun lowerGoalsAlsoShowCopy() {
        assertTrue(LowTimeGuidance.honestyTextDe(5) != null)
        assertTrue(LowTimeGuidance.honestyTextDe(1)!!.contains("1 Minuten"))
    }

    @Test
    fun aboveTheBandShowsNothing() {
        assertNull(LowTimeGuidance.honestyTextDe(11))
        assertNull(LowTimeGuidance.honestyTextDe(15))
        assertNull(LowTimeGuidance.honestyTextDe(20))
        assertNull(LowTimeGuidance.honestyTextDe(45))
    }

    @Test
    fun switchLabelPointsToTheC1TrackGoal() {
        assertTrue(LowTimeGuidance.SWITCH_LABEL_DE.contains("${LowTimeGuidance.C1_GOAL_MINUTES} Minuten"))
    }
}
