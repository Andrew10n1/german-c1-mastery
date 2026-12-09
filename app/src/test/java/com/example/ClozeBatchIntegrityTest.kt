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

    @Test
    fun umgangsspracheBatchesHaveProvenanceSizeBudgetAndMapToThreePatterns() {
        val files = listOf("c1_cloze_umgangssprache_010_wiktionary.json", "c1_cloze_umgangssprache_011_tatoeba.json")
        val items = files.flatMap { batch(it) }
        assertWellFormed(items)
        assertTrue(items.size >= 800)
        val bytes = (files + "c1_umgangssprache_paare_010.json").sumOf { context.assets.open(it).readBytes().size }
        assertTrue("size budget $bytes", bytes < 1_500_000)
        items.forEach {
            val id = it.getString("id")
            assertTrue("licence $id", it.getString("licence") in setOf("CC BY-SA 4.0", "CC BY 2.0 FR"))
            assertTrue("licence_url $id", it.getString("licence_url").startsWith("https://creativecommons.org/"))
            assertTrue("topic $id", it.getString("topic").startsWith("umgangssprache_"))
        }
        val loaded = GrammarClozeLoader.load(context)
        val byPattern = com.example.data.curriculum.GrammarRoundBuilder.byPattern(loaded)
        listOf("umgangssprache_kontraktion", "umgangssprache_partikel", "umgangssprache_wort").forEach {
            assertTrue("$it yield ${byPattern[it]?.size}", (byPattern[it]?.size ?: 0) >= 4)
        }
        assertEquals(items.size, byPattern.filterKeys { it.startsWith("umgangssprache_") }.values.sumOf { it.size })
    }

    @Test
    fun umgangsspracheWiktionaryItemsNameTheirPage() {
        batch("c1_cloze_umgangssprache_010_wiktionary.json").forEach {
            assertEquals("de.wiktionary.org", it.getString("source"))
            assertTrue(it.getString("source_title").isNotBlank())
        }
    }

    @Test
    fun umgangsspracheTatoebaItemsAreAttributed() {
        batch("c1_cloze_umgangssprache_011_tatoeba.json").forEach {
            assertEquals("CC BY 2.0 FR", it.getString("licence"))
            assertTrue(it.getString("source_url").startsWith("https://tatoeba.org/"))
        }
    }
}
