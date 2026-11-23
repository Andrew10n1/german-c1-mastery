package com.example

import com.example.data.curriculum.C1VisualModulesData
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Structural integrity of the unit lesson chain (deck, check, reading questions, listening).
 * This does NOT prove semantic alignment; that was reviewed by reading the examples
 * (see docs/CONTENT_MAP.md). It stops silent breakage and keeps known media gaps explicit.
 */
class UnitSessionContentIntegrityTest {
    private val bundle: JSONObject by lazy {
        val f = listOf("src/main/assets/c1_repo_bundle.json", "app/src/main/assets/c1_repo_bundle.json").map(::File).first { it.exists() }
        // org.json on the JVM unit-test classpath is the stub unless testOptions returnDefaultValues; use a text fallback.
        JSONObject(f.readText())
    }

    @Test fun everyUnitHasADeckWithAValidCheck() {
        val units = bundle.getJSONArray("curriculumUnits")
        val decks = bundle.getJSONObject("visualLessonDecks")
        assertEquals(36, units.length())
        for (i in 0 until units.length()) {
            val id = units.getJSONObject(i).getString("id")
            val d = decks.getJSONObject(id)
            val mc = d.getJSONObject("microCheck")
            val n = mc.getJSONArray("options").length()
            assertTrue("$id: check needs 2+ options", n >= 2)
            assertTrue("$id: correctIndex in range", mc.getInt("correctIndex") in 0 until n)
            assertTrue("$id: explanation", mc.getString("explanation").isNotBlank())
            val cp = d.getJSONObject("clausePuzzle")
            assertEquals("$id: puzzle tiles match target", cp.getJSONArray("tiles").length(), cp.getJSONArray("targetOrder").length())
        }
    }

    @Test fun readingQuestionsHaveValidAnswersAndExplanations() {
        val units = bundle.getJSONArray("curriculumUnits")
        for (i in 0 until units.length()) {
            val u = units.getJSONObject(i)
            val qs = u.getJSONObject("content").getJSONArray("readingQuestions")
            assertTrue("${u.getString("id")}: has reading questions", qs.length() > 0)
            for (j in 0 until qs.length()) {
                val q = qs.getJSONObject(j)
                assertTrue(q.getInt("correctIndex") in 0 until q.getJSONArray("options").length())
                assertTrue(q.getString("explanation").isNotBlank())
            }
        }
    }

    /** Known gaps stay visible: if curation changes, this test must be updated on purpose. */
    @Test fun knownListeningGapsAreExplicit() {
        val eps = bundle.getJSONArray("lessonListeningEpisodes")
        val ids = (0 until eps.length()).map { eps.getJSONObject(it).getString("unitId") }.toSet()
        val units = bundle.getJSONArray("curriculumUnits")
        val missing = (0 until units.length()).map { units.getJSONObject(it).getString("id") }.filter { it !in ids }
        // WS02 overhaul (23 Nov 2026): s2-data was replaced by s2-psy-attention and all eight
        // c1x units received real listening episodes, so listening parity is now complete.
        assertTrue(missing.isEmpty())
    }

    @Test fun causalSlideChecksTheCausalTransformation() {
        val slide = C1VisualModulesData.modules.flatMap { it.slides }.first { it.id == "sl_nom_1" }
        assertTrue(slide.formulaBefore.startsWith("weil"))
        val cp = slide.checkpoint!!
        assertTrue("check must ask about the causal 'weil' form taught", cp.prompt.contains("weil"))
        assertTrue(cp.options[cp.correctIndex].startsWith("Infolge"))
    }

    @Test fun clausePuzzleTilesArePreShuffledAndPreserveMultiset() {
        val expectedIds = listOf(
            "s0-profile", "s0-diagnose", "s0-repair", "s0-retrieve",
            "s1-explain", "s1-justify", "s1-uncertainty", "s1-feedback",
            "s2-psy-attention", "s2-register", "s2-summarise", "s2-mediate",
            "s3-negotiate", "s3-disagree", "s3-deescalate", "s3-agree",
            "s4-argument", "s4-challenge", "s4-present", "s4-ethics",
            "s5-nuance", "s5-revise", "s5-spontaneous", "s5-facilitate",
            "s6-general", "s6-specialist", "s6-retention", "s6-checkpoint"
        )
        val decks = bundle.getJSONObject("visualLessonDecks")
        expectedIds.forEach { id ->
            val cp = decks.getJSONObject(id).getJSONObject("clausePuzzle")
            val tilesArr = cp.getJSONArray("tiles")
            val targetArr = cp.getJSONArray("targetOrder")
            val tiles = (0 until tilesArr.length()).map { tilesArr.getString(it) }
            val target = (0 until targetArr.length()).map { targetArr.getString(it) }
            assertTrue("$id: stored tiles must differ from solved targetOrder", tiles != target)
            assertEquals("$id: stored tiles must preserve multiset of targetOrder", target.sorted(), tiles.sorted())
        }
    }
}
