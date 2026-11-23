package com.example

import com.example.domain.vocabulary.ReadingHighlights
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Inline reading highlighting (checklist #11): span computation for the
 * key-term markers inside the reading passage. Pure JVM; the interaction and
 * render proof comes from the pilot walk (pilot_reading_text tag + shot).
 */
class ReadingHighlightsTest {

    private val bundle: JSONObject by lazy {
        val f = listOf("src/main/assets/c1_repo_bundle.json", "app/src/main/assets/c1_repo_bundle.json").map(::File).first { it.exists() }
        JSONObject(f.readText())
    }

    private val pilotReading: String by lazy {
        val units = bundle.getJSONArray("curriculumUnits")
        (0 until units.length()).map(units::getJSONObject).first { it.getString("id") == "s4-argument" }
            .getJSONObject("content").getString("reading")
    }

    private val pilotGlossWords: List<String> by lazy {
        val units = bundle.getJSONArray("curriculumUnits")
        val glosses = (0 until units.length()).map(units::getJSONObject).first { it.getString("id") == "s4-argument" }
            .getJSONObject("content").getJSONArray("readingGlosses")
        (0 until glosses.length()).map { glosses.getJSONObject(it).getString("word") }
    }

    @Test fun everyPilotGlossWordIsHighlightedInThePilotPassage() {
        val spans = ReadingHighlights.spans(pilotReading, pilotGlossWords)
        assertTrue("pilot passage has glosses", pilotGlossWords.isNotEmpty())
        for (word in pilotGlossWords) {
            val own = spans.filter { it.term == word }
            assertTrue("gloss word '$word' must occur highlighted in the passage", own.isNotEmpty())
            for (span in own) {
                assertEquals(word, pilotReading.substring(span.start, span.endExclusive))
            }
        }
    }

    @Test fun spansAreWholeTokensNeverSubstrings() {
        val text = "Wer eine Seite überhören will, hört nicht zu; das Überhören schadet."
        val spans = ReadingHighlights.spans(text, listOf("hören"))
        assertTrue("hören must not match inside überhören/Überhören", spans.isEmpty())
        // Case-insensitive: both the lowercase verb and the capitalized noun form match.
        val exact = ReadingHighlights.spans(text, listOf("überhören"))
        assertEquals(2, exact.size)
        assertEquals("überhören", text.substring(exact[0].start, exact[0].endExclusive))
        assertEquals("Überhören", text.substring(exact[1].start, exact[1].endExclusive))
    }

    @Test fun matchingIsCaseInsensitiveButOffsetsAreExact() {
        val text = "Das Rückgrat trägt. Ein Rückgrat allein genügt nicht."
        val spans = ReadingHighlights.spans(text, listOf("rückgrat"))
        assertEquals(2, spans.size)
        spans.forEach { assertEquals("Rückgrat", text.substring(it.start, it.endExclusive)) }
        assertTrue(spans[0].start < spans[1].start)
    }

    @Test fun multiWordTermsMatchConsecutiveTokens() {
        val text = "Ein bedingtes Urteil bleibt gültig; bedingtes allein ist nichts."
        val spans = ReadingHighlights.spans(text, listOf("bedingtes Urteil"))
        assertEquals(1, spans.size)
        assertEquals("bedingtes Urteil", text.substring(spans[0].start, spans[0].endExclusive))
    }

    @Test fun emptyInputsYieldNoSpans() {
        assertTrue(ReadingHighlights.spans("", listOf("Wort")).isEmpty())
        assertTrue(ReadingHighlights.spans("Ein Text.", emptyList()).isEmpty())
        assertTrue(ReadingHighlights.spans("Ein Text.", listOf("Unbekannt")).isEmpty())
    }

    @Test fun termIndexFindsExactTermCaseInsensitively() {
        val terms = listOf("Geltungsbedingung", "überhören")
        assertEquals(0, ReadingHighlights.termIndex("geltungsbedingung", terms))
        assertEquals(1, ReadingHighlights.termIndex("Überhören", terms))
        assertEquals(-1, ReadingHighlights.termIndex("überhört", terms))
        assertEquals(-1, ReadingHighlights.termIndex("", terms))
    }
}
