package com.example

import com.example.domain.engine.ArticleExerciseExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArticleExerciseExtractorTest {
    private val words = listOf("Regierung", "Entscheidung", "Gesellschaft", "Wirtschaft", "Verantwortung", "Entwicklung", "Möglichkeit", "Bedeutung", "Forschung", "Gemeinde")
    private val ranks: Map<String, Int> = words.mapIndexed { i, w -> w.lowercase() to 1_000 + i * 100 }.toMap() +
        mapOf("diskutiert" to 2_000, "beschlossen" to 2_100, "erwartet" to 2_200, "veröffentlicht" to 7_800)
    private val paragraphs = listOf(
        "## Überschrift",
        "Die Regierung hat die Entscheidung gestern lange diskutiert und am Abend beschlossen. Die Gesellschaft erwartet von der Wirtschaft mehr Verantwortung für die Entwicklung.",
        "Nach Ansicht vieler Fachleute bleibt die Möglichkeit einer Einigung bestehen, wenn die Bedeutung der Forschung anerkannt wird. Die Gemeinde hat die Ergebnisse veröffentlicht und weiter erwartet.",
        "Zu kurz."
    )

    @Test fun gapsComeFromRealSentencesWithThreeDistractors() {
        val ex = ArticleExerciseExtractor.gapExercises(paragraphs, ranks, max = 3, seed = 5)
        assertTrue(ex.isNotEmpty())
        ex.forEach { e ->
            assertEquals(4, e.options.size)
            assertEquals(4, e.options.toSet().size)
            assertEquals(e.answer, e.options[e.answerIndex])
            assertTrue("sentence is verbatim", paragraphs.any { it.contains(e.sentence) })
            assertEquals(e.sentence, e.gapSentence.replace("_____", e.answer))
            assertFalse("gap is not the first word", e.gapSentence.startsWith("_____"))
            assertTrue(e.provenanceDe.contains("ohne KI"))
        }
    }

    @Test fun deterministicPerSeedAndSkipsHeadingsAndShortLines() {
        val a = ArticleExerciseExtractor.gapExercises(paragraphs, ranks, seed = 9)
        assertEquals(a, ArticleExerciseExtractor.gapExercises(paragraphs, ranks, seed = 9))
        assertTrue(ArticleExerciseExtractor.sentences(paragraphs).none { it.startsWith("Überschrift") || it == "Zu kurz." })
    }

    @Test fun noExercisesWithoutEnoughMaterial() {
        assertTrue(ArticleExerciseExtractor.gapExercises(listOf("Kurz. Zu kurz."), ranks).isEmpty())
    }

    @Test fun rareWordsComeWithTheirSentence() {
        val w = ArticleExerciseExtractor.rareWords(paragraphs, ranks)
        assertEquals("veröffentlicht", w.first().word)
        assertTrue(w.first().sentence.contains("veröffentlicht"))
    }
}
