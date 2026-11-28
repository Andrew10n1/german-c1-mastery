package com.example

import com.example.domain.engine.ContentGate
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class C1ReadingDifficultyGateTest {
    private val bundle: JSONObject by lazy {
        listOf("src/main/assets/c1_repo_bundle.json", "app/src/main/assets/c1_repo_bundle.json")
            .map(::File).first { it.exists() }.let { JSONObject(it.readText()) }
    }

    @Test
    fun allUnitReadingsPassC1DifficultyGate() {
        val units = bundle.getJSONArray("curriculumUnits")
        val failures = mutableListOf<String>()
        for (i in 0 until units.length()) {
            val u = units.getJSONObject(i)
            val id = u.getString("id")
            val text = u.getJSONObject("content").optString("reading", "")
            val score = ContentGate.scoreC1Reading(text)
            if (score < 45) failures.add("$id (score=$score)")
        }
        assertTrue("Readings below C1 threshold: $failures", failures.isEmpty())
    }

    @Test
    fun allReadingPassagesPassC1DifficultyGate() {
        for (f in listOf("c1_reading_passages.json", "c1_reading_passages_long.json", "c1_reading_passages_expansion.json")) {
            val path = listOf("src/main/assets/$f", "app/src/main/assets/$f").first { File(it).exists() }
            val arr = JSONObject(File(path).readText()).getJSONArray("readingPassages")
            val failures = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val p = arr.getJSONObject(i)
                val score = ContentGate.scoreC1Reading(p.optString("text", ""))
                if (score < 30) failures.add("${p.optString("id")} (score=$score)")
            }
            assertTrue("$f below threshold: $failures", failures.isEmpty())
        }
    }
}
