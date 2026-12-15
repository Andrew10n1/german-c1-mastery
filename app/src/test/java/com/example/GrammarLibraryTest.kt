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
    fun sourceContributorAndLicenseSurviveLibraryAndRoundProjection() {
        val original = items.first().copy(author = "credited contributor", licence = "CC BY 2.0 FR",
            sourceUrl = "https://example.org/sentence", licenceUrl = "https://creativecommons.org/licenses/by/2.0/fr/")
        val entry = requireNotNull(GrammarLibrary.forMistake(MistakeCategory.GRAMMAR, "wird", "würde", listOf(original)))
        val example = entry.examples.single()
        val question = com.example.data.curriculum.GrammarRoundBuilder.build(listOf(original), entry.pattern).single()
        assertEquals(original.author, example.author)
        assertEquals(original.licence, example.licence)
        assertEquals(original.sourceUrl, example.sourceUrl)
        assertEquals(original.licenceUrl, example.licenceUrl)
        assertEquals(original.author, question.author)
        assertEquals(original.licence, question.licence)
        assertEquals(original.sourceUrl, question.sourceUrl)
        assertEquals(original.licenceUrl, question.licenceUrl)
    }

    @Test
    fun mistakesOutsideTheCatalogueGetNoEntry() {
        assertNull(GrammarLibrary.forMistake(MistakeCategory.PRONUNCIATION, "x", "würde", items))
        assertNull(GrammarLibrary.forMistake(MistakeCategory.GRAMMAR, "Haus", "Hause", items))
    }
}
