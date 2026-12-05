package com.example

import com.example.data.resource.Fachgebiet
import com.example.data.resource.InterestTopics
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ErrorArchetype
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Integrity gate for the field-tagged text banks (3 Dec 2026, Lane O, Instinct):
 * app/src/main/assets/c1_field_{scenarios,error_feedback,speaking_prompts,personas}.json.
 *
 * Contract with the personalisation spine (PersonalisationProfile.pick): every item is
 * tagged with its Fachgebiet id plus optional InterestTopics names, and every spoken or
 * learner-facing text ships a Standard and an informell variant inline. New banks must not
 * name real companies or persons (Andrew's rule, 3 Dec 2026) — the existing grandfathered
 * files (LiveRoleplayPersona enum, c1_year_scenarios_pack*) are out of scope here.
 */
class PersonalisationBanksTest {

    private fun asset(name: String): JSONObject {
        val f = listOf("src/main/assets/$name", "app/src/main/assets/$name")
            .map(::File).firstOrNull { it.exists() }
        requireNotNull(f) { "asset $name not found" }
        return JSONObject(f.readText())
    }

    // GENERAL = field-neutral everyday personas (lane S batch 001, 4 Dec 2026, Instinct).
    private val fieldIds = Fachgebiet.ALL.map { it.id }.toSet() + "GENERAL"

    private fun tagsOf(item: JSONObject): List<String> =
        item.getJSONArray("tags").let { arr -> (0 until arr.length()).map { arr.getString(it) } }

    private fun assertTagsValid(item: JSONObject, fileLabel: String) {
        val tags = tagsOf(item)
        val id = item.getString("id")
        assertTrue("$fileLabel/$id: at least one tag", tags.isNotEmpty())
        assertTrue(
            "$fileLabel/$id: first tag must be a Fachgebiet id, was ${tags.first()}",
            tags.first() in fieldIds
        )
        tags.forEach { tag ->
            assertTrue(
                "$fileLabel/$id: tag '$tag' is neither a Fachgebiet id nor an InterestTopics name",
                tag in fieldIds || InterestTopics.ALL.contains(tag)
            )
        }
    }

    private fun assertNoRealCompanyOrPerson(item: JSONObject, fileLabel: String) {
        val text = item.toString().lowercase()
        REAL_NAME_BLOCKLIST.forEach { blocked ->
            val hit = Regex("\\b${Regex.escape(blocked)}\\b").containsMatchIn(text)
            assertTrue("$fileLabel/${item.getString("id")}: contains blocked real name '$blocked'", !hit)
        }
    }

    private fun assertBothRegisters(item: JSONObject, pairs: List<Pair<String, String>>, fileLabel: String) {
        pairs.forEach { (standard, informell) ->
            assertTrue(
                "$fileLabel/${item.getString("id")}: '$standard' blank",
                item.getString(standard).isNotBlank()
            )
            assertTrue(
                "$fileLabel/${item.getString("id")}: '$informell' blank",
                item.getString(informell).isNotBlank()
            )
            assertTrue(
                "$fileLabel/${item.getString("id")}: '$standard' and '$informell' must differ",
                item.getString(standard) != item.getString(informell)
            )
        }
    }

    private fun assertArrayCoversFields(arr: JSONArray, fileLabel: String, minPerField: Int) {
        val counts = mutableMapOf<String, Int>()
        (0 until arr.length()).forEach { i -> counts.merge(tagsOf(arr.getJSONObject(i)).first(), 1, Int::plus) }
        // Batch 1 covers the two lead fields; the other four join in batch 2.
        LEAD_FIELDS.forEach { field ->
            assertTrue(
                "$fileLabel: $field has ${counts[field] ?: 0} items, need >= $minPerField",
                (counts[field] ?: 0) >= minPerField
            )
        }
    }

    @Test
    fun scenariosValid() {
        val root = asset("c1_field_scenarios.json")
        val arr = root.getJSONArray("scenarios")
        // Lane L (3 Dec): the pack parser reads a top-level "exercises" array; it mirrors "scenarios".
        val exercises = root.getJSONArray("exercises")
        assertEquals("exercises must mirror scenarios", arr.length(), exercises.length())
        (0 until arr.length()).forEach { i ->
            assertEquals("exercises[$i] id must mirror scenarios[$i]",
                arr.getJSONObject(i).getString("id"), exercises.getJSONObject(i).getString("id"))
        }
        (0 until arr.length()).forEach { i ->
            val item = arr.getJSONObject(i)
            assertTagsValid(item, "scenarios")
            assertNoRealCompanyOrPerson(item, "scenarios")
            assertEquals(item.getString("id"), item.getString("context"), tagsOf(item).first())
            // Lane L (3 Dec): speakingTask/interactionTask ship Standard + informell variants,
            // alongside germanInput/transferTask. Prüfung items keep exam register only.
            assertBothRegisters(item, listOf(
                "germanInput" to "germanInputInformell",
                "transferTask" to "transferTaskInformell",
                "speakingTask" to "speakingTaskInformell",
                "interactionTask" to "interactionTaskInformell"
            ), "scenarios")
        }
        assertArrayCoversFields(arr, "scenarios", MIN_PER_TYPE)
    }

    @Test
    fun errorFeedbackValid() {
        val arr = asset("c1_field_error_feedback.json").getJSONArray("errorFeedback")
        (0 until arr.length()).forEach { i ->
            val item = arr.getJSONObject(i)
            assertTagsValid(item, "error_feedback")
            assertNoRealCompanyOrPerson(item, "error_feedback")
            assertEquals(item.getString("field"), tagsOf(item).first())
            assertBothRegisters(item, listOf("explanationDe" to "explanationDeInformell"), "error_feedback")
            assertTrue(
                "error_feedback/${item.getString("id")}: needs at least 2 C1 alternatives",
                item.getJSONArray("c1AlternativesDe").length() >= 2
            )
            assertTrue(
                "error_feedback/${item.getString("id")}: correctedDe must differ from typicalErrorDe",
                item.getString("correctedDe") != item.getString("typicalErrorDe")
            )
            // Lane A mistake-ledger fields (3 Dec 2026): id doubles as the SRS itemVersion,
            // situationDe/typicalErrorDe/correctedDe map to context/wrongChoice/correctForm.
            assertTrue(
                "error_feedback/${item.getString("id")}: unknown pillarId",
                C1Pillar.entries.any { it.id == item.getString("pillarId") }
            )
            assertTrue(
                "error_feedback/${item.getString("id")}: unknown archetypeId",
                ErrorArchetype.entries.any { it.id == item.getString("archetypeId") }
            )
            assertTrue(
                "error_feedback/${item.getString("id")}: unknown skillDomain",
                C1SkillDomain.entries.any { it.id == item.getString("skillDomain") }
            )
            assertTrue(
                "error_feedback/${item.getString("id")}: contextSnippet blank",
                item.getString("contextSnippet").isNotBlank()
            )
        }
        assertArrayCoversFields(arr, "error_feedback", MIN_PER_TYPE)
    }

    @Test
    fun speakingPromptsValid() {
        val arr = asset("c1_field_speaking_prompts.json").getJSONArray("speakingPrompts")
        (0 until arr.length()).forEach { i ->
            val item = arr.getJSONObject(i)
            assertTagsValid(item, "speaking_prompts")
            assertNoRealCompanyOrPerson(item, "speaking_prompts")
            assertBothRegisters(item, listOf("targetSentence" to "targetSentenceInformell"), "speaking_prompts")
        }
        assertArrayCoversFields(arr, "speaking_prompts", MIN_PER_TYPE)
    }

    @Test
    fun personasValid() {
        val arr = asset("c1_field_personas.json").getJSONArray("personas")
        (0 until arr.length()).forEach { i ->
            val item = arr.getJSONObject(i)
            assertTagsValid(item, "personas")
            assertNoRealCompanyOrPerson(item, "personas")
            assertBothRegisters(item, listOf("systemPromptDe" to "systemPromptDeInformell"), "personas")
            assertTrue(
                "personas/${item.getString("id")}: badgeDe/roleDe required",
                item.getString("badgeDe").isNotBlank() && item.getString("roleDe").isNotBlank()
            )
        }
        assertArrayCoversFields(arr, "personas", 2)
    }

    @Test
    fun idsUniqueAcrossAllBanks() {
        val ids = mutableListOf<String>()
        mapOf(
            "c1_field_scenarios.json" to "scenarios",
            "c1_field_error_feedback.json" to "errorFeedback",
            "c1_field_speaking_prompts.json" to "speakingPrompts",
            "c1_field_personas.json" to "personas"
        ).forEach { (file, key) ->
            val arr = asset(file).getJSONArray(key)
            (0 until arr.length()).forEach { ids += arr.getJSONObject(it).getString("id") }
        }
        assertEquals("duplicate ids across banks", ids.size, ids.toSet().size)
    }

    private companion object {
        val LEAD_FIELDS = listOf("ENGINEERING_AUTOMOTIVE", "FOOTBALL_COACHING")
        const val MIN_PER_TYPE = 2

        // Real companies, clubs and persons are not allowed in the new banks; settings stay
        // generic (a Sindelfingen plant, the fictional SV 1845). Extend on review findings.
        val REAL_NAME_BLOCKLIST = listOf(
            "mercedes", "porsche", "bosch", "bmw", "volkswagen", "audi", "opel",
            "bvb", "dortmund", "bayern", "schalke", "bundesliga",
            "siemens", "sap se", "zeiss", "continental ag"
        )
    }
}
