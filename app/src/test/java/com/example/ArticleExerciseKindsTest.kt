package com.example

import com.example.domain.engine.*

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Connector, word-order and preposition exercises plus the mixed extract (8 Dec 2026). Written, not run in this workspace. */
class ArticleExerciseKindsTest {
    private val connectorSentences = listOf(
        "Die Stadt investiert weiter in den Ausbau der Radwege, obwohl die Haushaltslage seit Jahren angespannt bleibt.",
        "Trotzdem entschied sich die Mehrheit der Bürger am Ende für den Bau der neuen Brücke über den Fluss.",
        "Der Bürgermeister sprach lange mit den Anwohnern, damit alle Fragen vor der Abstimmung geklärt werden konnten."
    )
    private val orderSentences = listOf(
        "Nach Ansicht vieler Fachleute bleibt die Möglichkeit einer Einigung bestehen, wenn die Bedeutung der Forschung anerkannt wird.",
        "Die Stadt plant mehrere neue Radwege, die im nächsten Jahr gebaut werden sollen, damit mehr Menschen aufs Rad umsteigen."
    )
    private val prepSentences = listOf(
        "Der Verein arbeitet seit dem Frühjahr mit einem neuen Konzept an der Entwicklung des Quartiers.",
        "Die Gemeinde stimmte gegen das Projekt und ohne eine klare Mehrheit für den Antrag."
    )

    @Test fun connectorGapsKeepClassAndSyntaxLogic() {
        val ex = ClauseExerciseGenerators.connector(connectorSentences, max = 5, seed = 1)
        assertEquals(3, ex.size)
        ex.forEach { e ->
            assertEquals(ArticleExerciseKind.CONNECTOR, e.kind)
            assertEquals(4, e.options.toSet().size)
            assertEquals(e.answer, e.options[e.answerIndex])
            assertEquals(e.sentence, e.gapSentence.replace("_____", e.answer))
            val answer = ClauseExerciseGenerators.CONNECTORS.single { it.word == e.answer.lowercase() }
            e.options.filter { it != e.answer }.forEach { w ->
                val c = ClauseExerciseGenerators.CONNECTORS.single { it.word == w.lowercase() }
                assertEquals("same syntax type", answer.syntax, c.syntax)
                assertNotEquals("different logical class", answer.cls, c.cls)
                assertEquals("same capitalisation", e.answer.first().isUpperCase(), w.first().isUpperCase())
            }
        }
    }

    @Test fun connectorRejectsAmbiguousOrMisplacedCandidates() {
        val two = "Obwohl es regnete, gingen alle nach draußen, weil die Sonne am Nachmittag wieder durch die Wolken kam."
        val adverbMidSentence = "Die Mehrheit der Bürger entschied sich am Ende trotzdem für den Bau der neuen Brücke über den Fluss."
        val preposition = "Während des gesamten Sommers blieb die Bibliothek wegen der Bauarbeiten für alle Besucher geschlossen."
        val pronoun = "Damit hatte in der Stadt niemand gerechnet, als die Entscheidung am Freitag bekannt wurde."
        assertTrue(ClauseExerciseGenerators.connector(listOf(two, adverbMidSentence, preposition, pronoun), 5, 0).isEmpty())
    }

    @Test fun wordOrderChunksRebuildTheSentenceAndDifferFromTheOriginalOrder() {
        val ex = ClauseExerciseGenerators.wordOrder(orderSentences, max = 5, seed = 3)
        assertEquals(2, ex.size)
        ex.forEach { e ->
            assertEquals(ArticleExerciseKind.WORD_ORDER, e.kind)
            assertEquals(-1, e.answerIndex)
            assertEquals(e.sentence, e.correctOrder.joinToString(" ") { e.options[it] })
            assertNotEquals(e.sentence, e.options.joinToString(" "))
            assertTrue(e.options.size in 2..3)
        }
    }

