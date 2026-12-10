package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionLengthSuggestionTest {

    private val choices = listOf(5, 10, 20, 45)

    @Test fun explicitFatigueSuggestsShortest() {
        val s = SessionLengthSuggestion.suggest(choices, 0, 30, selfReportedTired = true, usualMinutes = 20)
        assertEquals(5, s.minutes)
        assertEquals(true, s.reasonDe!!.contains("müde"))
    }

    @Test fun goalReachedSuggestsShortestWithHonestReason() {
        val s = SessionLengthSuggestion.suggest(choices, 35, 30, selfReportedTired = false, usualMinutes = 20)
        assertEquals(5, s.minutes)
        assertEquals(true, s.reasonDe!!.contains("Tagesziel"))
    }

    @Test fun wellPractisedShortensByOneStep() {
        val s = SessionLengthSuggestion.suggest(choices, 24, 30, selfReportedTired = false, usualMinutes = 45)
        assertEquals(20, s.minutes)
        assertEquals(true, s.reasonDe!!.contains("24 von 30"))
    }

    @Test fun freshLearnerKeepsChoiceWithoutReason() {
        val s = SessionLengthSuggestion.suggest(choices, 5, 30, selfReportedTired = false, usualMinutes = 20)
        assertEquals(20, s.minutes)
        assertNull(s.reasonDe)
    }

    @Test fun shortestChoiceNeverGoesLower() {
        val s = SessionLengthSuggestion.suggest(choices, 40, 30, selfReportedTired = true, usualMinutes = 5)
        assertEquals(5, s.minutes)
        assertNull(s.reasonDe)
    }

    @Test fun noGoalNeverGuesses() {
        val s = SessionLengthSuggestion.suggest(choices, 100, 0, selfReportedTired = false, usualMinutes = 10)
        assertEquals(10, s.minutes)
        assertNull(s.reasonDe)
    }
}
