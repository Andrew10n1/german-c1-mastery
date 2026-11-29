package com.example.ui.components.visuallearning

import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ContextTrack
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.model.WritingFeedbackCategory
import com.example.domain.model.WritingOriginalValidity
import com.example.domain.model.WritingPromptSpec
import com.example.domain.model.WritingTransformation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-logic tests for WritingStructure: span splitting, rubric-dimension
 * mapping, transformation mapping, revision progress and the prompt
 * factories. No Compose runtime is needed: the composables only render
 * this data.
 */
class WritingStructureTest {

    private fun prompt() = WritingPromptSpec(
        id = "w1", goethePart = "Schreiben Teil 1", topic = "Homeoffice",
        promptDe = "Schreiben Sie eine Stellungnahme zum Homeoffice.",
        requiredRegister = "formell", minWords = 150,
        targetCollocations = listOf("angesichts der Lage", "infolge der Umstellung"),
        trapCollocations = listOf("wegen dem"),
        modelResponse = "Mustertext", rubricVersion = "c1-assessment-rubric-v2",
        contextTrack = ContextTrack.GENERAL, difficulty = "C1"
    )

    @Test
    fun `splitAroundSpan splits before match after`() {
        assertEquals(Triple("Ich ", "finde", " das gut."), splitAroundSpan("Ich finde das gut.", "finde"))
    }

    @Test
    fun `splitAroundSpan returns whole text when span is absent or blank`() {
        assertEquals(Triple("Ich finde das gut.", "", ""), splitAroundSpan("Ich finde das gut.", "fehlt"))
        assertEquals(Triple("Ich finde das gut.", "", ""), splitAroundSpan("Ich finde das gut.", ""))
    }

    @Test
    fun `rubric dimensions map English and German score keys and leave gaps unscored`() {
        val dimensions = rubricDimensionsFromScores(
            mapOf("grammar" to 80, "Grammatik" to 70, "naturalness" to 65)
        )
        assertEquals(listOf("grammar", "lexical_range", "coherence", "task_achievement", "naturalness"), dimensions.map { it.id })
        assertEquals(80, dimensions[0].scorePercent)
        assertEquals(null, dimensions[1].scorePercent)
        assertEquals(null, dimensions[2].scorePercent)
        assertEquals(null, dimensions[3].scorePercent)
        assertEquals(65, dimensions[4].scorePercent)
    }

    @Test
    fun `rubric dimensions map German aliases`() {
        val dimensions = rubricDimensionsFromScores(
            mapOf("Grammatik" to 75, "Wortschatz" to 70, "Kohärenz" to 80, "Aufgabenerfüllung" to 85, "Natürlichkeit" to 60)
        )
        assertEquals(listOf(75, 70, 80, 85, 60), dimensions.map { it.scorePercent })
    }

    @Test
    fun `register changes map transformations original to upgraded`() {
        val changes = registerChangesFromTransformations(
            listOf(
                WritingTransformation(
                    originalPhrase = "wegen dem Wetter",
                    upgradedPhrase = "wegen des Wetters",
                    ruleTag = "Kasus nach wegen",
                    explanation = "wegen regiert den Genitiv.",
                    originalValidity = WritingOriginalValidity.INCORRECT,
                    category = WritingFeedbackCategory.ERROR
                ),
                WritingTransformation(
                    originalPhrase = "",
                    upgradedPhrase = "leerer Ursprung",
                    ruleTag = "Regel",
                    explanation = "",
                    originalValidity = WritingOriginalValidity.VALID,
                    category = WritingFeedbackCategory.IMPROVEMENT
                )
            )
        )
        assertEquals(1, changes.size)
        assertEquals("wegen dem Wetter", changes[0].informalDe)
        assertEquals("wegen des Wetters", changes[0].formalDe)
        // B-P1-5 (29 Nov 2026): the span is the actual change ("s Wetters"),
        // not the whole upgraded phrase as the old assertion pinned.
        assertEquals("s Wetters", changes[0].changedSpanDe)
        assertTrue(changes[0].noteDe.contains("Kasus nach wegen"))
    }

    @Test
    fun `changed span is the diff, not the whole upgraded phrase`() {
        assertEquals("s Wetters", changedSpanBetween("wegen dem Wetter", "wegen des Wetters"))
        assertEquals("s", changedSpanBetween("wegen dem", "wegen des"))
        assertEquals(".", changedSpanBetween("Ich finde das gut", "Ich finde das gut."))
        assertEquals("", changedSpanBetween("Alles bleibt gleich.", "Alles bleibt gleich."))
        assertEquals(
            "völlig neu formuliert",
            changedSpanBetween("kurz und knapp", "völlig neu formuliert")
        )
    }

