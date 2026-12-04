package com.example

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import com.example.data.curriculum.C1CurriculumRepository
import com.example.domain.engine.ContentTrustGate
import com.example.domain.model.C1Pillar
import com.example.domain.model.MediaQuizQuestion
import com.example.domain.model.shuffledOptions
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
    fun legacyListeningQuizPairsLoadAsFourOptionQuestions() {
        val source = objects(asset("c1_repo_bundle.json").getJSONArray("lessonListeningEpisodes"))
        val legacyIds = source
            .filter { it.optJSONArray("quiz")?.optJSONArray(0) != null }
            .map { it.getString("unitId") }
            .toSet()
        val episodes = C1CurriculumRepository(context).getAllRepoUnits()
            .mapNotNull { it.listeningEpisode }
            .filter { it.unitId in legacyIds }
        assertEquals(legacyIds.size, episodes.size)
        episodes.forEach { episode ->
            assertEquals(2, episode.quiz.size)
            episode.quiz.forEach { question ->
                assertEquals(4, question.options.size)
                assertTrue(question.correctIndex in question.options.indices)
                assertEquals(question.explanation, question.options[question.correctIndex])
                assertTrue(question.options.all { it.isNotBlank() })
                assertEquals(question.options.size, question.options.map { it.trim().lowercase(Locale.ROOT) }.toSet().size)
            }
        }
        assertTrue(
            "Legacy listening answers are still always presented in option 0",
            episodes.flatMap { it.quiz }.any { it.correctIndex != 0 }
        )
    }

    @Test
    fun mediaQuizOptionShuffleKeepsTheCorrectAnswerAttached() {
        val question = MediaQuizQuestion(
            question = "Which claim did the speaker make?",
            options = listOf("A", "B", "C", "D"),
            correctIndex = 2,
            explanation = "C is correct."
        )
        val shuffled = (0..20).map { question.shuffledOptions(kotlin.random.Random(it)) }
        shuffled.forEach { result ->
            assertEquals(question.options.toSet(), result.options.toSet())
            assertEquals(question.options[question.correctIndex], result.options[result.correctIndex])
        }
        assertTrue(shuffled.any { it.options != question.options })
    }

    @Test
    fun listeningMetadataKeepsVocabularyAndAudioUsable() {
        val sourceEpisodes = objects(asset("c1_repo_bundle.json").getJSONArray("lessonListeningEpisodes"))
        val episodes = C1CurriculumRepository(context).getAllRepoUnits()
            .mapNotNull { it.listeningEpisode }
            .associateBy { it.unitId }
        assertEquals(sourceEpisodes.size, episodes.size)
        sourceEpisodes.forEach { source ->
            val episode = requireNotNull(episodes[source.getString("unitId")])
            val terms = source.optJSONArray("keyTerms") ?: JSONArray()
            val expectedTerms = (0 until terms.length()).map { index ->
                terms.optJSONArray(index)?.optString(0) ?: terms.optString(index)
            }
            assertEquals(expectedTerms, episode.keyTerms)
            assertTrue(episode.keyTerms.none { it.startsWith("[") })

            val audioUrl = episode.audioUrl
            if (audioUrl != null) {
                assertTrue("Malformed audio URL for ${episode.unitId}", audioUrl.startsWith("https://"))
                assertTrue("Non-episode stream for ${episode.unitId}", !audioUrl.contains("stream.mp3"))
                assertTrue("Serialized audio metadata for ${episode.unitId}", !audioUrl.contains("&quot;"))
                assertTrue("Audio URL is not an MP3 for ${episode.unitId}", audioUrl.contains(".mp3"))
            }
        }
        val s4 = requireNotNull(episodes["s4-argument"])
        assertTrue(s4.task.contains("Spielform-Regel"))
        assertFalse(s4.task.contains("Tore zählen nur aus der eigenen Hälfte"))
    }

    @Test
    fun listeningTaskDoesNotGiveAwayItsQuizAnswer() {
        val episode = objects(asset("c1_repo_bundle.json").getJSONArray("lessonListeningEpisodes"))
            .single { it.getString("unitId") == "c1x-data-percent" }
        val taskWords = episode.getString("task")
            .lowercase(Locale.ROOT)
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .toSet()
        val quiz = episode.getJSONArray("quiz")
        val legacyQuestion = quiz.optJSONArray(0)
        val answer = (if (legacyQuestion != null) {
            legacyQuestion.optString(1)
        } else {
            val question = quiz.getJSONObject(0)
            question.getJSONArray("options").getString(question.getInt("correctIndex"))
        }).lowercase(Locale.ROOT)
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length > 3 && it !in setOf("eine", "einer", "eines", "diese", "dieser") }
        assertTrue(
            "The listening task reveals the answer to its question",
            answer.none { it in taskWords }
        )
    }

    @Test
    fun publisherMediaCatalogIncludesResearchSourcesAndVerifiedSWRFeed() {
        val catalog = asset("c1_content_sources.json")
        val feeds = objects(catalog.getJSONArray("feeds")).associateBy { it.getString("id") }
        val curated = objects(catalog.getJSONArray("curatedResources"))
        val curatedById = curated.associateBy { it.getString("id") }

        assertTrue(feeds.keys.containsAll(setOf(
            "quarks", "zdfheute", "dw", "bpb-online-feed", "swr_wissen", "dlf_der_tag"
        )))
        // Live-news feeds for the Explore tab and daily-session fetch (verified
        // HTTP 200 XML on 2026-11-26): tagesschau ARD and Deutschlandfunk.
        assertTrue(feeds.keys.containsAll(setOf("tagesschau", "deutschlandfunk")))
        assertEquals(
            "https://www.tagesschau.de/xml/rss2/",
            feeds.getValue("tagesschau").getString("feedUrl")
        )
        assertEquals(
            "https://www.deutschlandfunk.de/nachrichten-100.rss",
            feeds.getValue("deutschlandfunk").getString("feedUrl")
        )
        // 30 Nov 2026: curated portal cards that cannot play in-app were dropped
        // (swr-das-wissen, dw-top-thema, zdf-global-politix, dlf-kultur); the feeds remain.
        assertTrue(curatedById.keys.containsAll(setOf("bpb-zahlen-fakten", "dw-lernen", "fluter")))
        assertTrue(feeds.getValue("quarks").getBoolean("preferOriginal"))
        assertEquals(
            "https://www.swr.de/~rss/swrkultur/programm/podcast-swr-das-wissen-102.xml",
            feeds.getValue("swr_wissen").getString("feedUrl")
        )
        assertEquals(
            feeds.getValue("swr_wissen").getString("feedUrl"),
            com.example.audio.PodcastRssClient.feedForId("swr_wissen")?.rssUrl
        )
        listOf("bpb-zahlen-fakten")
            .forEach { id -> assertTrue("$id must open the publisher page", curatedById.getValue(id).getBoolean("preferOriginal")) }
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
        val exercises = files.flatMap { objects(asset(it).getJSONArray("exercises")) } +
            objects(asset("c1_new_domain_scenarios.json").getJSONArray("newExercises"))
        assertUnique("scenario", exercises.map { it.getString("id") })
        val familyIds = (objects(asset(files.first()).getJSONArray("scenarioFamilies")) +
            objects(asset("c1_year_media_audit.json").getJSONArray("extraScenarioFamilies")) +
            objects(asset("c1_new_domain_scenarios.json").getJSONArray("newScenarioFamilies")))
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
        val bank = asset("c1_collocations_bank.json").getJSONArray("collocations")
        val bankIds = objects(bank).map { it.getString("id") }
        assertUnique("collocation", bankIds)
        assertTrue("Expected >=200 collocation entries, got ${bank.length()}", bank.length() >= 200)
        assertTrue("Bank ids collide with chunk vocab ids",
            bankIds.toSet().intersect(objects(year.getJSONArray("vocabCards")).map { it.getString("id") }.toSet()).isEmpty())
        objects(bank).forEach { entry ->
            assertTrue("Blank expression in ${entry.getString("id")}", entry.getString("expression").isNotBlank())
            assertTrue("Blank example in ${entry.getString("id")}", entry.getString("exampleDe").isNotBlank())
            assertTrue("Blank meaning in ${entry.getString("id")}", entry.getString("meaningEn").isNotBlank())
            assertTrue("Blank register in ${entry.getString("id")}", entry.getString("register").isNotBlank())
        }
    }

    @Test
    fun expandedPracticeBanksAreLoadedForEveryPillar() {
        val year = asset("c1_year_chunks_probes.json")
        val newCards = objects(year.getJSONArray("vocabCards")).filter { it.getString("id").startsWith("pack_") }
        val newQuizzes = objects(year.getJSONArray("quizProbes")).filter { it.getString("id").startsWith("pack_") }
        assertEquals(48, newCards.size)
        assertEquals(72, newQuizzes.size)
        // 29 Nov 2026 (D7) added ADJEKTIV_NOMEN and VERB_ADVERB to C1Pillar; the pack_ banks
        // only cover the original six pillars so far (content gap, not asserted here).
        C1Pillar.entries.filter { it != C1Pillar.ADJEKTIV_NOMEN && it != C1Pillar.VERB_ADVERB }.forEach { pillar ->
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
        val expected = setOf(
            "c1x-data-evidence", "c1x-summarise-attribution", "c1x-explain-passive",
            "c1x-argument-concession", "c1x-explain-participles", "c1x-mediate-health",
            "c1x-revise-cohesion", "c1x-data-percent"
        )
        val quizzes = repo.getAllQuizItems().associateBy { it.id }
        val cards = repo.getAllVocabCards().associateBy { it.id }
        expected.forEach { id ->
            val unit = requireNotNull(repo.getRepoUnitById(id)) { "Missing unit $id" }
            val content = unit.content
            val deck = requireNotNull(unit.visualDeck) { "Missing deck $id" }
            assertTrue("No substantial reading for $id", content.reading.length > 700)
            assertTrue("Insufficient passage questions for $id", content.readingQuestions.size >= 3)
            assertEquals(4, content.options.size)
            assertEquals(content.readingQuestions.first().options[content.readingQuestions.first().correctIndex],
                content.options[content.correctOption])
            assertTrue(content.explanation.isNotBlank())
            assertTrue(content.speaking.isNotBlank() && content.interaction.isNotBlank() && content.transfer.isNotBlank())
            assertEquals(3, deck.steps.size)
            assertChoices("new deck $id", deck.microCheck.options, deck.microCheck.correctIndex)
            assertEquals(deck.clausePuzzle.tiles.sorted(), deck.clausePuzzle.targetOrder.sorted())
            val quiz = requireNotNull(quizzes["uquiz_$id"]) { "Unit check not in adaptive pool: $id" }
            assertEquals(content.question, quiz.promptDe)
            assertEquals(content.options[content.correctOption], quiz.options[quiz.correctIndex])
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
    fun substantialUnitReadingsAndEveryQuestionReachTheReaderAndQuizPool() {
        val repo = C1CurriculumRepository(context)
        val units = repo.getAllRepoUnits()
        assertEquals(46, units.size)
        assertEquals(46, units.map { it.content.reading }.toSet().size)
        val quizzes = repo.getAllQuizItems().associateBy { it.id }
        val answers = mutableListOf<Int>()
        var longestCorrect = 0
        units.forEach { unit ->
            val content = unit.content
            val passage = requireNotNull(repo.getReadingPassageById("unit_reading_${unit.id}"))
            val words = content.reading.split(Regex("\\s+")).count { it.isNotBlank() }
            assertTrue("Reading length ${unit.id}: $words", words in 600..900)
            assertEquals(words, passage.wordCount)
            assertEquals(content.reading, passage.text)
            assertEquals(content.readingQuestions, passage.comprehensionTasks)
            assertTrue(passage.source.contains("KI-generiert"))
            assertTrue(content.readingQuestions.size >= 3)
            content.readingQuestions.forEachIndexed { index, task ->
                val id = if (index == 0) "uquiz_${unit.id}" else "uquiz_${unit.id}_$index"
                val quiz = requireNotNull(quizzes[id]) { "Question missing from pool: $id" }
                assertChoices(id, task.options, task.correctIndex)
                assertEquals(task.question, quiz.promptDe)
                assertEquals(task.options, quiz.options)
                assertEquals(task.correctIndex, quiz.correctIndex)
                assertTrue(quiz.contextSnippet.contains(passage.text))
                assertEquals("READING", quiz.assessedSkillId)
                assertEquals(3, quiz.difficulty)
                assertTrue(quiz.isAiGenerated)
                assertTrue("Length spread in $id", task.options.maxOf { it.length } <=
                    1.8 * task.options.minOf { it.length })
                answers.add(task.correctIndex)
                if (task.options[task.correctIndex].length == task.options.maxOf { it.length }) longestCorrect++
            }
        }
        assertTrue(answers.size >= 108)
        val counts = (0..3).map { answer -> answers.count { it == answer } }
        assertTrue("Unbalanced answers: $counts", counts.max() - counts.min() <= 3)
        assertTrue("Longest answer leakage: $longestCorrect/${answers.size}", longestCorrect * 3 <= answers.size)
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

    @Test
    fun generalDomainsAndReadingPassagesAreLoaded() {
        val repo = C1CurriculumRepository(context)
        val generalDomains = setOf(
            "ACADEMIC_RESEARCH",
            "LEGAL_ADMINISTRATIVE",
            "BUSINESS_CORPORATE",
            "MEDICAL_HEALTH",
            "MEDIA_JOURNALISM",
            "CULTURAL_LITERARY",
            "POLITICS_SOCIETY",
            "DIGITAL_ETHICS",
            "SUSTAINABILITY",
            "INTERCULTURAL_MOBILITY"
        )
        val families = repo.getAllFamilies()
        assertEquals(
            generalDomains,
            families.map { it.environment }.filter { it in generalDomains }.toSet()
        )

        val passages = repo.getReadingPassages()
        val bankSize = asset("c1_reading_passages.json").getJSONArray("readingPassages").length()
        val expansionSize = asset("c1_reading_passages_expansion.json").getJSONArray("readingPassages").length()
        val longSize = asset("c1_reading_passages_long.json").getJSONArray("readingPassages").length()
        val seriesSize = asset("c1_reading_series.json").getJSONArray("readingPassages").length()
        assertEquals(
            "Repository must load bank, expansion, long-text, series and unit passages",
            bankSize + expansionSize + longSize + seriesSize + 46, passages.size
        )
        passages.forEach { passage ->
            assertTrue(passage.id.isNotBlank())
            assertTrue(passage.title.isNotBlank())
            assertTrue(passage.text.length >= 700)
            assertTrue(passage.comprehensionTasks.size >= if (passage.id.startsWith("unit_reading_")) 3 else 4)
            passage.comprehensionTasks.forEach { task ->
                assertTrue(task.options.size >= 3)
                assertTrue(task.correctIndex in task.options.indices)
                assertTrue(task.explanation.isNotBlank())
            }
        }
        passages.forEach { passage ->
            val actualWords = passage.text.split(Regex("\\s+")).count { it.isNotBlank() }
            val tolerance = (actualWords * 0.1).toInt() + 5
            assertTrue(
                "Declared wordCount ${passage.wordCount} vs actual $actualWords for ${passage.id}",
                kotlin.math.abs(passage.wordCount - actualWords) <= tolerance
            )
        }
        val policyMission = requireNotNull(repo.getReadingPassageById("rp_policy_04"))
        assertTrue(policyMission.comprehensionTasks.any { it.type == "RETRIEVAL" })
        assertTrue(policyMission.comprehensionTasks.any { it.type == "DELAYED_RECALL" })
    }

    @Test
    fun speakingMediationAndLearnerValidationContentIsComplete() {
        val repo = C1CurriculumRepository(context)
        val speaking = repo.getGoetheSpeakingScenarios()
        assertEquals(10, speaking.size)
        speaking.forEach { scenario ->
            assertTrue("Blank speaking prompt ${scenario.id}", scenario.promptDe.isNotBlank())
            assertTrue("Missing structure ${scenario.id}", scenario.expectedStructure.size >= 5)
            assertTrue("Missing follow-up ${scenario.id}", scenario.followUpQuestions.size >= 3)
            assertTrue("Missing model ${scenario.id}", scenario.modelResponse.isNotBlank())
            assertEquals(1.0f, scenario.rubricWeights.values.sum(), 0.001f)
        }
        val mediator = repo.getMediations()
        assertTrue("Mediation bank incomplete", mediator.size >= 15)
        mediator.forEach { med ->
            assertTrue("Blank source ${med.id}", med.sourceMaterial.isNotBlank())
            assertTrue("Blank recipient ${med.id}", med.recipientContext.isNotBlank())
            assertTrue("Missing pitfalls ${med.id}", med.criticalPitfallsToAvoid.isNotEmpty())
            assertTrue("Missing reformulation ${med.id}", med.targetReformulationModel.isNotBlank())
        }
        val allFamilies = repo.getAllFamilies()
        val domains = allFamilies.map { it.environment }.toSet()
        assertTrue(domains.containsAll(setOf(
            "ACADEMIC_RESEARCH", "LEGAL_ADMINISTRATIVE", "BUSINESS_CORPORATE",
            "MEDICAL_HEALTH", "MEDIA_JOURNALISM", "CULTURAL_LITERARY",
            "POLITICS_SOCIETY", "DIGITAL_ETHICS", "SUSTAINABILITY",
            "INTERCULTURAL_MOBILITY"
        )))
    }

    @Test
    fun writingAndListeningWorkflowsAreLoaded() {
        val repo = C1CurriculumRepository(context)
        val writing = repo.getWritingPrompts()
        assertTrue(writing.size >= 12)
        assertTrue(writing.all { it.promptDe.isNotBlank() && it.modelResponse.isNotBlank() })
        assertTrue(writing.map { it.writingType }.toSet().isNotEmpty())

        val listening = repo.getAuthenticListeningMissions()
        assertTrue(listening.isNotEmpty())
        listening.forEach { mission ->
            assertTrue(mission.externalUrl.isNotBlank())
            // Task 1 honesty contract: a transcript is present only when its
            // provenance is a real publisher transcript. NONE-origin missions
            // are deliberately blank — no fabricated transcript is claimed.
            when (mission.transcriptOrigin) {
                "NONE" -> assertEquals("", mission.transcriptDe)
                "PUBLISHER" -> assertTrue(mission.transcriptDe.isNotBlank())
                else -> assertTrue(
                    "Unexpected transcript origin ${mission.transcriptOrigin}",
                    false
                )
            }
            assertTrue(mission.comprehensionProbes.isNotEmpty())
            assertTrue(mission.voiceVariety.isNotBlank())
            assertTrue(mission.listeningConditions.isNotBlank())
        }
    }

    @Test
    fun everyBundledListeningMissionPassesContentTrustGate() {
        val repo = C1CurriculumRepository(context)
        val missions = repo.getAuthenticListeningMissions()
        assertTrue(missions.isNotEmpty())
        val report = ContentTrustGate.gate(emptyList(), missions)
        assertTrue(
            "Missions dropped by trust gate: ${report.dropReasons.joinToString()}",
            report.droppedListening == 0
        )
        assertEquals(missions.size, report.passedListening.size)
        missions.forEach { mission ->
            assertTrue(mission.authenticityVerified)
            assertTrue(mission.podcastFeedId.isNotBlank())
        }
    }

    @Test
    fun everyGeneralDomainFamilyHasAtLeastOneExercise() {
        val root = asset("c1_new_domain_scenarios.json")
        val familyIds = objects(root.getJSONArray("newScenarioFamilies")).map { it.getString("id") }
        val exercises = objects(root.getJSONArray("newExercises"))
        familyIds.forEach { fam ->
            assertTrue("Family without exercise: $fam",
                exercises.any { it.getString("scenarioFamilyId") == fam })
        }
        exercises.forEach { ex ->
            val id = ex.getString("id")
            assertTrue("Thin objective $id", ex.getString("learningObjective").length > 60)
            assertTrue("No expressions $id", ex.getJSONArray("usefulExpressions").length() >= 3)
            assertTrue("No grammar patterns $id", ex.getJSONArray("grammarPatterns").length() >= 3)
            assertTrue("No vocabulary $id", ex.getJSONArray("vocabulary").length() >= 3)
            assertTrue("No transfer task $id", ex.getString("transferTask").isNotBlank())
            assertTrue("Thin correction guidance $id", ex.getString("correctionGuidance").length > 60)
        }
        val quizItems = C1CurriculumRepository(context).getAllQuizItems()
        val quizIds = quizItems.map { it.id }.toSet()
        exercises.forEach { ex ->
            val id = ex.getString("id")
            assertTrue("Derived probe missing for $id", "sc_irt_$id" in quizIds)
            val probe = quizItems.first { it.id == "sc_irt_$id" }
            val turns = ex.getJSONArray("transcriptTurns")
            val fullJoin = (0 until turns.length()).joinToString(" · ") { i ->
                val t = turns.getJSONObject(i)
                "${t.getString("speaker")}: „${t.getString("line")}“"
            }
            if (fullJoin.length <= 5_900) {
                val lastLine = turns.getJSONObject(turns.length() - 1).getString("line")
                assertTrue("Derived probe for $id lost transcript context",
                    probe.contextSnippet.contains(lastLine))
            }
        }
        val cardIds = C1CurriculumRepository(context).getAllVocabCards().map { it.id }.toSet()
        exercises.forEach { ex ->
            val id = ex.getString("id")
            assertTrue("Expression card missing for $id", "pf_voc_$id" in cardIds)
        }
    }

    @Test
    fun visualDiagramBanksCoverEveryDiagramType() {
        val year = asset("c1_year_chunks_probes.json")
        val visCards = objects(year.getJSONArray("vocabCards")).filter { it.getString("id").startsWith("vis_") }
        val visQuizzes = objects(year.getJSONArray("quizProbes")).filter { it.getString("id").startsWith("vis_") }
        assertTrue("vis_ cards missing", visCards.size >= 8)
        assertTrue("vis_ quizzes missing", visQuizzes.size >= 8)
        val cardDiagrams = visCards.map { it.getString("diagramType") }.toSet()
        val quizDiagrams = visQuizzes.map { it.getString("visualDiagram") }.toSet()
        assertTrue("TEKAMOLO cards missing", "TEKAMOLO_PIPELINE" in cardDiagrams)
        assertTrue("Participle cards missing", "PARTICIPLE_UNPACK_TREE" in cardDiagrams)
        assertTrue("TEKAMOLO quizzes missing", "TEKAMOLO_PIPELINE" in quizDiagrams)
        assertTrue("Participle quizzes missing", "PARTICIPLE_UNPACK_TREE" in quizDiagrams)
        visQuizzes.forEach { q ->
            assertTrue("Thin context in ${q.getString("id")}",
                q.getString("contextSnippet").length >= 60)
        }
        val repo = C1CurriculumRepository(context)
        val quizIds = repo.getAllQuizItems().map { it.id }.toSet()
        val cardExprs = repo.getAllVocabCards().map { it.expression.trim().lowercase(Locale.ROOT) }.toSet()
        assertTrue("vis_ quizzes not in adaptive pool", visQuizzes.all { it.getString("id") in quizIds })
        assertTrue("vis_ cards not in vocab pool",
            visCards.all { it.getString("expression").trim().lowercase(Locale.ROOT) in cardExprs })
    }

    @Test
    fun onlineContentSourcesAssetIsWellFormed() {
        val root = asset("c1_content_sources.json")
        val feeds = objects(root.getJSONArray("feeds"))
        assertTrue("No feeds defined", feeds.isNotEmpty())
        assertUnique("feed", feeds.map { it.getString("id") })
        feeds.forEach { feed ->
            assertTrue("Feed URL must be https: ${feed.getString("id")}",
                feed.getString("feedUrl").startsWith("https://"))
            assertTrue("No allowlisted hosts: ${feed.getString("id")}",
                feed.getJSONArray("allowedHosts").length() > 0)
            assertTrue("Feed without curriculum role: ${feed.getString("id")}",
                feed.optString("roleDe").isNotBlank())
            assertTrue("Feed without session use: ${feed.getString("id")}",
                feed.optString("sessionUseDe").length > 40)
        }
        val curated = objects(root.getJSONArray("curatedResources"))
        assertUnique("curated resource", curated.map { it.getString("id") })
        curated.forEach { c ->
            assertTrue("Curated URL must be https: ${c.getString("id")}",
                c.getString("url").startsWith("https://"))
            assertTrue("No skills: ${c.getString("id")}",
                c.getJSONArray("relatedSkills").length() > 0)
            assertTrue("Curated resource without curriculum role: ${c.getString("id")}",
                c.optString("roleDe").isNotBlank())
            assertTrue("Curated resource without session use: ${c.getString("id")}",
                c.optString("sessionUseDe").length > 40)
        }
        val bundle = asset("c1_repo_bundle.json")
        val ext = bundle.getJSONArray("externalListeningSources")
        assertTrue("externalListeningSources must stay available for source merging", ext.length() >= 1)
    }

    private fun repoDoc(path: String): org.json.JSONObject {
        val candidates = listOf(java.io.File("../$path"), java.io.File(path))
        val file = candidates.firstOrNull { it.isFile }
            ?: error("$path not found in ${candidates.map { it.absolutePath }}")
        return org.json.JSONObject(file.readText())
    }

    /** The 46-unit audit sweep must stay complete: one record per curriculum unit, all 7 dimensions. */
    @Test
    fun contentQualityUnitAuditCoversEveryCurriculumUnit() {
        val curriculum = asset("c1_curriculum_map.json")
        val unitIds = curriculum.getJSONObject("units").keys().asSequence().toSet()
        assertTrue("Curriculum map must have 46 units", unitIds.size == 46)
        val audit = repoDoc("docs/qa/content-quality-unit-audit.json")
        val audited = audit.getJSONObject("units").keys().asSequence().toSet()
        assertEquals("Audit must cover exactly the curriculum units", unitIds, audited)
        val dims = audit.getJSONArray("auditDimensions")
        assertTrue("Audit must check all 7 quality dimensions", dims.length() >= 7)
        for (unitId in audited) {
            val record = audit.getJSONObject("units").getJSONObject(unitId)
            val status = record.getJSONObject("dimensionStatus")
            assertEquals("All dimensions must be present for $unitId", dims.length(), status.length())
            for (dimKey in status.keys()) {
                val value = status.getString(dimKey)
                assertTrue(
                    "Unknown status '$value' on $unitId/$dimKey",
                    value in setOf("unverified", "pass", "fail", "quarantined")
                )
            }
            assertTrue("No structural check may fail on $unitId", record.getJSONObject("structuralChecks").let { sc ->
                sc.keys().asSequence().all { sc.getBoolean(it) }
            })
        }
        assertEquals("structuraCheckFailures list must match records", 0, audit.getJSONArray("structuralCheckFailures").length())
    }

    /** Schema-v2 learner scenarios must stay loadable and use only real C1SkillDomain ids. */
    @Test
    fun learnerScenarioProfilesUseCurrentSkillDomainIds() {
        val domains = com.example.domain.model.C1SkillDomain.entries.map { it.id }.toSet()
        val root = repoDoc("docs/qa/learner-scenarios.json")
        assertTrue("Schema v2 required for the 10-profile matrix", root.getInt("schemaVersion") >= 2)
        val scenarios = root.getJSONArray("scenarios")
        assertTrue("QA_PROGRAM.md requires 10+ profiles, found ${scenarios.length()}", scenarios.length() >= 10)
        for (i in 0 until scenarios.length()) {
            val scenario = scenarios.getJSONObject(i)
            val skills = scenario.getJSONObject("skills")
            val keys = skills.keys().asSequence().toSet()
            val requiresSkills = scenario.getString("id") != "new-learner-unknown"
            if (requiresSkills) {
                assertTrue("Profile ${scenario.getString("id")} has no skills", keys.isNotEmpty())
            }
            keys.forEach { key ->
                assertTrue("Profile ${scenario.getString("id")} uses unknown skill '$key'", key in domains)
            }
        }
    }

    /** The AI evaluator benchmark must stay at scale with honest, signed review status on every case. */
    @Test
    fun aiEvaluationCasesStayScaledAndHonestAboutReviewStatus() {
        val root = repoDoc("docs/qa/ai-evaluation-cases.json")
        val cases = root.getJSONArray("cases")
        assertTrue("QA_PROGRAM.md requires 100+ cases, found ${cases.length()}", cases.length() >= 100)
        val categories = root.getJSONObject("categories")
        assertEquals("7 skill categories required", 7, categories.length())
        for (categoryKey in categories.keys()) {
            assertTrue("Category $categoryKey must keep at least 10 cases", categories.getInt(categoryKey) >= 10)
        }
        val counts = mutableMapOf<String, Int>()
        for (i in 0 until cases.length()) {
            val c = cases.getJSONObject(i)
            val id = c.getString("id")
            val status = c.getString("reviewStatus")
            assertTrue(
                "Case $id has unknown reviewStatus '$status'",
                status in setOf("unreviewed", "ai-reviewed", "teacher-reviewed", "contested")
            )
            assertTrue("Case $id missing reviewFocus", c.optString("reviewFocus").isNotBlank())
            if (status != "unreviewed") {
                assertTrue("Reviewed case $id missing reviewer", c.optString("reviewer").isNotBlank())
                assertTrue("Reviewed case $id missing reviewDate", c.optString("reviewDate").isNotBlank())
                if (status == "teacher-reviewed") {
                    assertFalse(
                        "Case $id cannot claim teacher review when its reviewer is the AI review pass",
                        c.optString("reviewer").contains("AI German-C1 review pass", ignoreCase = true)
                    )
                }
                if (status == "contested") {
                    assertTrue("Contested case $id missing reviewNote", c.optString("reviewNote").isNotBlank())
                }
            }
            counts.merge(status, 1, Int::plus)
        }
        val declared = root.getJSONObject("reviewStatusCounts")
        assertEquals(
            "reviewStatusCounts must match the per-case statuses",
            counts.toMap(),
            declared.keys().asSequence().associateWith { declared.getInt(it) }
        )

        val seedCases = repoDoc("docs/qa/ai-evaluation-golden-seed.json").getJSONArray("cases")
        for (i in 0 until seedCases.length()) {
            val seed = seedCases.getJSONObject(i)
            if (seed.optString("reviewer").contains("AI German-C1 review pass", ignoreCase = true)) {
                assertEquals(
                    "Seed ${seed.getString("id")} must not label AI review as teacher review",
                    "ai-reviewed",
                    seed.getString("reviewStatus")
                )
            }
        }
    }
}
