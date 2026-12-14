package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.GrammarClozeLoader
import com.example.data.curriculum.GrammarLibraryTopics
import com.example.data.curriculum.GrammarRoundBuilder
import com.example.domain.engine.GrammarPatternCatalog
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** 14 Dec 2026: adjective-ending and capitalisation clozes mined mechanically from bundled real sentences. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class WeaknessClozeBatchTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun batch(name: String) = JSONArray(context.assets.open(name).bufferedReader().use { it.readText() })
        .let { a -> (0 until a.length()).map { a.getJSONObject(it) } }

    private val files = mapOf(
        "c1_cloze_gram_015_adjektivendung.json" to "adjektivendung",
        "c1_cloze_gram_016_grossschreibung.json" to "grossschreibung"
    )

    @Test
    fun everyExerciseHasProvenanceAndANonEmptyAnswer() {
        for ((file, topic) in files) {
            val items = batch(file)
            assertTrue("$file has real items", items.size >= 100)
            assertEquals(items.size, items.map { it.getString("id") }.toSet().size)
            items.forEach {
                val id = it.getString("id")
                assertEquals("topic $id", topic, it.getString("topic"))
                assertTrue("answer $id", it.getString("answer").isNotBlank())
                val options = it.getJSONArray("options").let { a -> (0 until a.length()).map { i -> a.getString(i) } }
                assertTrue("answer in options $id", it.getString("answer") in options)
                assertEquals("dup options $id", options.size, options.toSet().size)
                assertTrue("gap $id", it.getString("sentence_gap").contains("____"))
                assertTrue("url $id", it.getString("source_url").startsWith("https://"))
                assertTrue("source $id", it.getString("source").isNotBlank())
                assertTrue("author $id", it.getString("author").isNotBlank())
                assertTrue("licence $id", it.getString("licence").isNotBlank())
                assertTrue("processing $id", it.getString("processing").contains("no text written"))
            }
        }
    }

    @Test
    fun cataloguePatternsResolveAndHaveALibraryTopic() {
        for (id in files.values) {
            val p = GrammarPatternCatalog.byId(id)
            assertNotNull(id, p)
            assertEquals(p, GrammarPatternCatalog.forClozeItem(id, "x"))
            assertEquals(p, GrammarPatternCatalog.byCardId(p!!.cardId))
            assertNotNull("library topic $id", GrammarLibraryTopics.forPattern(id))
        }
    }

    @Test
    fun loadedItemsReachTheGrammatikFaelligRound() {
        val loaded = GrammarClozeLoader.load(context)
        val byPattern = GrammarRoundBuilder.byPattern(loaded)
        for (id in files.values) {
            assertTrue("$id real sentences", byPattern[id].orEmpty().size >= 100)
            val round = GrammarRoundBuilder.build(loaded, GrammarPatternCatalog.byId(id)!!, 4, seed = 3)
            assertEquals(4, round.size)
            round.forEach { assertEquals(it.answer, it.options[it.answerIndex]) }
        }
    }

    @Test
    fun gapsRebuildTheOriginalSentenceShape() {
        batch("c1_cloze_gram_016_grossschreibung.json").forEach {
            val a = it.getString("answer")
            assertTrue(a[0].isUpperCase())
            val opts = it.getJSONArray("options")
            assertEquals(setOf(a, a.lowercase()), (0 until opts.length()).map { i -> opts.getString(i) }.toSet())
        }
        batch("c1_cloze_gram_015_adjektivendung.json").forEach {
            assertTrue(it.getString("answer") in listOf("e", "en", "er", "em", "es"))
            assertTrue(Regex("[a-zäöüß]+____").containsMatchIn(it.getString("sentence_gap")))
        }
    }
}
