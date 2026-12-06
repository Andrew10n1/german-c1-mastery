package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Owner audit (6 Dec 2026): missions with empty question data must not look complete. */
class MediaMissionLabelTest {
    @Test
    fun `empty probes get the honest discovery-only caption`() {
        assertEquals(
            "Hören ohne Quiz: Für diese Folge liegen noch keine Verständnisfragen vor.",
            emptyProbesMediaLabel(0)
        )
    }

    @Test
    fun `missions with probes get no caption`() {
        assertNull(emptyProbesMediaLabel(1))
        assertNull(emptyProbesMediaLabel(4))
    }
}
