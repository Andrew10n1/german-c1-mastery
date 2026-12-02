package com.example.ui.screens

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull

class HeuteNextStepTest {
    @Test fun resumeComesFirst() {
        val s = heuteNextStep(true, 5, 2, "Lead", 10)
        assertEquals("Mach dort weiter, wo du aufgehört hast.", s?.headline)
    }

    @Test fun dueReviewsBeatMistakes() {
        val s = heuteNextStep(false, 3, 2, "Konjunktiv", 12)
        assertEquals("3 Ausdrücke sind heute fällig.", s?.headline)
        assertEquals("Danach: Konjunktiv · 12 Min", s?.detail)
    }

    @Test fun singularForms() {
        assertEquals("Ein Ausdruck ist heute fällig.", heuteNextStep(false, 1, 0, null, 0)?.headline)
        assertEquals("Ein offener Stolperstein kommt heute dran.", heuteNextStep(false, 0, 1, null, 0)?.headline)
    }

    @Test fun leadOnlyAndNothing() {
        assertEquals("Lead", heuteNextStep(false, 0, 0, "Lead", 0)?.headline)
        assertNull(heuteNextStep(false, 0, 0, null, 0))
        assertNull(heuteNextStep(false, 0, 0, "  ", 5))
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
