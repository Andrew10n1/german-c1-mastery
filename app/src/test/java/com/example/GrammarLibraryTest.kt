package com.example

import com.example.data.curriculum.GrammarClozeItem
import com.example.data.curriculum.GrammarLibrary
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.model.C1Pillar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 12 Dec 2026: the short grammar library under a mistake uses only real bank sentences. */
class GrammarLibraryTest {
    private fun item(id: String, gap: String, answer: String) = GrammarClozeItem(
        id = id, pillar = C1Pillar.entries.first(), promptDe = "", sentenceGap = gap, answer = answer,
        options = listOf(answer, "x"), source = "Tatoeba", sourceTitle = null, sourceUrl = "", author = "",
        licence = "", licenceUrl = null, processing = null
    )

    private val items = listOf(
        item("a", "Wenn ich Zeit hätte, ____ ich dich gern besuchen.", "würde"),
        item("b", "Ich ____ gern mitkommen, aber ich muss heute leider arbeiten.", "würde"),
        item("c", "Es ____ schön, wenn wir uns morgen wiedersehen könnten.", "wäre"),
        item("d", "Zu kurz ____.", "wäre")
    )

    @Test
    fun mistakeOpensItsPatternWithRealSentences() {
        val entry = GrammarLibrary.forMistake(MistakeCategory.GRAMMAR, "wird", "würde", items)
        requireNotNull(entry)
        assertEquals("konjunktiv2", entry.pattern.id)
        assertEquals(2, entry.examples.size)
        assertTrue(entry.examples.none { "____" in it.sentence })
        // One example per answer word, too-short sentences left out.
        assertEquals(setOf("würde", "wäre"), entry.examples.map { it.answer }.toSet())
        assertEquals("Tatoeba", entry.examples.first().sourceLabel)
    }

    @Test
    fun mistakesOutsideTheCatalogueGetNoEntry() {
        assertNull(GrammarLibrary.forMistake(MistakeCategory.PRONUNCIATION, "x", "würde", items))
        assertNull(GrammarLibrary.forMistake(MistakeCategory.GRAMMAR, "Haus", "Hause", items))
    }
}
