package com.example

import com.example.data.curriculum.GrammarClozeItem
import com.example.data.curriculum.GrammarLibraryTopics
import com.example.domain.engine.GrammarPatternCatalog
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.model.C1Pillar
import com.example.domain.model.ErrorArchetype
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 12 Dec 2026: the grammar library covers every catalogued pattern and every mistake kind it can explain. */
class GrammarLibraryTopicsTest {
    private fun item(id: String, gap: String, answer: String, topic: String? = null) = GrammarClozeItem(
        id = id, pillar = C1Pillar.entries.first(), promptDe = "", sentenceGap = gap, answer = answer,
        options = listOf(answer, "x"), source = "Tatoeba", sourceTitle = null, sourceUrl = "", author = "",
        licence = "", licenceUrl = null, processing = null, topic = topic
    )

    @Test
    fun everyCataloguePatternSitsInExactlyOneTopic() {
        GrammarPatternCatalog.all.forEach { p ->
            assertEquals(p.id, 1, GrammarLibraryTopics.all.count { p.id in it.patternIds })
        }
        val known = GrammarPatternCatalog.all.map { it.id }.toSet()
        GrammarLibraryTopics.all.flatMap { it.patternIds }.forEach { assertTrue(it, it in known) }
    }

    @Test
    fun mistakeKindsOpenATopic() {
        (MistakeCategory.entries - MistakeCategory.GRAMMAR - MistakeCategory.PRONUNCIATION).forEach {
            assertNotNull(it.name, GrammarLibraryTopics.forJournalCategory(it))
        }
        ErrorArchetype.entries.forEach { assertNotNull(it.id, GrammarLibraryTopics.forArchetype(it.id)) }
        assertNull(GrammarLibraryTopics.forJournalCategory(MistakeCategory.PRONUNCIATION))
    }

    @Test
    fun aCataloguedWordBeatsTheCategoryDefault() {
        // "weil" marks konnektor_kausal, which lives in Verbstellung; WORD_CHOICE alone would open Verben mit Präposition.
        assertEquals("verbstellung", GrammarLibraryTopics.forJournalMistake(MistakeCategory.WORD_CHOICE, "denn", "weil")?.id)
        assertEquals("verb_praeposition", GrammarLibraryTopics.forJournalMistake(MistakeCategory.WORD_CHOICE, "für", "auf")?.id)
        assertEquals("verbstellung", GrammarLibraryTopics.forJournalMistake(MistakeCategory.WORD_ORDER, "ich habe", "habe ich")?.id)
    }

    @Test
    fun topicsAreLabelledAndLinkOnlyToHttpsPages() {
        assertTrue(GrammarLibraryTopics.EXPLANATION_LABEL.contains("modellgeschätzt"))
        GrammarLibraryTopics.all.forEach { t ->
            if (t.id in setOf("adjektivendungen", "grossschreibung")) {
                assertTrue("${t.id} must not bundle a generated explanation", t.explanationDe.isEmpty())
                assertNotNull(t.id, t.reference)
            } else {
                assertTrue(t.id, t.explanationDe.length in 60..600)
            }
            t.reference?.let { assertTrue(it.url, it.url.startsWith("https://")) }
        }
        assertEquals(GrammarLibraryTopics.all.size, GrammarLibraryTopics.all.map { it.id }.toSet().size)
    }

    @Test
    fun examplesAreRealBankSentencesSpreadOverPatterns() {
        val items = listOf(
            item("k1", "Wir blieben drin, ____ es draußen stark geregnet hat.", "weil"),
            item("k2", "Ich komme gern mit, ____ ich morgen eigentlich arbeiten muss.", "obwohl"),
            item("k3", "Er rief sofort an, ____ er die Nachricht gelesen hatte.", "nachdem"),
            item("k4", "Sie ging nach Hause, ____ sie müde war und nichts mehr essen wollte.", "zumal")
        )
        val entry = GrammarLibraryTopics.entry(GrammarLibraryTopics.byId("verbstellung")!!, items)
        assertEquals(3, entry.examples.size)
        assertEquals(setOf("weil", "obwohl", "nachdem"), entry.examples.map { it.answer }.toSet())
        entry.examples.forEach { assertTrue(it.sentence, !it.sentence.contains("____")) }
        assertTrue(GrammarLibraryTopics.entry(GrammarLibraryTopics.byId("genus_artikel")!!, items).examples.isEmpty())
    }
}
