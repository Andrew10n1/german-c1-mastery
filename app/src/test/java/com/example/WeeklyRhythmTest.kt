package com.example

import com.example.domain.engine.WeeklyRhythm
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Weekly training rhythm: the week cycles through skill emphases (reading +
 * vocab, listening, speaking, professional German, writing + grammar,
 * immersion, review) instead of training everything every day.
 */
class WeeklyRhythmTest {

    @Test
    fun `epoch day zero maps to thursday`() {
        // 1970-01-01 was a Thursday; index 3 with Monday = 0.
        assertEquals(3, WeeklyRhythm.weekdayIndex(0L))
    }

    @Test
    fun `known dates map to the right weekday`() {
        // 2026-11-21 is a Saturday, 2026-11-23 a Monday, 2026-11-29 a Sunday.
        assertEquals(5, WeeklyRhythm.weekdayIndex(20778L))
        assertEquals(0, WeeklyRhythm.weekdayIndex(20780L))
        assertEquals(6, WeeklyRhythm.weekdayIndex(20786L))
    }

    @Test
    fun `every weekday has a labelled non-empty focus`() {
        val seen = mutableSetOf<String>()
        for (mondayEpochDay in 20780L..20786L) {
            val focus = WeeklyRhythm.focusSkillsForEpochDay(mondayEpochDay)
            assertTrue("Empty focus for epoch day $mondayEpochDay", focus.isNotEmpty())
            val label = WeeklyRhythm.focusLabelDe(mondayEpochDay)
            assertTrue("Blank label for epoch day $mondayEpochDay", label.isNotBlank())
            seen.add(label)
        }
        assertEquals("Each weekday needs its own rhythm label", 7, seen.size)
    }

    @Test
    fun `weekly cycle covers production comprehension and review`() {
        val week = (20780L..20786L).flatMap { WeeklyRhythm.focusSkillsForEpochDay(it) }.toSet()
        assertTrue(C1SkillDomain.SPEAKING in week)
        assertTrue(C1SkillDomain.LISTENING in week)
        assertTrue(C1SkillDomain.READING in week)
        assertTrue(C1SkillDomain.WRITING in week)
        assertTrue(C1SkillDomain.VOCABULARY in week)
        assertTrue(C1SkillDomain.RETENTION in week)
    }

    @Test
    fun `monday is reading and vocabulary, friday is writing and grammar`() {
        assertEquals(
            setOf(C1SkillDomain.READING, C1SkillDomain.VOCABULARY),
            WeeklyRhythm.focusSkillsForEpochDay(20780L)
        )
        assertEquals(
            setOf(C1SkillDomain.WRITING, C1SkillDomain.GRAMMAR),
            WeeklyRhythm.focusSkillsForEpochDay(20784L)
        )
    }
}
