package com.example.ui.components.visuallearning

import com.example.ui.components.formatPlaybackTimeMs
import com.example.domain.model.AudioDeliverySpec
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.ComprehensionProbe
import com.example.domain.model.ContextTrack
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.SpeakerPersona
import com.example.domain.model.SpeechReductionPair
import com.example.domain.model.TranscriptTurn
import com.example.domain.model.UnderstandableBaseline
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.VisualSceneType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-logic tests for ListeningSupport: transcript chunking, the
 * after-attempt key-phrase gate, and the mission/exercise factories.
 * No Compose runtime is needed: the composables only render this data.
 */
class ListeningSupportTest {

    private fun probe(id: String) = C1QuizItem(
        id = id, pillar = C1Pillar.RHETORIK, difficulty = 2, promptDe = "Was ist die Hauptaussage?",
        contextSnippet = "Kontext", options = listOf("a", "b", "c", "d"), correctIndex = 0,
        explanationDe = "Erklärung", explanationEn = "Explanation", trapNote = "Falle",
        archetype = ErrorArchetype.MOOD_MODALITY, visualDiagram = VisualDiagramType.KONJUNKTIV_SPECTRUM
    )

    private fun mission() = AuthenticListeningMission(
        id = "m_klima", title = "Klima und Energie", sourceName = "DLF", sourceType = "Radio",
        authenticityVerified = true, speakerCount = 2, podcastFeedId = "feed_klima",
        externalUrl = "https://example.org", audioUrl = "https://podcast-mp3.dradio.de/podcast.mp3",
        segmentStartSec = 0, segmentEndSec = 300, contextTrack = ContextTrack.GENERAL,
        mappedPillar = C1Pillar.RHETORIK, difficulty = "C1", goetheExamPartTag = "Hören",
        listeningMissionDe = "Höre den Beitrag und fasse die Position zusammen.",
        keyCollocationsToCatch = listOf("Energiewende", "Klimaschutz"),
        spokenFeaturesNoteDe = "Schnelles Sprechen mit Verschleifungen.",
        comprehensionProbes = listOf(probe("q1")),
        speakingReactionPromptDe = "Nimm Stellung.",
        writingTransferPromptDe = "Schreibe eine Stellungnahme.",
        transcriptDe = "Klimaschutz und Energiewende prägen die Debatte. ".repeat(10),
        transcriptEn = "Real transcript", transcriptOrigin = "PUBLISHER", publishedAt = 0L
    )

    private fun exercise() = PersonalizedExercise(
        id = "ex1", scenarioFamilyId = "fam1", title = "Im Café bestellen", skill = "NATURAL_LISTENING",
        subskill = "Hören", context = "EVERYDAY_UMGANGSSPRACHE", subRegister = "Alltag",
        difficulty = "C1", visualSceneType = VisualSceneType.WAVEFORM_RADAR,
        learningObjective = "Umgangssprache im Café verstehen.",
        germanInput = "Ich hätte gern einen Kaffee.",
        audioRequirements = AudioDeliverySpec("Dialog", 2, "Hochdeutsch", "Studio", ""),
        speakers = listOf(
            SpeakerPersona("Anna", "Gast", "freundlich", "Hochdeutsch"),
            SpeakerPersona("Ben", "Kellner", "ruhig", "Hochdeutsch")
        ),
        transcriptTurns = listOf(
            TranscriptTurn("Anna", "Ich hätte gern einen Kaffee.", "Bestellung"),
            TranscriptTurn("Ben", "Sehr gern, kommt sofort.", "Antwort")
        ),
        transcript = "Ich hätte gern einen Kaffee. Sehr gern, kommt sofort.",
        connectedSpeechReductions = listOf(SpeechReductionPair("hab ich", "habe ich", "Verschleifung")),
        vocabulary = listOf("bestellen"),
        usefulExpressions = listOf("Ich hätte gern …"),
        grammarPatterns = listOf("Konjunktiv II als Höflichkeitsform"),
        comprehensionTasks = listOf(
            ComprehensionProbe("COMPREHENSION", "Was bestellt Anna?", listOf("Kaffee", "Tee"), 0, emptyList())
        ),
        speakingTask = "Bestelle selbst ein Getränk.",
        interactionTask = "Reagiere auf die Nachfrage des Kellners.",
        expectedResponseCharacteristics = listOf("höflich", "vollständig"),
        understandableBaseline = UnderstandableBaseline("Ich will Kaffee.", "verständlich"),
        acceptableAlternatives = emptyList(),
        errorClassifications = emptyList(),
        correctionGuidance = "Konjunktiv II nutzen.",
        transferTask = "Bestelle in einem anderen Café.",
        delayedRetrievalTarget = "Ich hätte gern …",
        reviewSchedule = "morgen"
    )

