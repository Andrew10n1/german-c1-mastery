package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnkiExportTest {
    private fun card(front: String = "Vorhaben", back: String = "plan", example: String = "", credit: String = "", due: Long? = null, tags: List<String> = listOf("Sonare")) =
        AnkiCard(front, back, example, credit, due, tags)

    @Test fun headerNamesSeparatorHtmlAndTagsColumn() {
        val lines = AnkiExport.build(emptyList()).lines()
        assertEquals(listOf("#separator:tab", "#html:false", "#tags column:6"), lines.take(3))
    }

    @Test fun plainRowHasSixTabSeparatedColumnsAndUmlautsSurvive() {
        val row = AnkiExport.row(card(front = "Gemüse", back = "vegetables", example = "Äpfel und Öl", credit = "Tagesschau (https://x.de/ä)", due = 0L))
        val cols = row.split("\t")
        assertEquals(6, cols.size)
        assertEquals("Gemüse", cols[0]); assertEquals("Äpfel und Öl", cols[2])
        assertEquals("1970-01-01", cols[4]); assertEquals("Sonare", cols[5])
    }

    @Test fun quotesTabsAndNewlinesAreQuotedAndQuotesDoubled() {
        assertEquals("\"sie sagte \"\"hallo\"\"\"", AnkiExport.field("sie sagte \"hallo\""))
        assertEquals("\"a\tb\"", AnkiExport.field("a\tb"))
        assertEquals("\"zeile1\nzeile2\"", AnkiExport.field("zeile1\r\nzeile2"))
        assertEquals("\"zeile1\nzeile2\"", AnkiExport.field("zeile1\rzeile2"))
        assertEquals("einfach", AnkiExport.field("einfach"))
    }

    @Test fun emptyFieldsStayAsEmptyColumns() {
        val row = AnkiExport.row(card(back = "", example = "", credit = "", due = null, tags = emptyList()))
        assertEquals("Vorhaben\t\t\t\t\t", row)
        assertEquals(6, row.split("\t").size)
    }

    @Test fun multiLineBackStaysOneRecordWhenQuoted() {
        val text = AnkiExport.build(listOf(card(back = "plan\nintention")))
        assertTrue(text.contains("\"plan\nintention\""))
        assertEquals(5, text.trimEnd('\n').lines().size)
    }

    @Test fun tagsAreSpaceSeparatedWithInnerSpacesAndDuplicatesCleaned() {
        val row = AnkiExport.row(card(tags = listOf("Sonare", "gehobene Sprache", "", "Sonare", " modellgeschaetzt ")))
        assertEquals("Sonare gehobene_Sprache modellgeschaetzt", row.split("\t").last())
    }

    @Test fun blankFrontIsSkippedAndCounted() {
        val cards = listOf(card(), card(front = "  "), card(front = "Bescheid"))
        assertEquals(2, AnkiExport.exportable(cards).size)
        assertEquals(2, AnkiExport.build(cards).lines().count { it.isNotEmpty() && !it.startsWith("#") })
    }

    @Test fun summaryAndFileName() {
        assertEquals("1 Karte exportiert", AnkiExport.summaryDe(1))
        assertEquals("0 Karten exportiert", AnkiExport.summaryDe(0))
        assertEquals("12 Karten exportiert", AnkiExport.summaryDe(12))
        val name = AnkiExport.fileName(1_796_800_000_000L)
        assertTrue(name.matches(Regex("sonare-wortschatz-\\d{4}-\\d{2}-\\d{2}\\.tsv")))
    }
}
