package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

/** Originaltexte reader rules (7 Dec 2026): reading progress, lead paragraph size, measure. */
class ReaderTypographyTest {
    @Test fun progressIsFullWhenEverythingFitsOnScreen() {
        assertEquals(1f, ReaderTypography.progress(0, 5, 5), 0f)
        assertEquals(1f, ReaderTypography.progress(0, 3, 0), 0f)
        assertEquals(1f, ReaderTypography.progress(0, 0, 0), 0f)
    }

    @Test fun progressRunsFromZeroToOneAcrossTheScrollableItems() {
        assertEquals(0f, ReaderTypography.progress(0, 4, 14), 0f)
        assertEquals(0.5f, ReaderTypography.progress(5, 4, 14), 0.0001f)
        assertEquals(1f, ReaderTypography.progress(10, 4, 14), 0f)
    }

    @Test fun progressStaysInsideZeroAndOne() {
        assertEquals(1f, ReaderTypography.progress(99, 4, 14), 0f)
        assertEquals(0f, ReaderTypography.progress(-3, 4, 14), 0f)
    }

    @Test fun percentRoundsAndClamps() {
        assertEquals(0, ReaderTypography.percent(0f))
        assertEquals(42, ReaderTypography.percent(0.419f))
        assertEquals(100, ReaderTypography.percent(1.7f))
        assertEquals(0, ReaderTypography.percent(-1f))
    }

    @Test fun descriptionIsSpokenGerman() {
        assertEquals("42 Prozent gelesen", ReaderTypography.descriptionDe(0.42f))
    }

    @Test fun onlyTheFirstParagraphIsSetAsLead() {
        assertEquals(21, ReaderTypography.paragraphSizeSp(0, 19))
        assertEquals(19, ReaderTypography.paragraphSizeSp(1, 19))
        assertEquals(27, ReaderTypography.leadSizeSp(25))
    }

    @Test fun measureStaysComfortable() {
        assertEquals(true, ReaderTypography.MAX_MEASURE_DP in 520..720)
    }
}
