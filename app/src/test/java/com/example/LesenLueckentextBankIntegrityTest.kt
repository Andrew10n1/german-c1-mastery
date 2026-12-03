package com.example

import com.example.data.curriculum.LesenLueckentextLoader
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * G4 (3 Dec 2026, Instinct, lane K): the Lesen-Teil-1 Lückentext-MC training bank
 * stays structurally valid, honest about being a format simulation, and traceable
 * to the curated reading passages it derives from. Structural checks only; German
 * correctness of individual items is editorial review.
 */
class LesenLueckentextBankIntegrityTest {
    private val root: JSONObject by lazy {
        val path = listOf(
            "src/main/assets/c1_lesen_lueckentext_bank.json",
            "app/src/main/assets/c1_lesen_lueckentext_bank.json"
        ).first { File(it).exists() }
        JSONObject(File(path).readText())
    }

    private val passageIds: Set<String> by lazy {
        val ids = mutableSetOf<String>()
        for (name in listOf(
            "c1_reading_passages.json",
            "c1_reading_passages_expansion.json",
            "c1_reading_passages_long.json"
        )) {
            val path = listOf("src/main/assets/$name", "app/src/main/assets/$name")
                .first { File(it).exists() }
            val fileRoot = JSONObject(File(path).readText())
            val key = fileRoot.keys().next()
            val passages = fileRoot.getJSONArray(key)
            for (i in 0 until passages.length()) ids.add(passages.getJSONObject(i).getString("id"))
        }
        ids
    }

    @Test
    fun bankIsCompleteHonestAndLoadable() {
        assertTrue(root.getString("format").contains("Lückentext"))
        assertTrue("simulation must be labelled", root.getString("noticeDe").contains("Simulation"))
        assertTrue(
            "simulation must not pose as original exam material",
            root.getString("noticeDe").contains("kein Original-Prüfungsmaterial")
        )
        assertTrue(root.getString("reviewStatus").contains("review pending"))

        val items = root.getJSONArray("items")
        assertEquals(items.length(), root.getInt("itemCount"))
        assertTrue("expected at least one item per curated passage", items.length() >= 16)

        val ids = mutableSetOf<String>()
        for (i in 0 until items.length()) {
            val e = items.getJSONObject(i)
            val id = e.getString("id")
            assertTrue("duplicate id $id", ids.add(id))
            assertTrue("$id: passage must exist", e.getString("passageId") in passageIds)
            assertTrue("$id: gap marker missing", e.getString("sentence").contains(LesenLueckentextLoader.GAP_MARKER))
            val options = e.getJSONArray("options")
            assertEquals("$id: needs 4 options", 4, options.length())
            val optionSet = (0 until 4).map { options.getString(it) }.toSet()
            assertEquals("$id: options must be distinct", 4, optionSet.size)
            assertTrue("$id: correctIndex", e.getInt("correctIndex") in 0..3)
            assertTrue("$id: explanation", e.getString("explanationDe").isNotBlank())
            assertTrue("$id: testedFeature", e.getString("testedFeature").isNotBlank())
            // The correct option must be absent from the gapped sentence (no giveaway).
            val correct = options.getString(e.getInt("correctIndex"))
            assertTrue(
                "$id: correct option already visible in sentence",
                !e.getString("sentence").removeRange(
                    e.getString("sentence").indexOf(LesenLueckentextLoader.GAP_MARKER),
                    e.getString("sentence").indexOf(LesenLueckentextLoader.GAP_MARKER) + LesenLueckentextLoader.GAP_MARKER.length
                ).contains(correct)
            )
        }

        // Every curated passage contributes at least one item.
        val covered = (0 until items.length()).map { items.getJSONObject(it).getString("passageId") }.toSet()
        assertEquals("every curated passage should contribute", passageIds, covered)

        // The loader parses the same asset without dropping entries.
        assertEquals(items.length(), LesenLueckentextLoader.parse(root).size)
    }
}
