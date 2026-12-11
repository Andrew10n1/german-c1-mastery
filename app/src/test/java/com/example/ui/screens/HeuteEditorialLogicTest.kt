package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure logic behind the editorial Heute / Fortschritt / Welcome slice (7 Dec 2026): goal-ring fraction,
 * week-strip mapping, streak gold, mastery wording, rhythm bars. No Compose, no java.time.
 *
 * Calendar anchors: epoch day 0 (1 Jan 1970) was a Thursday, so epoch day 4 is a Monday (5 Jan 1970).
 */
class HeuteEditorialLogicTest {

    // --- goal ring ------------------------------------------------------------------------

    @Test fun goalFractionIsProportionalAndClamped() {
        assertEquals(0f, heuteGoalFraction(0, 20), 0f)
        assertEquals(0.5f, heuteGoalFraction(10, 20), 0.0001f)
        assertEquals(1f, heuteGoalFraction(20, 20), 0f)
        assertEquals(1f, heuteGoalFraction(45, 20), 0f)
    }

    @Test fun goalFractionNeverInventsProgress() {
        assertEquals(0f, heuteGoalFraction(10, 0), 0f)
        assertEquals(0f, heuteGoalFraction(10, -5), 0f)
        assertEquals(0f, heuteGoalFraction(-3, 20), 0f)
    }

    @Test fun goalReachedOnlyWithAGoalAndEnoughMinutes() {
        assertTrue(heuteGoalReached(20, 20))
        assertTrue(heuteGoalReached(31, 20))
        assertFalse(heuteGoalReached(19, 20))
        assertFalse(heuteGoalReached(5, 0))
    }

    @Test fun goalHapticFiresOncePerDay() {
        val today = 20400L
        assertTrue(heuteGoalHapticDue(null, today))
        assertTrue(heuteGoalHapticDue(today - 1, today))
        assertFalse(heuteGoalHapticDue(today, today))
        assertTrue(heuteGoalHapticDue(today, today + 1))
    }

    @Test fun ringDescriptionIsPluralCorrectGerman() {
        assertEquals("Tagesziel: 1 von 20 Minuten", heuteGoalRingDescription(1, 20))
        assertEquals("Tagesziel: 10 von 20 Minuten", heuteGoalRingDescription(10, 20))
        assertEquals("Tagesziel: 20 Minuten, voll", heuteGoalRingDescription(20, 20))
        assertEquals("Tagesziel: 1 Minute, voll", heuteGoalRingDescription(1, 1))
        assertEquals("Heute 1 Minute gelernt", heuteGoalRingDescription(1, 0))
        assertEquals("Noch kein Tagesziel", heuteGoalRingDescription(0, 0))
    }

    @Test fun captionStatesTheGoalBeforeAnyMinutesAndNeverInventsOne() {
        assertEquals("Tagesziel: 20 Min", heuteGoalCaption(0, 20))
        assertEquals("Heute 12 von 20 Min", heuteGoalCaption(12, 20))
        assertEquals("Heute 12 Min", heuteGoalCaption(12, 0))
        assertEquals(null, heuteGoalCaption(0, 0))
    }

    // --- epoch days -----------------------------------------------------------------------

    @Test fun mondayIndexAnchors() {
        assertEquals(3, mondayIndex(0))   // Thursday 1 Jan 1970
        assertEquals(0, mondayIndex(4))   // Monday 5 Jan 1970
        assertEquals(6, mondayIndex(10))  // Sunday 11 Jan 1970
        assertEquals(2, mondayIndex(-1))  // Wednesday 31 Dec 1969
        assertEquals("Mo", weekdayShort(4))
        assertEquals("So", weekdayShort(10))
    }

    @Test fun localEpochDayFollowsTheZoneOffset() {
        val noonUtc = 12L * 3_600_000L
        assertEquals(0L, localEpochDay(noonUtc, 0))
        // 23:30 UTC on day 0 is already day 1 in Berlin winter time (UTC+1).
        val lateUtc = 23L * 3_600_000L + 30L * 60_000L
        assertEquals(0L, localEpochDay(lateUtc, 0))
        assertEquals(1L, localEpochDay(lateUtc, 3_600_000))
        // 00:30 UTC on day 1 is still day 0 in New York (UTC-5).
        assertEquals(0L, localEpochDay(DAY_MILLIS + 30L * 60_000L, -5 * 3_600_000))
    }

    @Test fun calendarWeekRunsMondayToSunday() {
        assertEquals((4L..10L).toList(), calendarWeekEpochDays(8)) // Friday 9 Jan
        assertEquals((4L..10L).toList(), calendarWeekEpochDays(4)) // Monday
        assertEquals((4L..10L).toList(), calendarWeekEpochDays(10)) // Sunday
        assertEquals((2L..8L).toList(), rollingWeekEpochDays(8))
    }

    // --- week strip -----------------------------------------------------------------------

    private fun states(days: List<HeuteWeekDay>) = days.map { it.state }

