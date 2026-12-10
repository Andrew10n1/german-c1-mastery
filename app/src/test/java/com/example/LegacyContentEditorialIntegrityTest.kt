package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.C1CurriculumRepository
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Numerical checks are leak regressions, not linguistic or CEFR certification. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class LegacyContentEditorialIntegrityTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun root(name: String) = JSONObject(context.assets.open(name).bufferedReader().use { it.readText() })
    private fun rows(a: JSONArray) = (0 until a.length()).map { a.getJSONObject(it) }
    private fun questions(name: String, field: String) = rows(root(name).getJSONArray(field))
        .flatMap { rows(it.getJSONArray("comprehensionTasks")) }

    private fun assertNoSimpleKeyOrLengthRule(label: String, questions: List<JSONObject>) {
        val keys = IntArray(4)
        val ranks = IntArray(4)
        questions.forEach { q ->
            val options = q.getJSONArray("options")
            assertEquals("$label choice count", 4, options.length())
            val choices = (0..3).map { options.getString(it) }
            assertEquals("$label duplicate choices", 4, choices.toSet().size)
            val answer = q.getInt("correctIndex")
            assertTrue("$label key out of range", answer in 0..3)
            keys[answer]++
            val length = choices[answer].length
            ranks[choices.count { it.length > length }]++
            assertTrue("$label excessive option length ratio",
                choices.maxOf { it.length } <= choices.minOf { it.length } * 1.8)
        }
        assertTrue("$label key imbalance ${keys.toList()}", keys.max() - keys.min() <= 3)
        // Check every rank: moving the cue from longest to second-longest is not a fix.
        assertTrue("$label length-rank cue ${ranks.toList()}", ranks.all { it * 3 <= questions.size })
        assertTrue("$label missing length ranks ${ranks.toList()}", ranks.all { it >= questions.size / 6 })
    }

    @Test fun allReviewedLegacyBanksResistPositionAndLengthShortcuts() {
        assertNoSimpleKeyOrLengthRule("personalized", questions("c1_personalized_library.json", "exercises"))
        assertNoSimpleKeyOrLengthRule("domains", questions("c1_new_domain_scenarios.json", "newExercises"))
        assertNoSimpleKeyOrLengthRule("reading", questions("c1_reading_passages.json", "readingPassages"))
        assertNoSimpleKeyOrLengthRule("scenarios", (1..3).flatMap {
            questions("c1_year_scenarios_pack$it.json", "exercises")
        })
        val missions = rows(root("c1_year_authentic_missions.json").getJSONArray("authenticMissions"))
        assertNoSimpleKeyOrLengthRule("language probes", missions.flatMap {
            rows(it.getJSONArray("comprehensionProbes"))
        })
    }

    @Test fun unitAnswerBalanceDoesNotHideARepeatingFourPositionCycle() {
        val units = rows(root("c1_repo_bundle.json").getJSONArray("curriculumUnits"))
        val signatures = units.take(18).map { unit ->
            rows(unit.getJSONObject("content").getJSONArray("readingQuestions")).map { it.getInt("correctIndex") }
        }
        assertTrue("Repeated unit key sequence: $signatures", signatures.toSet().size >= 8)
        units.forEach { unit ->
            val c = unit.getJSONObject("content")
            val first = c.getJSONArray("readingQuestions").getJSONObject(0)
            assertEquals(first.getJSONArray("options").toString(), c.getJSONArray("options").toString())
            assertEquals(first.getInt("correctIndex"), c.getInt("correctOption"))
        }
    }

    @Test fun everyLibraryScenarioRetainsUsefulAlternativeAndContractionExamples() {
        val scenarios = rows(root("c1_personalized_library.json").getJSONArray("exercises")) +
            rows(root("c1_new_domain_scenarios.json").getJSONArray("newExercises")) +
            (1..3).flatMap { rows(root("c1_year_scenarios_pack$it.json").getJSONArray("exercises")) }
        scenarios.forEach { e ->
            val id = e.getString("id")
            assertTrue("$id needs two model alternatives", e.getJSONArray("acceptableAlternatives").length() >= 2)
            assertTrue("$id needs a contraction example", e.getJSONArray("connectedSpeechReductions").length() > 0)
        }
    }

    @Test fun sixBankReadingsHaveFullLengthAndHonestProvenance() {
        val passages = rows(root("c1_reading_passages.json").getJSONArray("readingPassages"))
        assertEquals(8, passages.size)
        passages.forEach { p ->
            val words = p.getString("text").split(Regex("\\s+")).count { it.isNotBlank() }
            assertTrue("${p.getString("id")} length $words", words in 600..900)
            assertEquals(words, p.getInt("wordCount"))
            assertTrue(p.getString("source").contains("KI-generiert"))
            assertFalse(p.getString("source").contains("Adapted from"))
        }
        val legal = passages.first { it.getString("id") == "rp_legal_02" }
        assertFalse("No invented statutory quotation", legal.toString().contains("§"))
        assertFalse("No fabricated travel/status ruling", legal.toString().contains("Fiktionswirkung"))
        val policy = passages.first { it.getString("id") == "rp_policy_04" }
        val roles = rows(policy.getJSONArray("comprehensionTasks")).map { it.getString("type") }
        assertTrue(roles.containsAll(listOf("RETRIEVAL", "DELAYED_RECALL")))
    }

    @Test fun derivedCaseQuestionsIncludeTheirSetupAndAreNotListeningEvidence() {
        val repo = C1CurriculumRepository(context)
        val quiz = repo.getAllQuizItems().associateBy { it.id }
        val domains = rows(root("c1_new_domain_scenarios.json").getJSONArray("newExercises"))
        domains.forEach { e ->
            val q = requireNotNull(quiz["sc_irt_${e.getString("id")}"])
            assertTrue(q.contextSnippet.contains(e.getString("germanInput")))
            assertTrue(q.isAiGenerated)
            assertEquals("READING", q.assessedSkillId)
        }
        repo.getAuthenticListeningMissions().forEach { mission ->
            mission.comprehensionProbes.forEach { probe ->
                assertTrue(probe.isAiGenerated)
                assertEquals("GRAMMAR", probe.assessedSkillId)
                assertTrue(probe.sourceResourceAccessNote.orEmpty().contains("kein Test"))
            }
        }
    }
}
