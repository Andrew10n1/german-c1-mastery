package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Experience direction §01 / move 1 (29 Nov 2026): the Heute focus line
 * must never show a synthesised proficiency percentage. The engine builds
 * a zero-attempt weakness summary as
 * "N ungelöste Fehler · Schätzung X % · noch keine bewerteten Belege"
 * (DiagnosticStateModels.toProficiencyProfile); the presentation layer
 * drops the estimate clause and keeps the real evidence.
 *
 * UNRUN — no JDK/SDK in this environment; run on desktop/CI after landing.
 */
class TodayFocusEvidenceTest {

    @Test
    fun `zero-attempt summary loses the estimate segment and keeps the honest note`() {
        assertEquals(
            "Keine offenen Fehler · noch keine bewerteten Belege",
            evidenceSummaryWithoutEstimate(
                "Keine offenen Fehler · Schätzung 45 % · noch keine bewerteten Belege"
            )
        )
    }

    @Test
    fun `zero-attempt summary with open errors keeps the error count`() {
        assertEquals(
            "2 ungelöste Fehler · noch keine bewerteten Belege",
            evidenceSummaryWithoutEstimate(
                "2 ungelöste Fehler · Schätzung 45 % · noch keine bewerteten Belege"
            )
        )
    }

    @Test
    fun `measured accuracy with evaluated items is kept`() {
        assertEquals(
            "2 ungelöste Fehler · Genauigkeit 61 % · 7 gültige Belege",
            evidenceSummaryWithoutEstimate(
                "2 ungelöste Fehler · Genauigkeit 61 % · 7 gültige Belege"
            )
        )
    }

    @Test
    fun `summary without an estimate segment is unchanged`() {
        assertEquals(
            "Keine offenen Fehler",
            evidenceSummaryWithoutEstimate("Keine offenen Fehler")
        )
    }
}
