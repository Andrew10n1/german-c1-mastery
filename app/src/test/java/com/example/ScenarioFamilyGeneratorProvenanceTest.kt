package com.example

import com.example.data.curriculum.ScenarioFamilyGenerator
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.ContextTrack
import com.example.domain.model.ErrorArchetype
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenarioFamilyGeneratorProvenanceTest {

    private val sourceTranscript = (
        "Die Verantwortlichen müssen Verantwortung übernehmen. Eine Entscheidung treffen sie erst nach einer " +
            "öffentlichen Beratung. Verantwortung übernehmen bedeutet, die Folgen transparent zu erklären. " +
            "Eine Entscheidung treffen heißt auch, Gegenargumente zu prüfen. " +
            "Die Diskussion zeigt unterschiedliche Perspektiven und konkrete Auswirkungen. "
        ).repeat(8).trim()

    private fun probe() = C1QuizItem(
        id = "q1",
        pillar = C1Pillar.RHETORIK,
        difficulty = 3,
        archetype = ErrorArchetype.MOOD_MODALITY,
        promptDe = "Welche Aussage gibt die Position des Beitrags wieder?",
        contextSnippet = "Die Verantwortlichen müssen Verantwortung übernehmen.",
        options = listOf("A", "B", "C", "D"),
        correctIndex = 0,
        visualDiagram = com.example.domain.model.VisualDiagramType.KONJUNKTIV_SPECTRUM,
        explanationDe = "Die Antwort unterscheidet Position und Beleg.",
        explanationEn = "The answer distinguishes position and evidence.",
        trapNote = "Keine zusätzliche Information ergänzen."
    )

    private fun mission(
        transcriptOrigin: String,
        transcript: String,
        verified: Boolean = true
    ) = AuthenticListeningMission(
        id = "auth_test_source",
        title = "Öffentliche Beratung",
        sourceName = "Deutschlandfunk",
        sourceType = "PODCAST",
        authenticityVerified = verified,
        speakerCount = 1,
        voiceVariety = "Nicht näher beschrieben",
        listeningConditions = "Originalbeitrag",
        podcastFeedId = "tagesschau_100s",
        externalUrl = "https://www.deutschlandfunk.de/",
        audioUrl = "",
        segmentStartSec = 0,
        segmentEndSec = 180,
        contextTrack = ContextTrack.GENERAL,
        mappedPillar = C1Pillar.RHETORIK,
        difficulty = "C1",
        goetheExamPartTag = "Freies C1-Hörtraining",
        listeningMissionDe = "Höre den Originalbeitrag und fasse ihn zusammen.",
        keyCollocationsToCatch = listOf("Verantwortung übernehmen", "eine Entscheidung treffen"),
        spokenFeaturesNoteDe = "Lernziele, keine bestätigten Fundstellen ohne Transkriptprüfung.",
        comprehensionProbes = listOf(probe()),
        speakingReactionPromptDe = "Fasse die Position zusammen und bewerte sie.",
        writingTransferPromptDe = "Schreibe eine begründete Stellungnahme.",
        transcriptDe = transcript,
        transcriptEn = "",
        transcriptOrigin = transcriptOrigin,
        publishedAt = 0L
    )

    @Test
    fun `AI generated transcript cannot create authentic content families`() {
        val result = ScenarioFamilyGenerator.generateAllFamiliesAndExercises(
            listOf(mission("AI_GENERATED", sourceTranscript))
        )
        assertTrue(result.first.isEmpty())
        assertTrue(result.second.isEmpty())
    }

    @Test
    fun `listen only source keeps production practice but never creates transcript comprehension`() {
        val result = ScenarioFamilyGenerator.generateAllFamiliesAndExercises(
            listOf(mission("NONE", ""))
        )
        assertEquals(1, result.first.size)
        assertTrue(result.first.none { it.id.endsWith("_comprehension") })
        assertTrue(result.first.single().id.endsWith("_production"))
        assertTrue(result.second.isNotEmpty())
        assertFalse(result.second.any { it.skill == "LISTENING_COMPREHENSION" })
    }

    @Test
    fun `publisher transcript is reused verbatim without invented diarization`() {
        val result = ScenarioFamilyGenerator.generateAllFamiliesAndExercises(
            listOf(mission("PUBLISHER", sourceTranscript))
        )
        val family = result.first.singleOrNull { it.id.endsWith("_comprehension") }
        assertTrue("A publisher transcript with source-grounded targets should support comprehension", family != null)
        val exercise = result.second.singleOrNull { it.scenarioFamilyId == family?.id }
        assertTrue(exercise != null)
        assertEquals(sourceTranscript, exercise?.transcript)
        assertTrue(exercise?.speakers.orEmpty().isEmpty())
        assertTrue(exercise?.transcriptTurns.orEmpty().isEmpty())
        assertTrue(exercise?.vocabulary?.containsAll(listOf("Verantwortung übernehmen", "eine Entscheidung treffen")) == true)
        assertFalse(exercise?.title.orEmpty().contains("fiktiv", ignoreCase = true))
    }

    @Test
    fun `generic episode prompt is not accepted as transcript grounded comprehension`() {
        val genericProbe = probe().copy(
            contextSnippet = "Höre die aktuelle Folge des Podcasts und beantworte die Frage aus dem Gehörten."
        )
        val result = ScenarioFamilyGenerator.generateAllFamiliesAndExercises(
            listOf(mission("PUBLISHER", sourceTranscript).copy(comprehensionProbes = listOf(genericProbe)))
        )
        assertTrue(result.first.none { it.id.endsWith("_comprehension") })
        assertFalse(result.second.any { it.skill == "LISTENING_COMPREHENSION" })
        assertTrue("Source-grounded production remains available", result.first.any { it.id.endsWith("_production") })
    }

    @Test
    fun `unverified audio mission cannot produce transfer exercises`() {
        val result = ScenarioFamilyGenerator.generateAllFamiliesAndExercises(
            listOf(mission("PUBLISHER", sourceTranscript, verified = false))
        )
        assertTrue(result.first.isEmpty())
        assertTrue(result.second.isEmpty())
    }
}