    @Test
    fun `register changes carry the diff span`() {
        val changes = registerChangesFromTransformations(
            listOf(
                WritingTransformation(
                    originalPhrase = "wegen dem Wetter",
                    upgradedPhrase = "wegen des Wetters",
                    ruleTag = "Kasus nach wegen",
                    explanation = "wegen regiert den Genitiv.",
                    originalValidity = WritingOriginalValidity.INCORRECT,
                    category = WritingFeedbackCategory.ERROR
                )
            )
        )
        assertEquals(1, changes.size)
        assertEquals("s Wetters", changes[0].changedSpanDe)
        assertTrue(changes[0].formalDe.contains(changes[0].changedSpanDe))
    }

    @Test
    fun `revision progress is a bounded fraction`() {
        assertEquals(0f, revisionProgress(emptySet(), 5))
        assertEquals(0.4f, revisionProgress(setOf("grammar", "coherence"), 5))
        assertEquals(1f, revisionProgress(setOf("a", "b", "c", "d", "e"), 5))
        assertEquals(0f, revisionProgress(emptySet(), 0))
    }

    @Test
    fun `prompt factory builds four blocks in order with collocations as evidence`() {
        val data = writingStructureFromPrompt(prompt())
        assertEquals(
            listOf(ArgumentBlockKind.INTRODUCTION, ArgumentBlockKind.ARGUMENT, ArgumentBlockKind.EVIDENCE, ArgumentBlockKind.CONCLUSION),
            data.blocks.map { it.kind }
        )
        assertEquals("Homeoffice", data.topicDe)
        assertEquals("formell", data.requiredRegisterDe)
        assertEquals(150, data.minWords)
        assertTrue(data.blocks[2].promptDe.contains("angesichts der Lage"))
        assertTrue("Cohesion markers are never invented from a prompt", data.cohesionMarkers.isEmpty())
        assertEquals(5, data.dimensions.size)
        assertTrue(data.dimensions.all { it.scorePercent == null })
    }

    @Test
    fun `production-prompt factory keeps instruction and objective as block prompts`() {
        val production = AdaptiveProductionPrompt(
            promptId = "auth_m_1_5", promptIndex = 5, skill = C1SkillDomain.WRITING,
            titleDe = "Die eigene Antwort präzisieren",
            contextDe = "Die ursprüngliche Antwort und die Bewertung werden eingeblendet.",
            instructionDe = "Überarbeite deine vorherige Antwort anhand der Bewertung.",
            targetObjectiveDe = "Eine bewertete Erstfassung gezielt reformulieren.",
            sourceResourceTitle = "Klima und Energie"
        )
        val data = writingStructureFromProductionPrompt(production)
        assertEquals("Die eigene Antwort präzisieren", data.topicDe)
        assertEquals("Überarbeite deine vorherige Antwort anhand der Bewertung.", data.blocks[1].promptDe)
        assertEquals("Eine bewertete Erstfassung gezielt reformulieren.", data.blocks[2].promptDe)
        assertEquals(0, data.minWords)
    }

    @Test
    fun `diagnostic result feeds register changes and dimension scores`() {
        val diagnostic = WritingDiagnosticResult(
            estimatedLevel = "C1", c1Score = 72, upgradedText = "…",
            diagnosticFeedback = "Gut strukturiert.",
            detectedArchetypes = emptyList(),
            transformations = listOf(
                WritingTransformation(
                    "wegen dem", "wegen des", "Kasus", "Genitiv.",
                    WritingOriginalValidity.INCORRECT, WritingFeedbackCategory.ERROR
                )
            ),
            dimensionScores = mapOf("grammar" to 78, "naturalness" to 66),
            confidence = 0.8f
        )
        val changes = registerChangesFromTransformations(diagnostic.transformations)
        assertEquals(1, changes.size)
        val dimensions = rubricDimensionsFromScores(diagnostic.dimensionScores)
        assertEquals(78, dimensions.first { it.id == "grammar" }.scorePercent)
        assertEquals(66, dimensions.first { it.id == "naturalness" }.scorePercent)
        assertEquals("c1-assessment-rubric-v2", diagnostic.rubricVersion)
    }
}
