package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure unit tests for the article section-heading classifier
 * (ArticleReader.kt: isSectionHeading / looksLikeHeading / headingText).
 * No Compose runtime: the classifier is a plain function on the reader file.
 * The reference subhead "Key Dimensions and Methodological Advances" is the
 * positive case from the uploaded design reference.
 */
class ArticleSectionHeadingTest {
    @Test fun markedHeading_isHeading() {
        assertTrue(isSectionHeading("## Methodische Fortschritte"))
    }

    @Test fun referenceSubhead_isHeading() {
        assertTrue(isSectionHeading("Key Dimensions and Methodological Advances"))
    }

    @Test fun shortStandaloneLine_isHeading() {
        assertTrue(isSectionHeading("Das Wichtigste in Kürze"))
    }

    @Test fun sentenceParagraph_isNotHeading() {
        assertFalse(isSectionHeading("Erwachsene lernen Sprachen anders als Kinder."))
    }

    @Test fun longLine_isNotHeading() {
        assertFalse(
            isSectionHeading("Eine Zwischenüberschrift, die deutlich über sechzig Zeichen lang ist und deshalb abgewiesen wird")
        )
    }

    @Test fun singleWord_isNotHeading() {
        // Conservative miss: a one-word line stays prose. A real one-word
        // h2 is still exact via the "## " marker (Tier A).
        assertFalse(isSectionHeading("Fazit"))
    }

    @Test fun questionLine_isNotHeading() {
        assertFalse(isSectionHeading("Was nun?"))
    }

    @Test fun multiLineParagraph_isNotHeading() {
        assertFalse(isSectionHeading("Zeile eins\nZeile zwei"))
    }

    @Test fun headingText_stripsMarker() {
        assertEquals("Methodische Fortschritte", headingText("## Methodische Fortschritte"))
    }
}