    @Test
    fun `splitTranscriptIntoSegments chunks by word count without rewording`() {
        val segments = splitTranscriptIntoSegments("eins zwei drei vier fünf sechs", wordsPerSegment = 2)
        assertEquals(listOf("eins zwei", "drei vier", "fünf sechs"), segments)
    }

    @Test
    fun `splitTranscriptIntoSegments returns empty for blank input`() {
        assertTrue(splitTranscriptIntoSegments("   ").isEmpty())
        assertTrue(splitTranscriptIntoSegments("", wordsPerSegment = 25).isEmpty())
    }

    @Test
    fun `key phrases stay hidden before the attempt and appear after it`() {
        val phrases = listOf("Energiewende", "Klimaschutz")
        assertTrue(keyPhrasesAfterAttempt(false, phrases).isEmpty())
        assertEquals(phrases, keyPhrasesAfterAttempt(true, phrases))
    }

    // Playback positions use a shared M:SS formatter across audio and video surfaces.
    @Test
    fun `playback time formatter formats played and total time`() {
        assertEquals("0:00", formatPlaybackTimeMs(0))
        assertEquals("0:06", formatPlaybackTimeMs(6_000))
        assertEquals("8:42", formatPlaybackTimeMs(522_000))
        assertEquals("22:16", formatPlaybackTimeMs(1_336_000))
        assertEquals("60:00", formatPlaybackTimeMs(3_600_000))
        assertEquals("0:00", formatPlaybackTimeMs(-5_000))
    }

    @Test
    fun `mission factory builds focus cues from collocations and probes`() {
        val data = listeningSupportFromMission(mission())
        assertEquals("DLF", data.sourceName)
        assertTrue("No speaker is invented for a mission", data.speakers.isEmpty())
        assertEquals(2, data.speakerCount)
        assertTrue(data.isAuthenticAudio)
        assertTrue(data.focusCues.any { it.labelDe.contains("Energiewende") })
        assertTrue(data.focusCues.any { it.labelDe.contains("Klimaschutz") })
        assertTrue(data.focusCues.any { it.detailDe == "Was ist die Hauptaussage?" })
        assertEquals(listOf("Energiewende", "Klimaschutz"), data.keyPhrases)
        // 60-word transcript at 25 words per segment -> 3 segments, no speaker labels.
        assertEquals(3, data.segments.size)
        assertTrue(data.segments.all { it.speakerLabel.isBlank() })
    }

    @Test
    fun `exercise factory keeps real speakers and turns as segments`() {
        val data = listeningSupportFromExercise(exercise())
        assertEquals(listOf("Anna", "Ben"), data.speakers.map { it.name })
        assertEquals(2, data.segments.size)
        assertEquals("Anna", data.segments[0].speakerLabel)
        assertEquals("Ich hätte gern einen Kaffee.", data.segments[0].textDe)
        assertTrue(data.focusCues.any { it.labelDe.contains("hab ich") })
        assertTrue(data.keyPhrases.contains("Ich hätte gern …"))
    }
}
