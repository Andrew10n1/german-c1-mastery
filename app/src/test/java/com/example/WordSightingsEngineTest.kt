package com.example

import com.example.domain.wordsightings.FeedItem
import com.example.domain.wordsightings.SavedWord
import com.example.domain.wordsightings.WordSightingsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lane H (new features), 2 Dec 2026 (Instinct): Wort-Sichtungen engine tests.
 */
class WordSightingsEngineTest {

    private fun item(
        id: String,
        source: String = "ZEIT",
        text: String,
        published: Long = 1_000L,
        title: String = "Artikel $id",
    ) = FeedItem(id, source, title, text, published)

    @Test
    fun `whole word matches, compound does not`() {
        val word = SavedWord("Wert")
        val hit = WordSightingsEngine.sentencesContaining(
            word,
            item("1", text = "Der Wert steigt. Das Wertpapier fällt."),
        )
        assertEquals(1, hit.size)
        assertTrue(hit.single().first.startsWith("Der Wert"))
    }

    @Test
    fun `matching is case insensitive for sentence-initial lowercase forms`() {
        val word = SavedWord("nachhaltig")
        val hit = WordSightingsEngine.sentencesContaining(
            word,
            item("1", text = "Nachhaltig wirtschaften lohnt sich."),
        )
        assertEquals(1, hit.size)
    }

    @Test
    fun `sentence splitting keeps German abbreviations readable`() {
        val sentences = WordSightingsEngine.splitSentences(
            "Die Regierung plant Reformen. Sie betreffen viele Bereiche! Was kommt als Nächstes?"
        )
        assertEquals(3, sentences.size)
    }

    @Test
    fun `sentence splitter falls back to whole text when unsegmented`() {
        val text = "keine satzzeichen hier überhaupt"
        assertEquals(listOf(text), WordSightingsEngine.splitSentences(text))
    }

    @Test
    fun `per-word limit keeps newest sightings`() {
        val word = SavedWord("Reform")
        val feed = (1..5).map { i ->
            item("$i", text = "Die Reform kommt.", published = i * 1_000L)
        }
        val sightings = WordSightingsEngine.findSightings(listOf(word), feed, perWordLimit = 2)
        val list = sightings.getValue("Reform")
        assertEquals(2, list.size)
        assertEquals(listOf(5_000L, 4_000L), list.map { it.publishedEpochSec })
    }

    @Test
    fun `source diversity is preferred after the newest pick`() {
        val word = SavedWord("Miete")
        val feed = listOf(
            item("a", source = "ZEIT", text = "Die Miete steigt.", published = 3_000L),
            item("b", source = "ZEIT", text = "Die Miete bleibt ein Thema.", published = 2_000L),
            item("c", source = "DW", text = "Die Miete sinkt kaum.", published = 1_000L),
        )
        val list = WordSightingsEngine.findSightings(listOf(word), feed, perWordLimit = 2).getValue("Miete")
        assertEquals(2, list.size)
        assertEquals("ZEIT", list[0].source)
        assertEquals("DW", list[1].source)
    }

    @Test
    fun `multiple forms of one lemma all match`() {
        val word = SavedWord("gehen", forms = listOf("geht", "ging", "gegangen"))
        val feed = listOf(item("1", text = "Er ging nach Hause. Sie geht morgen."))
        val list = WordSightingsEngine.findSightings(listOf(word), feed, perWordLimit = 5).getValue("gehen")
        assertEquals(2, list.size)
        assertEquals(setOf("ging", "geht"), list.map { it.matchedForm }.toSet())
    }

    @Test
    fun `blank items and unknown words produce no sightings`() {
        val words = listOf(SavedWord("Reform"), SavedWord("Unbekannt"))
        val feed = listOf(item("1", text = "   "), item("2", text = "Die Reform kommt."))
        val sightings = WordSightingsEngine.findSightings(words, feed)
        assertEquals(setOf("Reform"), sightings.keys)
    }

    @Test
    fun `latestAcrossWords is newest-first and capped`() {
        val words = listOf(SavedWord("Reform"), SavedWord("Miete"))
        val feed = listOf(
            item("1", text = "Die Reform kommt. Die Miete steigt.", published = 2_000L),
            item("2", text = "Noch eine Reform.", published = 1_000L),
        )
        val latest = WordSightingsEngine.latestAcrossWords(words, feed, totalLimit = 2)
        assertEquals(2, latest.size)
        assertTrue(latest[0].publishedEpochSec >= latest[1].publishedEpochSec)
    }

    @Test
    fun `conjugated separable verb matches its bare stem form`() {
        val word = SavedWord("aufhören")
        val hit = WordSightingsEngine.sentencesContaining(
            word,
            item("1", text = "Er hört jetzt mit dem Rauchen auf."),
        )
        assertEquals(1, hit.size)
        assertEquals("hört", hit.single().second)
    }

    @Test
    fun `separable participle matches as one word`() {
        val word = SavedWord("aufhören")
        val hit = WordSightingsEngine.sentencesContaining(
            word,
            item("1", text = "Sie hat endgültig aufgehört."),
        )
        assertEquals(1, hit.size)
        assertEquals("aufgehört", hit.single().second)
    }

    @Test
    fun `umlaut plural of a saved noun matches`() {
        val word = SavedWord("Haus")
        val hit = WordSightingsEngine.sentencesContaining(
            word,
            item("1", text = "Die Häuser sind teurer geworden."),
        )
        assertEquals(1, hit.size)
        assertEquals("Häuser", hit.single().second)
    }

    @Test
    fun `declined adjective matches`() {
        val word = SavedWord("nachhaltig")
        val hit = WordSightingsEngine.sentencesContaining(
            word,
            item("1", text = "Wir brauchen nachhaltige Lösungen."),
        )
        assertEquals(1, hit.size)
    }

    @Test
    fun `stem matching stays on word boundaries`() {
        val word = SavedWord("Miete")
        val hit = WordSightingsEngine.sentencesContaining(
            word,
            item("1", text = "Der Vermieter kündigt."),
        )
        assertEquals(0, hit.size)
    }

    @Test
    fun `source url propagates to the sighting`() {
        val word = SavedWord("Reform")
        val feedItem = item("1", text = "Die Reform kommt.").copy(url = "https://example.com/a1")
        val list = WordSightingsEngine.findSightings(listOf(word), listOf(feedItem)).getValue("Reform")
        assertEquals("https://example.com/a1", list.single().sourceUrl)
    }
}
