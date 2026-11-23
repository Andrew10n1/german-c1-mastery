package com.example

import com.example.ai.AdaptiveGeminiJsonClient
import com.example.ai.GeminiC1Service
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.VisualDiagramType
import org.junit.Assert.*
import org.junit.Test

class LongReadingValidationTest {
    private val service = GeminiC1Service(AdaptiveGeminiJsonClient { error("No network expected") })
    // Deliberately synthetic boundary fixture, never shipped as learning material.
    private fun items(words: Int): List<C1QuizItem> = (0..2).map { i -> C1QuizItem(
        id = "fixture_$i", pillar = C1Pillar.RHETORIK, difficulty = 3,
        archetype = ErrorArchetype.REGISTER_COLLOCATION, promptDe = "Frage $i",
        contextSnippet = List(words) { "Prüfwort" }.joinToString(" "),
        options = listOf("a", "b", "c", "d"), correctIndex = i,
        visualDiagram = VisualDiagramType.ARGUMENT_PYRAMID,
        explanationDe = "Fixture", explanationEn = "Fixture", trapNote = "Fixture"
    ) }
    @Test fun longReadingBoundsRejectTeasersAndOversizedPassages() {
        listOf(600, 900).forEach { service.validateSharedReadingPassage(items(it)) }
        listOf(150, 599, 901).forEach { words ->
            assertThrows(IllegalArgumentException::class.java) { service.validateSharedReadingPassage(items(words)) }
        }
    }
    @Test fun allQuestionsMustReferToExactlyTheSamePassage() {
        val different = items(650).mapIndexed { index, item ->
            if (index == 1) item.copy(contextSnippet = item.contextSnippet + " Zusatz") else item
        }
        assertThrows(IllegalArgumentException::class.java) { service.validateSharedReadingPassage(different) }
    }
}
