package com.example.ui.screens

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull

class HeuteNextStepTest {
    @Test fun resumeComesFirst() {
        val s = heuteNextStep(true, 5, 2, 10)
        assertEquals("Mach dort weiter, wo du aufgehört hast.", s?.headline)
    }

    @Test fun dueReviewsBeatMistakes() {
        val s = heuteNextStep(false, 3, 2, 12)
        assertEquals("3 Ausdrücke sind heute fällig.", s?.headline)
        assertEquals("Heute geplant: 12 Min", s?.detail)
    }

    @Test fun singularForms() {
        assertEquals("Ein Ausdruck ist heute fällig.", heuteNextStep(false, 1, 0, 0)?.headline)
        assertEquals("Ein offener Stolperstein kommt heute dran.", heuteNextStep(false, 0, 1, 0)?.headline)
    }

    @Test fun nothingToSayMeansNoBlock() {
        assertNull(heuteNextStep(false, 0, 0, 20))
    }

    @Test fun streakNeverShownAtZero() {
        assertNull(heuteStreakLine(0))
        assertNull(heuteStreakLine(-2))
        assertEquals("1 Tag in Folge", heuteStreakLine(1))
        assertEquals("4 Tage in Folge", heuteStreakLine(4))
    }

    @Test fun minutesLine() {
        assertNull(heuteMinutesLine(0, 30))
        assertEquals("Heute 12 von 30 Min", heuteMinutesLine(12, 30))
        assertEquals("Heute 12 Min", heuteMinutesLine(12, 0))
    }

    @Test fun coachNote() {
        assertNull(heuteCoachNote(null, "x"))
        assertNull(heuteCoachNote("  ", null))
        assertEquals("Fokus: Kasus", heuteCoachNote("Fokus: Kasus", null)?.line)
        assertNotNull(heuteCoachNote("A", "B"))
        assertEquals("A. B", heuteCoachNote("A", "B")?.line)
    }
}
