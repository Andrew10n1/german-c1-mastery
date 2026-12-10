package com.example

import com.example.data.curriculum.HoerenPassageLoader
import com.example.data.curriculum.HoerenPracticeLoader
import com.example.data.curriculum.HoerenQuestionType
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Data integrity of the revised Hören-üben pool (7 Dec 2026). Reads the real assets. Mirrors the
 * offline checks of scripts/validate_hoeren_pool.py so a bad edit fails in the unit-test shards too.
 * Structure only: it cannot prove German correctness or that a question is good (see the review report).
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class HoerenPracticeIntegrityTest {
    private val dir = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }
    private val raw = JSONObject(File(dir, HoerenPracticeLoader.FILE).readText())
    private val sets = HoerenPracticeLoader.parse(raw)
    private val transcripts = HoerenPassageLoader.parse(JSONArray(File(dir, HoerenPassageLoader.FILE).readText())).associate { it.id to it.transcriptDe }

    private fun norm(s: String) = s.replace(Regex("\\s+"), " ").lowercase().trim()

    private val allItems get() = sets.flatMap { s -> s.items.map { s to it } }

    @Test fun nothingIsSilentlySkippedByTheLoader() {
        val rawPassages = raw.getJSONArray("passages")
        assertEquals(rawPassages.length(), sets.size)
        var rawItems = 0
        for (i in 0 until rawPassages.length()) rawItems += rawPassages.getJSONObject(i).getJSONArray("items").length()
        assertEquals(rawItems, allItems.size)
        assertEquals(raw.getInt("total_items"), allItems.size)
    }

    @Test fun poolIsLargeAndEveryQuestionIsFlaggedModelDrafted() {
        assertTrue("expected 250+ questions, got ${allItems.size}", allItems.size >= 250)
        allItems.forEach { (s, it) -> assertTrue("${s.passageId}/${it.id} must be modelDrafted", it.modelDrafted) }
        // the raw JSON carries the flag explicitly (the loader default must not be what makes this pass)
        val rawPassages = raw.getJSONArray("passages")
        for (i in 0 until rawPassages.length()) {
            val items = rawPassages.getJSONObject(i).getJSONArray("items")
            for (j in 0 until items.length()) assertTrue(items.getJSONObject(j).optBoolean("modelDrafted", false))
        }
    }

    @Test fun poolLabelsKeepTheModelDraftedNote() {
        sets.forEach {
            assertTrue(it.itemsLabelDe, it.itemsLabelDe.contains("modellgeschätzt"))
            assertTrue(it.itemsLabelDe, it.itemsLabelDe.contains("nicht von Menschen geprüft"))
            assertTrue(it.audioLabelDe, it.audioLabelDe.contains("nicht von Menschen"))
        }
    }

    @Test fun idsAreUniqueAndTypesKnownAndEveryTypeIsCovered() {
        val ids = allItems.map { it.second.id }
        assertTrue(ids.all { it.isNotBlank() })
        assertEquals(ids.size, ids.toSet().size)
        val byType = allItems.groupingBy { it.second.type }.eachCount()
        assertTrue("unknown types: ${byType.keys - HoerenQuestionType.ALL.toSet()}", byType.keys.all { it in HoerenQuestionType.ALL })
        HoerenQuestionType.ALL.forEach { assertTrue("type $it has ${byType[it]} questions", (byType[it] ?: 0) >= 15) }
    }

    @Test fun everyEvidenceIsAVerbatimSegmentOfItsTranscript() {
        allItems.forEach { (s, it) ->
            val tr = transcripts[s.passageId] ?: error("no transcript for ${s.passageId}")
            assertTrue("${it.id}: evidence not in transcript: ${it.evidence}", it.evidence.isNotBlank() && norm(tr).contains(norm(it.evidence)))
        }
    }

    @Test fun everyQuestionHasThreeDistinctOptionsAndOneKeyedAnswer() {
        allItems.forEach { (_, it) ->
            assertEquals(listOf("a", "b", "c"), it.options.keys.toList())
            assertEquals(3, it.options.values.map(::norm).toSet().size)
            assertTrue(it.answer in it.options)
        }
    }

    @Test fun jaNeinNichtImTextUsesTheFixedTriple() {
        val jnn = allItems.filter { it.second.type == HoerenQuestionType.JNN }.map { it.second }
        assertTrue(jnn.size >= 15)
        jnn.forEach {
            assertEquals("Ja, das sagt der Text.", it.options["a"])
            assertEquals("Nein, der Text sagt etwas anderes.", it.options["b"])
            assertEquals("Das kommt im Text nicht vor.", it.options["c"])
            assertTrue(it.questionDe, it.questionDe.startsWith("Stimmt diese Aussage?"))
        }
    }

    @Test fun correctAnswerIsNotBiasedToOneLetter() {
        val n = allItems.size.toDouble()
        val share = allItems.groupingBy { it.second.answer }.eachCount()
        "abc".forEach { l -> val s = (share[l.toString()] ?: 0) / n; assertTrue("letter $l share $s", s in 0.27..0.40) }
    }

    @Test fun correctOptionIsRarelyTheClearlyLongestOne() {
        val mc = allItems.map { it.second }.filter { it.type != HoerenQuestionType.JNN }
        val cue = mc.count {
            val l = it.options.entries.sortedByDescending { e -> e.value.length }
            l[0].key == it.answer && l[0].value.length > 1.25 * l[1].value.length && l[0].value.length - l[1].value.length >= 8
        }
        assertTrue("length cue in $cue of ${mc.size}", cue <= 0.20 * mc.size)
    }

    @Test fun everyPassageHasAudioAndTranscript() {
        sets.forEach {
            assertTrue(it.passageId, File(dir, "${HoerenPassageLoader.AUDIO_DIR}/${it.audioFile}").isFile)
            assertTrue(it.passageId, transcripts.containsKey(it.passageId))
            assertTrue(it.sourceUrl.startsWith("https://") && it.audioSourceUrl.startsWith("https://"))
        }
    }

    @Test fun verdictFileMatchesThePool() {
        val f = listOf("../docs/instinct", "docs/instinct").map { File(it, "2026-12-07-hoeren-uebung-questions-verdicts.json") }.firstOrNull { it.isFile }
        assumeTrue("verdict file not reachable from the test working directory", f != null)
        val items = JSONObject(f!!.readText()).getJSONArray("items")
        var originals = 0
        val finalIds = mutableSetOf<String>()
        for (i in 0 until items.length()) {
            val v = items.getJSONObject(i)
            val verdict = v.getString("verdict")
            if (verdict != "new") originals++
            if (verdict == "drop") assertTrue(v.getString("note").isNotBlank()) else finalIds.add(v.getString("finalId"))
        }
        assertEquals(156, originals)
        assertEquals(allItems.map { it.second.id }.toSet(), finalIds)
    }
}
