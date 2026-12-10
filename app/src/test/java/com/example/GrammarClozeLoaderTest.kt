package com.example

import com.example.data.curriculum.GrammarClozeLoader
import com.example.domain.model.C1Pillar
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Parser tests for the human-sourced grammar cloze loader (4 Dec 2026, Instinct). Inline
 * hand-written fixtures, not lane content. Robolectric runner because the loader logs through
 * android.util.Log on its skip paths.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class GrammarClozeLoaderTest {

    private fun tatoeba(id: String, extra: String = "") =
        """{"id":"$id","pillar":"KONJUNKTIV","type":"cloze_mc",""" +
            """"prompt":"Welches Wort stand im Originalsatz?",""" +
            """"sentence_gap":"Es besteht kein Zweifel, dass ich das nicht ____ .",""" +
            """"answer":"könnte","options":["könnte","kann","konnte"],""" +
            """"source":"Tatoeba","source_url":"https://tatoeba.org/en/sentences/show/1",""" +
            """"author":"Naina","licence":"CC BY 2.0 FR",""" +
            """"licence_url":"https://creativecommons.org/licenses/by/2.0/fr/"$extra}"""

    private fun arr(vararg items: String) = JSONArray("[${items.joinToString(",")}]")

    @Test
    fun validItemParsesWithAttribution() {
        val items = GrammarClozeLoader.parse(arr(tatoeba("tat-1")))
        assertEquals(1, items.size)
        val it = items[0]
        assertEquals(C1Pillar.KONJUNKTIV, it.pillar)
        assertEquals(GrammarClozeLoader.PROMPT_DE, it.promptDe)
        assertEquals("könnte", it.answer)
        assertEquals(3, it.options.size)
        assertEquals("Tatoeba", it.source)
        assertEquals("https://tatoeba.org/en/sentences/show/1", it.sourceUrl)
        assertEquals("Naina", it.author)
        assertEquals("CC BY 2.0 FR", it.licence)
        assertNull(it.sourceTitle)
    }

    @Test
    fun wikinewsShapeKeepsSourceTitle() {
        val wn = """{"id":"wn-1","pillar":"NOMINALISIERUNG","type":"cloze_mc",""" +
            """"sentence_gap":"Das Gericht minderte die Strafhöhe ____ der Umstände.",""" +
            """"answer":"aufgrund","options":["zwecks","aufgrund","trotz"],""" +
            """"source":"de.wikinews.org","source_title":"Artikel Titel",""" +
            """"source_url":"https://de.wikinews.org/w/index.php?oldid=1",""" +
            """"author":"Wikinews-Autoren","licence":"CC BY 2.5"}"""
        val it = GrammarClozeLoader.parse(arr(wn))[0]
        assertEquals("Artikel Titel", it.sourceTitle)
        assertEquals(GrammarClozeLoader.PROMPT_DE, it.promptDe)
        assertEquals(C1Pillar.NOMINALISIERUNG, it.pillar)
    }

    @Test
    fun badItemsAreDroppedAndOthersSurvive() {
        val answerOutsideOptions = tatoeba("bad-1").replace("\"könnte\",\"kann\",\"konnte\"", "\"kann\",\"konnte\"")
        val unknownPillar = tatoeba("bad-2", "").replace("KONJUNKTIV", "KEINPILLAR")
        val noGap = tatoeba("bad-3").replace(" ____ ", " .... ")
        val httpUrl = tatoeba("bad-4").replace("https://tatoeba.org", "http://tatoeba.org")
        val items = GrammarClozeLoader.parse(arr(answerOutsideOptions, unknownPillar, noGap, httpUrl, tatoeba("good")))
        assertEquals(listOf("good"), items.map { it.id })
    }

    @Test
    fun duplicateIdKeepsFirst() {
        val a = tatoeba("dup").replace("nicht ____", "erstens ____")
        val b = tatoeba("dup").replace("nicht ____", "zweitens ____")
        val items = GrammarClozeLoader.parse(arr(a, b))
        assertEquals(1, items.size)
        assertTrue(items[0].sentenceGap.contains("erstens"))
    }

    @Test
    fun missingPromptFallsBackToConstant() {
        val noPrompt = tatoeba("noprompt").replace("\"prompt\":\"Welches Wort stand im Originalsatz?\",", "")
        assertEquals(GrammarClozeLoader.PROMPT_DE, GrammarClozeLoader.parse(arr(noPrompt))[0].promptDe)
    }
}