    @Test fun streakDaysAreGoldEndingTodayWhenPractisedToday() {
        val today = 8L // Friday
        val week = heuteWeek(calendarWeekEpochDays(today), today, activeEpochDays = setOf(6L, 7L, 8L), streakDays = 3, practisedToday = true)
        assertEquals(
            listOf(
                WeekDayState.MISSED, WeekDayState.MISSED,
                WeekDayState.STREAK, WeekDayState.STREAK, WeekDayState.STREAK,
                WeekDayState.FUTURE, WeekDayState.FUTURE
            ),
            states(week)
        )
        assertEquals(listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So"), week.map { it.label })
        assertEquals(listOf(false, false, false, false, true, false, false), week.map { it.isToday })
    }

    @Test fun streakSurvivesUntilTheDayEndsAndTodayIsPending() {
        val today = 8L // Friday
        val week = heuteWeek(calendarWeekEpochDays(today), today, activeEpochDays = setOf(6L, 7L), streakDays = 2, practisedToday = false)
        // Wednesday (6) and Thursday (7) are the streak; Friday (8) is still open.
        assertEquals(WeekDayState.STREAK, week.first { it.epochDay == 6L }.state)
        assertEquals(WeekDayState.STREAK, week.first { it.epochDay == 7L }.state)
        assertEquals(WeekDayState.PENDING_TODAY, week.first { it.epochDay == 8L }.state)
    }

    @Test fun practisedDaysOutsideTheStreakAreVioletNotGold() {
        val today = 8L
        // Monday (4) was practised, Tuesday and Wednesday were not, today was: streak is 1 day.
        val week = heuteWeek(calendarWeekEpochDays(today), today, setOf(4L, 8L), streakDays = 1, practisedToday = true)
        assertEquals(WeekDayState.ACTIVE, week.first { it.epochDay == 4L }.state)
        assertEquals(WeekDayState.MISSED, week.first { it.epochDay == 5L }.state)
        assertEquals(WeekDayState.STREAK, week.first { it.epochDay == 8L }.state)
    }

    @Test fun noStreakNeverPaintsGold() {
        val today = 8L
        val week = heuteWeek(calendarWeekEpochDays(today), today, setOf(7L, 8L), streakDays = 0, practisedToday = true)
        assertFalse(states(week).contains(WeekDayState.STREAK))
        assertEquals(WeekDayState.ACTIVE, week.first { it.epochDay == 8L }.state)
        assertEquals(WeekDayState.ACTIVE, week.first { it.epochDay == 7L }.state)
    }

    @Test fun futureDaysAreNeverActiveOrStreak() {
        val today = 4L // Monday: the rest of the week is ahead
        val week = heuteWeek(calendarWeekEpochDays(today), today, setOf(4L, 9L), streakDays = 9, practisedToday = true)
        assertEquals(WeekDayState.STREAK, week[0].state)
        assertTrue(week.drop(1).all { it.state == WeekDayState.FUTURE })
    }

    @Test fun weekDescriptionNamesEveryDay() {
        val today = 8L
        val week = heuteWeek(calendarWeekEpochDays(today), today, setOf(7L), streakDays = 1, practisedToday = false)
        val text = heuteWeekDescription(week)
        assertTrue(text, text.startsWith("Diese Woche: Mo offen"))
        assertTrue(text, text.contains("Do gelernt"))
        assertTrue(text, text.contains("Fr heute noch offen"))
        assertTrue(text, text.endsWith("So folgt"))
    }

    // --- fortschritt ----------------------------------------------------------------------

    @Test fun streakNumeralTurnsGoldFromThreeDays() {
        assertFalse(fortschrittStreakIsGold(0))
        assertFalse(fortschrittStreakIsGold(2))
        assertTrue(fortschrittStreakIsGold(3))
        assertTrue(fortschrittStreakIsGold(40))
    }

    @Test fun masteryLabelsComeFromRealEvidence() {
        assertEquals(MasteryLevel.FIRST, masteryLevel(2, 95))
        assertEquals(MasteryLevel.BUILDING, masteryLevel(6, 55))
        assertEquals(MasteryLevel.STABLE, masteryLevel(4, 90))
        assertEquals(MasteryLevel.STABLE, masteryLevel(10, 72))
        assertEquals(MasteryLevel.SECURE, masteryLevel(5, 85))
        assertEquals(MasteryLevel.SECURE, masteryLevel(12, 97))
        assertEquals(listOf(0, 1, 2, 3), MasteryLevel.entries.map { it.pips })
    }

    @Test fun rhythmBarsScaleToTheBusiestDayAndKeepAStubVisible() {
        assertEquals(0f, rhythmBarFraction(0, 8), 0f)
        assertEquals(1f, rhythmBarFraction(8, 8), 0f)
        assertEquals(0.5f, rhythmBarFraction(4, 8), 0.0001f)
        assertEquals(0.12f, rhythmBarFraction(1, 100), 0.0001f)
        assertEquals(0f, rhythmBarFraction(3, 0), 0f)
    }

    // --- welcome --------------------------------------------------------------------------

    @Test fun welcomeGoalOptionsAreTenTwentyThirty() {
        assertEquals(listOf(10, 20, 30), WELCOME_GOAL_OPTIONS)
        assertEquals("Locker", welcomeGoalWord(10))
        assertEquals("Stetig", welcomeGoalWord(20))
        assertEquals("Intensiv", welcomeGoalWord(30))
    }
}
