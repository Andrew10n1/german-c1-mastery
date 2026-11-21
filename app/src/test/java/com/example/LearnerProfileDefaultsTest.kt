package com.example

import com.example.domain.model.LearnerProfileDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearnerProfileDefaultsTest {
    @Test
    fun default_profile_is_neutral_and_blank_values_use_that_default() {
        assertEquals(LearnerProfileDefaults.NEUTRAL, LearnerProfileDefaults.normalize(null))
        assertEquals(LearnerProfileDefaults.NEUTRAL, LearnerProfileDefaults.normalize("  "))
        assertFalse(LearnerProfileDefaults.NEUTRAL.contains("Esslingen"))
        assertFalse(LearnerProfileDefaults.NEUTRAL.contains("Mercedes"))
        assertFalse(LearnerProfileDefaults.NEUTRAL.contains("SV 1845"))
    }

    @Test
    fun user_profile_is_trimmed_and_length_limited() {
        assertEquals("German learner", LearnerProfileDefaults.normalize(" German learner "))
        assertTrue(runCatching {
            LearnerProfileDefaults.normalize("x".repeat(LearnerProfileDefaults.MAX_LENGTH + 1))
        }.isFailure)
    }
}
