package com.example

import com.example.domain.model.C1Pillar
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Structural integrity of the placement bank (c1_placement_bank.json) and the
 * assessment bank (c1_assessment_bank.json) — master-spec §30 (exercise validation:
 * clear instructions, valid answers, difficulty) and §41 (diagnostic baseline).
 *
 * These banks feed [com.example.domain.engine.PlacementEngine] and the assessment
 * writing pool. Their loaders skip malformed entries silently, so only a test over
 * the raw JSON proves every shipped item is actually usable: a skipped placement
 * item can leave a pillar below the calibration minimum, and a skipped assessment
 * part shrinks the transfer-task pool without anyone noticing.
 *
 * Structural checks only — they do not prove German correctness or C1 difficulty.
 */
class PlacementAssessmentBankIntegrityTest {

    private fun asset(name: String): JSONObject {
        val f = listOf("src/main/assets/$name", "app/src/main/assets/$name").map(::File).first { it.exists() }
        return JSONObject(f.readText())
    }

    private val placement: JSONObject by lazy { asset("c1_placement_bank.json") }
    private val assessment: JSONObject by lazy { asset("c1_assessment_bank.json") }

    @Test fun `every placement item has a valid answer, distinct options and real text`() {
        val items = placement.getJSONArray("placementItems")
        assertTrue("placement bank must not be empty", items.length() > 0)
        val ids = mutableSetOf<String>()
        for (i in 0 until items.length()) {
            val it = items.getJSONObject(i)
            val id = it.getString("id")
            assertTrue("duplicate placement id $id", ids.add(id))
            // Unknown pillar names must fail loudly here, not be skipped by the loader.
            C1Pillar.valueOf(it.getString("pillar"))
            val tier = it.getInt("difficultyTier")
            assertTrue("$id: tier $tier outside 1..4", tier in 1..4)
            val opts = it.getJSONArray("options")
            val options = (0 until opts.length()).map { o -> opts.getString(o) }
            assertTrue("$id: needs at least 2 options", options.size >= 2)
            assertTrue("$id: duplicate options make the answer ambiguous", options.distinct().size == options.size)
            assertTrue("$id: blank option", options.all { o -> o.isNotBlank() })
            assertTrue("$id: correctIndex out of range", it.getInt("correctIndex") in options.indices)
            assertTrue("$id: blank prompt", it.getString("promptDe").isNotBlank())
            assertTrue("$id: blank explanation", it.getString("explanationDe").isNotBlank())
        }
    }

    @Test fun `placement bank can calibrate every pillar`() {
        // PlacementEngine requires >= 2 answers per pillar before it reports
        // calibrated = true; one item per pillar would silently stay uncalibrated.
        val items = placement.getJSONArray("placementItems")
        val byPillar = (0 until items.length()).map { items.getJSONObject(it) }.groupBy { it.getString("pillar") }
        for (pillar in C1Pillar.entries) {
            val list = byPillar[pillar.name].orEmpty()
            assertTrue("${pillar.name}: fewer than 2 items, placement can never calibrate this pillar", list.size >= 2)
            val tiers = list.map { it.getInt("difficultyTier") }.toSet()
            assertTrue("${pillar.name}: items at a single tier $tiers cannot place high and low", tiers.size >= 2)
        }
    }

    @Test fun `assessment tasks are unique and complete`() {
        val tasks = assessment.getJSONArray("assessmentTasks")
        assertTrue("assessment bank must not be empty", tasks.length() > 0)
        val taskIds = mutableSetOf<String>()
        val partIds = mutableSetOf<String>()
        for (i in 0 until tasks.length()) {
            val t = tasks.getJSONObject(i)
            val id = t.getString("taskId")
            assertTrue("duplicate assessment task id $id", taskIds.add(id))
            for (field in listOf("stream", "context", "title", "sourceReading", "sourceListening", "modelResponse")) {
                assertTrue("$id: blank $field", t.getString(field).isNotBlank())
            }
            assertTrue("$id: model response too thin to anchor a rubric", t.getString("modelResponse").length >= 200)
            val parts = t.getJSONArray("parts")
            assertTrue("$id: no parts", parts.length() > 0)
            for (j in 0 until parts.length()) {
                val p = parts.getJSONObject(j)
                val pid = p.getString("partId")
                assertTrue("duplicate part id $pid", partIds.add(pid))
                assertTrue("$pid: unknown kind ${p.getString("kind")}", p.getString("kind") in setOf("WRITING", "SPEAKING"))
            }
        }
    }

    @Test fun `assessment parts carry instructions and rubric criteria`() {
        val tasks = assessment.getJSONArray("assessmentTasks")
        for (i in 0 until tasks.length()) {
            val t = tasks.getJSONObject(i)
            val parts = t.getJSONArray("parts")
            for (j in 0 until parts.length()) {
                val p = parts.getJSONObject(j)
                val pid = p.getString("partId")
                assertTrue("$pid: blank instruction", p.getString("instructionDe").isNotBlank())
                val rubric = p.getJSONArray("rubricDescriptors")
                assertTrue("$pid: fewer than 3 rubric descriptors", rubric.length() >= 3)
                for (k in 0 until rubric.length()) {
                    assertTrue("$pid: blank rubric descriptor", rubric.getString(k).isNotBlank())
                }
                if (p.getString("kind") == "WRITING") {
                    // YearExpansionLoader floors writing minWords at 60; the bank should
                    // state its own C1-length expectation instead of relying on the floor.
                    assertTrue("$pid: writing part needs minWords", p.has("minWords"))
                    assertTrue("$pid: minWords below the C1 floor", p.getInt("minWords") >= 60)
                }
            }
        }
    }

    @Test fun `assessment bank spans the coaching streams`() {
        // The bank is the transfer-task pool; one stream only would narrow it to a
        // single coaching track.
        val tasks = assessment.getJSONArray("assessmentTasks")
        val streams = (0 until tasks.length()).map { tasks.getJSONObject(it).getString("stream") }.toSet()
        assertEquals(setOf("BERUF", "STUDIUM", "ALLTAG_AMT", "DISKUSSION"), streams)
    }
}
