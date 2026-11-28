package com.example

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Curated SYNONYM/ANTONYM source must stay structurally valid and honest. */
class SynonymAntonymBankIntegrityTest {
    private val root: JSONObject by lazy {
        val path = listOf("src/main/assets/c1_synonym_antonym_bank.json", "app/src/main/assets/c1_synonym_antonym_bank.json")
            .first { File(it).exists() }
        JSONObject(File(path).readText())
    }

    @Test
    fun bankIsCompleteAndHonest() {
        val entries = root.getJSONArray("entries")
        assertTrue("expected at least 25 curated pairs", entries.length() >= 25)
        assertEquals(entries.length(), root.getInt("entryCount"))
        assertTrue(root.getString("reviewStatus").contains("review-pending"))
        val ids = mutableSetOf<String>()
        for (i in 0 until entries.length()) {
            val e = entries.getJSONObject(i)
            val id = e.getString("id")
            assertTrue("duplicate id $id", ids.add(id))
            assertTrue(e.getString("headword").isNotBlank())
            assertTrue(e.getString("partner").isNotBlank())
            assertTrue(e.getString("exampleDe").isNotBlank())
            assertTrue(e.getString("register").isNotBlank())
            assertTrue(e.getString("source").isNotBlank())
            assertTrue("bad relation on $id", e.getString("relation") in setOf("SYNONYM", "ANTONYM"))
            val example = e.getString("exampleDe").lowercase()
            assertTrue("$id: headword not in example", example.contains(e.getString("headword").lowercase()))
            assertTrue("$id: partner not in example", example.contains(e.getString("partner").lowercase()))
        }
        val synonyms = (0 until entries.length()).count { entries.getJSONObject(it).getString("relation") == "SYNONYM" }
        val antonyms = entries.length() - synonyms
        assertTrue("need both relations", synonyms > 0 && antonyms > 0)
    }
}
