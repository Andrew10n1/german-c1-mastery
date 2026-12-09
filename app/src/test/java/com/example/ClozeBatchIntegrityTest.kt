package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.GrammarClozeLoader
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Integrity of the wired human-sourced cloze batches (4 Dec 2026, Instinct): lane G Tatoeba batch
 * 002 and Wikinews batch 003, read from the real assets.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ClozeBatchIntegrityTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun batch(name: String) = JSONArray(context.assets.open(name).bufferedReader().use { it.readText() })
        .let { a -> (0 until a.length()).map { a.getJSONObject(it) } }

    private fun assertWellFormed(items: List<org.json.JSONObject>) {
        assertEquals(items.size, items.map { it.getString("id") }.toSet().size)
        items.forEach { it ->
            val id = it.getString("id")
            assertEquals("prompt $id", GrammarClozeLoader.PROMPT_DE, it.getString("prompt"))
            assertTrue("gap $id", it.getString("sentence_gap").contains("____"))
            val options = it.getJSONArray("options").let { a -> (0 until a.length()).map { a.getString(it) } }
            assertTrue("answer $id", it.getString("answer") in options)
            assertEquals("dup options $id", options.size, options.toSet().size)
            assertTrue("url $id", it.getString("source_url").startsWith("https://"))
            assertTrue("author $id", it.getString("author").isNotBlank())
            assertTrue("licence $id", it.getString("licence").isNotBlank())
        }
    }

    @Test
    fun tatoebaBatch002IsWellFormed() {
        val items = batch("c1_cloze_tatoeba_002.json")
        assertEquals(300, items.size)
        assertWellFormed(items)
        items.forEach { assertEquals("CC BY 2.0 FR", it.getString("licence")) }
    }

    @Test
    fun wikipediaBatchesAreWellFormed() {
        val items = listOf(
            "c1_cloze_wikipedia_004_nomen_verb.json",
            "c1_cloze_wikipedia_005_nominalisierung.json",
            "c1_cloze_wikipedia_006_adjektiv_nomen.json",
            "c1_cloze_wikipedia_007_nomen_verb.json",
            "c1_cloze_wikipedia_008_nominalisierung.json",
            "c1_cloze_wikipedia_009_adjektiv_nomen.json"
        ).flatMap { batch(it) }
        assertEquals(2256, items.size)
        assertWellFormed(items)
        items.forEach {
            assertEquals("CC BY-SA 4.0", it.getString("licence"))
            assertEquals("de.wikipedia.org", it.getString("source"))
            assertTrue("source_title ${it.getString("id")}", it.getString("source_title").isNotBlank())
        }
    }

    @Test
    fun wikinewsBatch003IsWellFormed() {
        val items = batch("c1_cloze_wikinews_003.json")
        assertEquals(25, items.size)
        assertWellFormed(items)
        items.forEach {
            assertTrue(it.getString("licence").contains("CC BY 2.5"))
            assertTrue("source_title ${it.getString("id")}", it.getString("source_title").isNotBlank())
        }
    }

    /** 9 Dec 2026: rule-selected real sentences for Passiv / Präposition + Dativ (UD German-GSD, Tatoeba). */
    @Test
    fun gramBatchesCarryProvenanceAndKnownTopics() {
        val files = mapOf(
            "c1_cloze_gram_010_passiv_vorgang.json" to "passiv_vorgang",
            "c1_cloze_gram_011_passiv_modal.json" to "passiv_modal",
            "c1_cloze_gram_012_praep_dativ.json" to "praep_dativ"
        )
        val all = mutableListOf<org.json.JSONObject>()
        for ((file, topic) in files) {
            val items = batch(file)
            assertTrue("$file has real items", items.size >= 100)
            assertWellFormed(items)
            items.forEach {
                val id = it.getString("id")
                assertEquals("topic $id", topic, it.getString("topic"))
                val src = it.getString("source")
                assertTrue("source $id", src == "Tatoeba" || src == "Universal Dependencies German-GSD")
                if (src == "Tatoeba") {
                    assertEquals("CC BY 2.0 FR", it.getString("licence"))
                    assertEquals("https://tatoeba.org/en/sentences/show/" + id.removePrefix("tat-"), it.getString("source_url"))
                } else {
                    assertEquals("CC BY-SA 4.0", it.getString("licence"))
                    assertTrue("sent id $id", it.getString("source_title").startsWith("Satz-ID "))
                }
                assertTrue("licence_url $id", it.getString("licence_url").startsWith("https://"))
                assertTrue("processing $id", it.getString("processing").contains("no text written"))
            }
            all += items
        }
        assertTrue("asset budget", files.keys.sumOf { context.assets.open(it).use { s -> s.readBytes().size } } < 1_500_000)
    }

    @Test
    fun gramBatchesAreLoadedAndMapToTheNewPatterns() {
        val loaded = GrammarClozeLoader.load(context)
        val byPattern = com.example.data.curriculum.GrammarRoundBuilder.byPattern(loaded)
        listOf("passiv", "passiv_modal", "praep_dativ").forEach { id ->
            val items = byPattern[id].orEmpty()
            assertTrue("$id has real items", items.size >= 100)
            items.forEach {
                assertTrue("source credit ${it.id}", it.source.isNotBlank() && it.author.isNotBlank() && it.licence.isNotBlank() && it.sourceUrl.startsWith("https://"))
            }
        }
    }
}
