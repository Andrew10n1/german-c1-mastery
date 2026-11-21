package com.example

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import com.example.data.curriculum.C1CurriculumRepository
import com.example.domain.model.C1Pillar
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** Structural checks complement, but cannot replace, editorial and linguistic review. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class C1ContentExpansionIntegrityTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun asset(name: String): JSONObject =
        JSONObject(context.assets.open(name).bufferedReader().use { it.readText() })
    private fun objects(array: JSONArray): List<JSONObject> =
        (0 until array.length()).map { array.getJSONObject(it) }
    private fun strings(array: JSONArray): List<String> =
        (0 until array.length()).map { array.getString(it) }
    private fun assertUnique(label: String, ids: List<String>) {
        assertTrue("Blank $label id", ids.none { it.isBlank() })
        assertEquals("Duplicate $label IDs", ids.size, ids.toSet().size)
    }
    private fun assertChoices(label: String, options: List<String>, answer: Int) {
        assertTrue("No choices in $label", options.size >= 3)
        assertTrue("Invalid answer in $label", answer in options.indices)
        assertTrue("Blank choice in $label", options.none { it.isBlank() })
        assertEquals("Duplicate choices in $label", options.size,
            options.map { it.trim().lowercase(Locale.ROOT) }.toSet().size)
    }

    @Test
    fun sourceIdentifiersAndAnswerKeysAreSoundBeforeDeduplication() {
        val root = asset("c1_repo_bundle.json")
        listOf("curriculumUnits", "conversations", "mediationTasks", "activeVocabulary").forEach { key ->
            assertUnique(key, objects(root.getJSONArray(key)).map { it.getString("id") })
        }
        val diagnostics = listOf("diagnosticTasksFull", "diagnosticTasksGrammarVocab")
            .flatMap { objects(root.getJSONArray(it)) }
        assertUnique("diagnostic", diagnostics.map { it.getString("id") })
        diagnostics.forEach { item ->
            assertChoices(item.getString("id"), strings(item.getJSONArray("multipleChoiceOptions")),
                item.getInt("correctOptionIndex"))
        }
        val units = objects(root.getJSONArray("curriculumUnits"))
        units.forEach { unit ->
            val content = unit.getJSONObject("content")
            assertChoices(unit.getString("id"), strings(content.getJSONArray("options")),
                content.getInt("correctOption"))
            val check = root.getJSONObject("visualLessonDecks")
                .getJSONObject(unit.getString("id")).getJSONObject("microCheck")
            assertChoices("deck ${unit.getString("id")}", strings(check.getJSONArray("options")),
                check.getInt("correctIndex"))
        }
        val files = listOf("c1_personalized_library.json") +
            (1..3).map { "c1_year_scenarios_pack$it.json" }
        val exercises = files.flatMap { objects(asset(it).getJSONArray("exercises")) }
        assertUnique("scenario", exercises.map { it.getString("id") })
        val familyIds = (objects(asset(files.first()).getJSONArray("scenarioFamilies")) +
            objects(asset("c1_year_media_audit.json").getJSONArray("extraScenarioFamilies")))
            .map { it.getString("id") }
        assertUnique("family", familyIds)
        exercises.forEach { exercise ->
            val id = exercise.getString("id")
            assertTrue("Missing family for $id", exercise.getString("scenarioFamilyId") in familyIds)
            objects(exercise.getJSONArray("comprehensionTasks")).forEachIndexed { index, task ->
                assertChoices("$id/$index", strings(task.getJSONArray("options")), task.getInt("correctIndex"))
            }
        }
        val year = asset("c1_year_chunks_probes.json")
        listOf("vocabCards", "quizProbes").forEach { key ->
            assertUnique(key, objects(year.getJSONArray(key)).map { it.getString("id") })
        }
        objects(year.getJSONArray("quizProbes")).forEach { item ->
            assertChoices(item.getString("id"), strings(item.getJSONArray("options")), item.getInt("correctIndex"))
        }
    }

    @Test
    fun expandedPracticeBanksAreLoadedForEveryPillar() {
        val year = asset("c1_year_chunks_probes.json")
        val newCards = objects(year.getJSONArray("vocabCards")).filter { it.getString("id").startsWith("pack_") }
        val newQuizzes = objects(year.getJSONArray("quizProbes")).filter { it.getString("id").startsWith("pack_") }
        assertEquals(48, newCards.size)
        assertEquals(72, newQuizzes.size)
        C1Pillar.entries.forEach { pillar ->
            assertEquals(8, newCards.count { it.getString("pillar") == pillar.name })
            assertEquals(12, newQuizzes.count { it.getString("pillar") == pillar.name })
        }
        val loadedQuizIds = C1CurriculumRepository(context).getAllQuizItems().map { it.id }.toSet()
        assertTrue(newQuizzes.all { it.getString("id") in loadedQuizIds })
        newQuizzes.forEach { item ->
            assertEquals(4, item.getJSONArray("options").length())
            assertTrue(item.getString("contextSnippet").isNotBlank())
            assertTrue(item.getString("explanationDe").isNotBlank())
            assertTrue(item.getString("explanationEn").isNotBlank())
            assertTrue(item.getString("trapNote").isNotBlank())
        }
    }

    @Test
    fun legacyUnitQuestionsRetainTheirReadingPassage() {
        val repo = C1CurriculumRepository(context)
        val quizzes = repo.getAllQuizItems().associateBy { it.id }
        repo.getAllRepoUnits().filter { !it.id.startsWith("c1x-") && it.content.options.size >= 4 }
            .forEach { unit ->
                val quiz = requireNotNull(quizzes["uquiz_${unit.id}"])
                assertTrue("Missing reading for ${unit.id}", quiz.contextSnippet.contains(unit.content.reading))
            }
    }

    @Test
    fun newUnitsAndMediationsReachActualRepositoryAndQuizPool() {
        val repo = C1CurriculumRepository(context)
        val expected = mapOf(
            "c1x-data-evidence" to "Die Besuche stiegen; der Beitrag der einzelnen Änderungen ist offen.",
            "c1x-summarise-attribution" to "Die Schule brauche mehr Räume, erklärte die Sprecherin.",
            "c1x-explain-passive" to "Die Verlängerung online ist möglich.",
            "c1x-argument-concession" to "Obwohl der Nutzen möglich ist, bleiben die Kosten ungeklärt.",
            "c1x-explain-participles" to "Die Lieferung, die gestern eingetroffen ist.",
            "c1x-mediate-health" to "Ein kurzfristiger Ersatztermin hängt von freien Kapazitäten ab; fragen Sie bei der Praxis nach.",
            "c1x-revise-cohesion" to "Welche der beiden Frauen ihren Vortrag beendet hatte.",
            "c1x-data-percent" to "10 Prozentpunkte"
        )
        val quizzes = repo.getAllQuizItems().associateBy { it.id }
        val cards = repo.getAllVocabCards().associateBy { it.id }
        expected.forEach { (id, answer) ->
            val unit = requireNotNull(repo.getRepoUnitById(id)) { "Missing unit $id" }
            val content = unit.content
            val deck = requireNotNull(unit.visualDeck) { "Missing deck $id" }
            assertTrue("No substantial reading for $id", content.reading.length > 700)
            assertTrue("Missing worked example for $id", content.reading.contains("Muster:"))
            assertEquals(4, content.options.size)
            assertEquals(answer, content.options[content.correctOption])
            assertTrue(content.explanation.isNotBlank())
            assertTrue(content.speaking.isNotBlank() && content.interaction.isNotBlank() && content.transfer.isNotBlank())
            assertEquals(3, deck.steps.size)
            assertChoices("new deck $id", deck.microCheck.options, deck.microCheck.correctIndex)
            assertEquals(deck.clausePuzzle.tiles.sorted(), deck.clausePuzzle.targetOrder.sorted())
            val quiz = requireNotNull(quizzes["uquiz_$id"]) { "Unit check not in adaptive pool: $id" }
            assertEquals(content.question, quiz.promptDe)
            assertEquals(answer, quiz.options[quiz.correctIndex])
            assertNotNull("Missing derived vocabulary for $id", cards["uvoc_${id}_0"])
            assertEquals(cards["uvoc_${id}_0"]?.expression, cards["uvoc_${id}_0"]?.exampleDe)
        }
        val mediationIds = setOf("c1x-med-housing", "c1x-med-library", "c1x-med-museum",
            "c1x-med-research", "c1x-med-school", "c1x-med-digital")
        val added = repo.getMediations().filter { it.id in mediationIds }
        assertEquals(mediationIds, added.map { it.id }.toSet())
        added.forEach { med ->
            assertTrue(med.sourceMaterial.isNotBlank() && med.recipientContext.isNotBlank())
            assertTrue(med.criticalPitfallsToAvoid.isNotEmpty() && med.targetReformulationModel.isNotBlank())
        }
    }

    @Test
    fun missingNativeAudioReportMatchesTheLoadedDeclarations() {
        val lib = C1CurriculumRepository(context).getPersonalizedLibrary()
        val missing = lib.exercises.filter {
            it.audioRequirements.nativeAudioAsset.isBlank() ||
                it.audioRequirements.nativeAudioAsset == "MISSING_NATIVE_AUDIO"
        }.map { it.id }.toSet()
        assertFalse("Fixture should include scenarios without native recordings", missing.isEmpty())
        assertEquals(missing, lib.validationReport.missingAudioAssets.toSet())
    }
}
