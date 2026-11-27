package com.example

import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1VocabCard
import com.example.domain.model.ContextTrack
import com.example.domain.model.VisualDiagramType
import com.example.domain.vocabulary.CollocationRegistry
import com.example.domain.vocabulary.VocabularyFrequencyRanker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CollocationRegistryTest {

    private fun card(id: String, expression: String, type: String) = C1VocabCard(
        id = id,
        pillar = C1Pillar.NOMEN_VERB,
        expression = expression,
        grammarTag = type,
        register = "Beruf & Meetings",
        meaningEn = "meaning",
        exampleDe = "Wir zeigen Verständnis für Ihre Lage.",
        trapWarning = "Statt B2/umgangssprachlich: „ich verstehe dich“ · Einsatz: Meetings",
        visualHint = "Meetings",
        diagramType = VisualDiagramType.COLLOCATION_NETWORK
    )

    private fun mission(id: String, collocations: List<String>) = AuthenticListeningMission(
        id = id,
        title = "Hörbeitrag $id",
        sourceName = "Deutschlandfunk",
        sourceType = "PODCAST",
        podcastFeedId = "dlf",
        externalUrl = "https://example.de/$id",
        audioUrl = "https://example.de/$id.mp3",
        segmentStartSec = 0,
        segmentEndSec = 300,
        contextTrack = ContextTrack.GENERAL,
        mappedPillar = C1Pillar.NOMEN_VERB,
        difficulty = "C1.1",
        goetheExamPartTag = "",
        listeningMissionDe = "Hören.",
        keyCollocationsToCatch = collocations,
        spokenFeaturesNoteDe = "Reduktionen.",
        comprehensionProbes = emptyList(),
        speakingReactionPromptDe = "Reagieren Sie.",
        writingTransferPromptDe = "Übertragen Sie.",
        transcriptDe = "Transkript",
        transcriptEn = "Transcript",
        transcriptOrigin = "PUBLISHER",
        publishedAt = 0L
    )

    @Test
    fun `typed cards and mission strings unify into one deduped registry`() {
        val entries = CollocationRegistry.fromSources(
            vocabCards = listOf(
                card("v1", "Verständnis zeigen für", "Kollokation"),
                card("v2", "die Wogen glätten", "Kollokation")
            ),
            missions = listOf(
                mission("m1", listOf("in Betracht ziehen", "Rechnung tragen")),
                // Duplicate of the typed entry, different casing/spacing: must
                // collapse into the typed entry, not appear twice.
                mission("m2", listOf("  verständnis   zeigen für "))
            )
        )
        assertEquals(4, entries.size)
        val typed = entries.single { it.expression == "Verständnis zeigen für" }
        assertTrue(typed.typed)
        assertEquals("Kollokation", typed.typeDe)
        assertEquals("ich verstehe dich", typed.clunkyEquivalentDe)
        val untyped = entries.single { it.expression == "in Betracht ziehen" }
        assertTrue(!untyped.typed)
        assertEquals("mission:m1", untyped.sourceId)
    }

    @Test
    fun `untyped entries honestly stay unspecified`() {
        val entries = CollocationRegistry.fromSources(emptyList(), listOf(mission("m1", listOf("Öl ins Feuer gießen"))))
        assertEquals(null, entries.single().typeDe)
        assertEquals(null, entries.single().domainDe)
    }

    @Test
    fun `introduction order follows corpus frequency`() {
        val ranker = VocabularyFrequencyRanker(
            mapOf("wogen" to 6000, "glätten" to 9000, "betracht" to 500, "ziehen" to 800)
        )
        val entries = CollocationRegistry.fromSources(
            vocabCards = listOf(card("v1", "die Wogen glätten", "Kollokation")),
            missions = listOf(mission("m1", listOf("in Betracht ziehen")))
        )
        val ordered = CollocationRegistry.orderedForIntroduction(entries, ranker)
        assertEquals(listOf("in Betracht ziehen", "die Wogen glätten"), ordered.map { it.expression })
    }

    @Test
    fun `source scoping returns only that source's collocations`() {
        val entries = CollocationRegistry.fromSources(
            vocabCards = listOf(card("v1", "die Wogen glätten", "Kollokation")),
            missions = listOf(mission("m1", listOf("in Betracht ziehen")))
        )
        assertEquals(1, CollocationRegistry.forSource(entries, "mission:m1").size)
        assertEquals(1, CollocationRegistry.forSource(entries, "repo_bundle:v1").size)
    }
}