    @Test fun wordOrderRejectsUnsafeSentences() {
        assertNull("4 chunks", ClauseExerciseGenerators.chunksOf("Die Stadt plant mehrere neue Radwege, die im nächsten Jahr gebaut werden, damit mehr Menschen umsteigen, weil das Klima leidet."))
        assertNull("quote", ClauseExerciseGenerators.chunksOf("Die Stadt plant mehrere neue Radwege, die „im nächsten Jahr“ gebaut werden sollen, weil es dringend ist."))
        assertNull("capital noun chunk", ClauseExerciseGenerators.chunksOf("Die Stadt plant mehrere neue Radwege und Straßen, Brücken sollen später folgen, sagte der Sprecher."))
        assertNull("no comma", ClauseExerciseGenerators.chunksOf("Die Stadt plant mehrere neue Radwege für die Menschen im nächsten Jahr."))
        assertNull("one-word chunk", ClauseExerciseGenerators.chunksOf("Die Stadt plant mehrere neue Radwege für die Menschen, ja, im nächsten Jahr."))
    }

    @Test fun prepositionGapsOfferOnlyTheOtherCaseAsDistractors() {
        val dative = setOf("aus", "bei", "mit", "nach", "seit", "von", "zu")
        val ex = ClauseExerciseGenerators.preposition(prepSentences, max = 5, seed = 2)
        assertEquals(2, ex.size)
        ex.forEach { e ->
            assertEquals(ArticleExerciseKind.PREPOSITION, e.kind)
            assertEquals(4, e.options.toSet().size)
            assertEquals(e.answer, e.options[e.answerIndex])
            assertEquals(e.sentence, e.gapSentence.replace("_____", e.answer))
            val answerIsDative = e.answer.lowercase() in dative
            e.options.filter { it != e.answer }.forEach { assertEquals(!answerIsDative, it.lowercase() in dative) }
        }
    }

    @Test fun extractInterleavesKindsInGivenOrderUsesEachSentenceOnceAndIsDeterministic() {
        val paragraphs = connectorSentences + orderSentences + prepSentences
        val kinds = linkedSetOf(ArticleExerciseKind.WORD_ORDER, ArticleExerciseKind.CONNECTOR, ArticleExerciseKind.PREPOSITION)
        val a = ArticleExerciseExtractor.extract(paragraphs, emptyMap(), kinds, max = 6, seed = 11)
        assertEquals(a, ArticleExerciseExtractor.extract(paragraphs, emptyMap(), kinds, max = 6, seed = 11))
        assertEquals(ArticleExerciseKind.WORD_ORDER, a.first().kind)
        assertEquals(a.size, a.map { it.sentence }.toSet().size)
        assertTrue(a.map { it.kind }.toSet().size >= 2)
        assertEquals(2, ArticleExerciseExtractor.extract(paragraphs, emptyMap(), kinds, max = 2, seed = 11).size)
        assertEquals(a, ArticleExerciseExtractor.extract(paragraphs.joinToString("\n"), emptyMap(), kinds, max = 6, seed = 11))
    }

    @Test fun defaultKindsKeepTheOldGapBehaviour() {
        val words = listOf("Regierung", "Entscheidung", "Gesellschaft", "Wirtschaft", "Verantwortung", "Entwicklung", "Möglichkeit", "Bedeutung", "Forschung", "Gemeinde")
        val ranks = words.mapIndexed { i, w -> w.lowercase() to 1_000 + i * 100 }.toMap() +
            mapOf("diskutiert" to 2_000, "beschlossen" to 2_100, "erwartet" to 2_200, "veröffentlicht" to 7_800)
        val paragraphs = listOf(
            "Die Regierung hat die Entscheidung gestern lange diskutiert und am Abend beschlossen. Die Gesellschaft erwartet von der Wirtschaft mehr Verantwortung für die Entwicklung.",
            "Nach Ansicht vieler Fachleute bleibt die Möglichkeit einer Einigung bestehen, wenn die Bedeutung der Forschung anerkannt wird. Die Gemeinde hat die Ergebnisse veröffentlicht und weiter erwartet."
        )
        val old = ArticleExerciseExtractor.gapExercises(paragraphs, ranks, max = 3, seed = 5)
        assertEquals(old, ArticleExerciseExtractor.extract(paragraphs, ranks, max = 3, seed = 5))
        assertTrue(old.all { it.kind == ArticleExerciseKind.GAP })
        assertFalse(old.isEmpty())
    }

    @Test fun noCandidatesGivesAnEmptyList() {
        assertTrue(ArticleExerciseExtractor.extract(listOf("Kurz. Zu kurz."), emptyMap(), ArticleExerciseKind.values().toSet()).isEmpty())
    }
}
