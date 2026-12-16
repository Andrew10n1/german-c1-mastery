package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pure unit tests for the reader body filter (ArticleReader.kt:
 * readerBodyParagraphs). The Quarks extraction leaks a literal
 * "Artikel Kopfzeile:" marker and repeats the article title as a
 * standalone heading; the reader's head block already carries the
 * title, so both are dropped. Real prose stays untouched.
 */
class ReaderBodyFilterTest {

    @Test fun templatePlaceholder_isDropped() {
        val out = readerBodyParagraphs(
            listOf("Artikel Kopfzeile:", "Erwachsene lernen Sprachen anders als Kinder."),
            title = "Sprachen lernen im Erwachsenenalter"
        )
        assertEquals(listOf("Erwachsene lernen Sprachen anders als Kinder."), out)
    }

    @Test fun titleRepeatAsHeading_isDropped() {
        val out = readerBodyParagraphs(
            listOf("Selbstwahrnehmung", "Warum wir uns oft selbst überschätzen", "Ein echter erster Absatz."),
            title = "Warum wir uns oft selbst überschätzen"
        )
        assertEquals(listOf("Selbstwahrnehmung", "Ein echter erster Absatz."), out)
    }

    @Test fun titleInsideRealProse_stays() {
        val prose = "Der Artikel Warum wir uns oft selbst überschätzen zeigt die Forschung gut."
        val out = readerBodyParagraphs(listOf(prose), title = "Warum wir uns oft selbst überschätzen")
        assertEquals(listOf(prose), out)
    }

    @Test fun ordinaryParagraphs_stay() {
        val input = listOf("Einleitung mit genug Wörtern für einen Absatz.", "## Methodik")
        val out = readerBodyParagraphs(input, title = "Ein anderer Titel")
        assertEquals(input, out)
    }
}
