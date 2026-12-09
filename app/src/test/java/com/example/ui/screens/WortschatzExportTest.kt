package com.example.ui.screens

import com.example.data.local.SavedWordReviewItem
import com.example.data.local.SavedWordSenseEntity
import com.example.domain.engine.AnkiExport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WortschatzExportTest {
    private fun word(provenance: String = "", url: String? = "https://example.org/a", register: String = "gehoben", lemma: String = "Vorhaben") =
        SavedWordSenseEntity("id1", "k", "Vorhabens", lemma, "etwas, das man plant", "plan", "en", register, "", "Das Vorhaben scheitert.", "Beispielzeitung", url, provenance, 1L)

    @Test fun cardKeepsSourceCreditExampleAndFsrsDue() {
        val c = SavedWordReviewItem(word(), 86_400_000L).toAnkiCard()
        assertEquals("Vorhaben", c.front)
        assertEquals("plan\netwas, das man plant", c.back)
        assertEquals("Das Vorhaben scheitert.", c.example)
        assertEquals("Beispielzeitung · https://example.org/a", c.sourceCredit)
        val cols = AnkiExport.row(c).split("\t")
        assertEquals("1970-01-02", cols[4])
        assertEquals("Sonare gehoben", cols[5])
    }

    @Test fun modelMadeEntriesAreLabelledAndUnscheduledCardsHaveNoDue() {
        val c = SavedWordReviewItem(word(provenance = "gemini", url = null), null).toAnkiCard()
        assertEquals("Beispielzeitung · modellgeschätzt", c.sourceCredit)
        assertTrue(c.tags.contains("modellgeschaetzt"))
        assertEquals("", AnkiExport.row(c).split("\t")[4])
    }

    @Test fun lemmaFallsBackToTheTappedWord() {
        assertEquals("Vorhabens", SavedWordReviewItem(word(lemma = ""), null).toAnkiCard().front)
    }
}
