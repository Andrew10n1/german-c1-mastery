package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Completion screen wording (2 Dec 2026, Instinct): no bare "0 Min", no claims before data. */
class SessionCompletionTextTest {
    @Test fun underOneMinuteIsLabelled() {
        assertEquals("unter 1 Min · 4/4 Schritte · nichts bewertet", sessionCompletionSubtitle(0, 4, 4, 0))
    }

    @Test fun realMinutesAndScoredCount() {
        assertEquals("12 Min · 4/4 Schritte · 6 bewertet", sessionCompletionSubtitle(12, 4, 4, 6))
    }

    @Test fun noClaimsWhileSummaryMissing() {
        assertEquals("Zeit wird berechnet · 3/4 Schritte", sessionCompletionSubtitle(null, 3, 4, null))
    }

    @Test fun reviewRequiresAnActualCompletionOrARecordedScore() {
        assertFalse(hasSessionReviewEvidence(0, null))
        assertFalse(hasSessionReviewEvidence(0, 0))
        assertTrue(hasSessionReviewEvidence(1, null))
        assertTrue(hasSessionReviewEvidence(0, 1))
    }

    @Test fun trajectoryShowsProgressToTheFloor() {
        assertEquals("noch nicht eingestuft · 3/10 Bewertungen", trajectoryPendingLabel(3))
        assertEquals("noch nicht eingestuft · 10/10 Bewertungen", trajectoryPendingLabel(25))
    }
}
