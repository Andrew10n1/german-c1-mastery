package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.GrammarClozeLoader
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Integrity of the wired human-sourced cloze batches (4 Dec 2026, Instinct): lane G Tatoeba batch
 * 002 and Wikinews batch 003, read from the real assets.
 */
@RunWith(SonareRobolectricTestRunner::class)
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
        // Preserve the original 46 exclusions, plus the separately audited agreement defect.
        assertEquals(2256 - 46 - 1, items.size)
        assertTrue(items.none { it.getString("id") == "wp-244919819-1216" })
        assertTrue(GrammarClozeLoader.load(context).none { it.id == "wp-244919819-1216" })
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

    /** 12 Dec 2026 engine wave 2: real UD sentences for the two pillars that had none (Verb + Adverb, Rhetorik). */
    @Test
    fun verbAdverbAndRhetorikBatchesAreRealAndReachTheirPillars() {
        val adverb = batch("c1_cloze_gram_013_verb_adverb.json")
        val rhetorik = batch("c1_cloze_gram_014_rhetorik_konnektor.json")
        assertTrue(adverb.size >= 100)
        assertTrue(rhetorik.size >= 80)
        assertWellFormed(adverb + rhetorik)
        (adverb + rhetorik).forEach {
            val id = it.getString("id")
            assertEquals("source $id", "Universal Dependencies German-GSD", it.getString("source"))
            assertEquals("licence $id", "CC BY-SA 4.0", it.getString("licence"))
            assertTrue("processing $id", it.getString("processing").contains("no text written"))
        }
        adverb.forEach {
            // The answer is the endingless form; every distractor is the same stem with an ending.
            val answer = it.getString("answer")
            val options = it.getJSONArray("options").let { a -> (0 until a.length()).map { a.getString(it) } }
            assertEquals("VERB_ADVERB", it.getString("pillar"))
            assertTrue(options.all { o -> o.startsWith(answer) && (o == answer || o.length > answer.length) })
        }
        rhetorik.forEach { assertEquals("RHETORIK", it.getString("pillar")) }

        val loaded = GrammarClozeLoader.load(context)
        val ids = (adverb + rhetorik).map { it.getString("id") }.toSet()
        // Ids never collide with the other batches, so no item is dropped by the loader's de-duplication.
        assertEquals(ids, loaded.map { it.id }.filter { it in ids }.toSet())
        val probes = loaded.filter { it.id in ids }.map(GrammarClozeLoader::toQuizItem)
        assertTrue(probes.any { it.pillar == com.example.domain.model.C1Pillar.VERB_ADVERB })
        assertTrue(probes.any { it.pillar == com.example.domain.model.C1Pillar.RHETORIK })
        assertTrue(probes.filter { it.pillar == com.example.domain.model.C1Pillar.VERB_ADVERB }
            .all { it.grammarPatternId == "adverbial_endungslos" })
        val rhetorikPatterns = probes.filter { it.pillar == com.example.domain.model.C1Pillar.RHETORIK }.map { it.grammarPatternId }
        assertTrue("every connector maps to a pattern", rhetorikPatterns.all { it != null })
    }

    /** 12 Dec 2026 (owner lives in Stuttgart): Schwäbisch verstehen, pairs from Wiktionary dialect tables. */
    @Test
    fun schwaebischBankIsSourcedCleanAndExplainsThePair() {
        val items = batch("c1_schwaebisch_010_wiktionary.json")
        assertTrue(items.size >= 300)
        assertEquals(items.size, items.map { it.getString("id") }.toSet().size)
        val excluded = setOf("fotze", "penis", "hure", "schwanz", "sex")
        items.forEach {
            val id = it.getString("id")
            assertEquals("topic $id", GrammarClozeLoader.TOPIC_SCHWAEBISCH, it.getString("topic"))
            assertEquals("de.wiktionary.org", it.getString("source"))
            assertTrue(it.getString("source_url").startsWith("https://de.wiktionary.org/wiki/"))
            assertEquals("CC BY-SA 4.0", it.getString("licence"))
            assertTrue(it.getString("sentence_gap").endsWith("(schwäbisch) = ____"))
            val options = it.getJSONArray("options").let { a -> (0 until a.length()).map { a.getString(it) } }
            assertEquals(4, options.toSet().size)
            assertTrue(it.getString("answer") in options)
            assertTrue("clean $id", options.none { o -> o.lowercase() in excluded })
        }
        val loaded = GrammarClozeLoader.load(context).filter { it.topic == GrammarClozeLoader.TOPIC_SCHWAEBISCH }
        assertEquals(items.size, loaded.size)
        val probe = GrammarClozeLoader.toQuizItem(loaded.first())
        assertTrue(probe.explanationDe.contains("heißt auf Hochdeutsch"))
        assertTrue(probe.sourceResourceTitle!!.startsWith("Mundart-Eintrag: "))
    }
}
