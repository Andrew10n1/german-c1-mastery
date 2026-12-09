package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure rules of the streak (8 Dec 2026). Epoch days are plain numbers; today = 100. */
class StreakPolicyTest {
    private val today = 100L
    private fun eval(vararg days: Long) = StreakPolicy.evaluate(days.toSet(), today)

    @Test fun noActivityIsNoStreakAndNoLine() {
        val s = eval()
        assertEquals(0, s.days)
        assertEquals(StreakPolicy.State.NONE, s.state)
        assertNull(StreakPolicy.lineDe(s))
    }

    @Test fun practisedTodayCountsTodayAndTheRunBefore() {
        val s = eval(98, 99, 100)
        assertEquals(3, s.days)
        assertEquals(StreakPolicy.State.COUNTED_TODAY, s.state)
        assertEquals(98L, s.startEpochDay)
        assertEquals("3 Tage in Folge · heute gezählt", StreakPolicy.lineDe(s))
    }

    @Test fun todayNotYetPractisedKeepsTheStreakOpenNotBroken() {
        val s = eval(98, 99)
        assertEquals(2, s.days)
        assertEquals(StreakPolicy.State.OPEN_TODAY, s.state)
        assertEquals("2 Tage in Folge · heute noch offen", StreakPolicy.lineDe(s))
    }

    @Test fun singleDayWordingIsSingular() {
        assertEquals("1 Tag in Folge · heute gezählt", StreakPolicy.lineDe(eval(100)))
    }

    @Test fun oneMissedDayBetweenTwoLearningDaysIsForgivenAndNotCounted() {
        val s = eval(97, 98, 100) // 99 missed
        assertEquals(3, s.days)
        assertEquals(1, s.pauseDays)
        assertEquals(StreakPolicy.State.COUNTED_TODAY, s.state)
    }

    @Test fun yesterdayMissedWithTodayOpenIsAForgivenPauseButTodayMustCount() {
        val s = eval(97, 98) // 99 missed, 100 open
        assertEquals(2, s.days)
        assertEquals(StreakPolicy.State.OPEN_AFTER_PAUSE, s.state)
        assertEquals("2 Tage in Folge · 1 Pausentag verziehen, heute zählt", StreakPolicy.lineDe(s))
    }

    @Test fun twoMissedDaysInARowEndTheStreak() {
        assertEquals(0, eval(96, 97).days) // 98 and 99 missed, today open
        assertEquals(StreakPolicy.State.NONE, eval(96, 97).state)
        // The same run with only one missed day is alive.
        assertEquals(3, eval(96, 97, 98).days)
    }

    @Test fun onlyOneForgivenDayPerWeek() {
        // 100 counted, 99 forgiven, 98 and 97 counted, 96 would be a second forgiven day within 7 days: stop.
        val s = eval(94, 95, 97, 98, 100)
        assertEquals(3, s.days)
        assertEquals(1, s.pauseDays)
    }

    @Test fun twoForgivenDaysSevenDaysApartAreBothAllowed() {
        val s = eval(100, 98, 97, 96, 95, 94, 93, 91) // gaps at 99 and 92
        assertEquals(8, s.days)
        assertEquals(2, s.pauseDays)
    }

    @Test fun gapsSixDaysApartAreNotBothForgiven() {
        val s = eval(100, 98, 97, 96, 95, 94, 92) // gaps at 99 and 93
        assertEquals(6, s.days)
        assertEquals(1, s.pauseDays)
    }

    @Test fun anOldStreakDoesNotSurviveLongInactivity() {
        assertEquals(0, StreakPolicy.evaluate(setOf(10L, 11L, 12L), today).days)
    }

    @Test fun anIsolatedOldDayIsNotAStreak() {
        assertEquals(0, eval(97).days)
    }

    @Test fun rulesTextNamesWhatCountsAndTheGraceDay() {
        val r = StreakPolicy.rulesDe
        assertTrue(r.contains("Aufgabe") && r.contains("einer pro Woche") && r.contains("Zwei Tage"))
    }
}
