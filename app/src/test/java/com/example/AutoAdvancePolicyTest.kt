package com.example

import com.example.domain.engine.AutoAdvancePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoAdvancePolicyTest {
    @Test fun wrongAnswersNeverAutoAdvance() {
        assertNull(AutoAdvancePolicy.dwellMs(correct = false, usedHintOrIntervention = false, isLastItem = false, feedbackChars = 100))
    }

    @Test fun hintOrInterventionAndLastItemWaitForTap() {
        assertNull(AutoAdvancePolicy.dwellMs(true, true, false, 50))
        assertNull(AutoAdvancePolicy.dwellMs(true, false, true, 50))
    }

    @Test fun correctAnswerDwellScalesWithFeedbackLengthAndIsCapped() {
        assertEquals(AutoAdvancePolicy.BASE_MS, AutoAdvancePolicy.dwellMs(true, false, false, 0))
        val short = AutoAdvancePolicy.dwellMs(true, false, false, 20)!!
        val long = AutoAdvancePolicy.dwellMs(true, false, false, 120)!!
        assertTrue(long > short)
        assertEquals(AutoAdvancePolicy.MAX_MS, AutoAdvancePolicy.dwellMs(true, false, false, 100_000))
        assertEquals(AutoAdvancePolicy.BASE_MS, AutoAdvancePolicy.dwellMs(true, false, false, -5))
    }
}
