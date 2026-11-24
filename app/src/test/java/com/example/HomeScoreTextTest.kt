package com.example

import com.example.ui.screens.homeScoreText
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeScoreTextTest {
    @Test fun noEvidenceShowsOffenNotDefaultNumber() {
        assertEquals("Offen", homeScoreText(false, 52))
        assertEquals("Offen", homeScoreText(false, 0))
    }

    @Test fun evidenceShowsPercent() {
        assertEquals("52%", homeScoreText(true, 52))
        assertEquals("0%", homeScoreText(true, 0))
    }
}
