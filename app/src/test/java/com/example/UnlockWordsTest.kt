package com.example

import com.example.domain.vocabulary.KnowledgeAnalysis
import com.example.domain.vocabulary.KnowledgeToken
import com.example.domain.vocabulary.UnlockWords
import com.example.domain.vocabulary.WordStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnlockWordsTest {

    private fun analysis(vararg tokens: KnowledgeToken) =
        KnowledgeAnalysis(listOf(tokens.toList()), 0, 0, 0, tokens.count { it.status == WordStatus.UNKNOWN }, 0)

    private fun tok(word: String, status: WordStatus = WordStatus.UNKNOWN) =
        KnowledgeToken(word, 0, word.length, status)

    @Test fun mostFrequentUnknownComesFirstAndUnrankedSortsLast() {
        val ranks = mapOf("zeitgeist" to 4200, "abhandlung" to 9100)
        val a = analysis(tok("Abhandlung"), tok("Zeitgeist"), tok("Soundso"))
        val out = UnlockWords.nextWords(a, { ranks[it] ?: Int.MAX_VALUE })
        assertEquals(listOf("Zeitgeist", "Abhandlung", "Soundso"), out.map { it.display })
        assertEquals(Int.MAX_VALUE, out.last().rank)
    }

    @Test fun learnedAndAssumedKnownWordsAreNotSuggested() {
        val a = analysis(
            tok("Haus", WordStatus.LEARNED),
            tok("gefunden", WordStatus.LEARNING),
            tok("schnell", WordStatus.ASSUMED_KNOWN),
            tok("Zeitgeist")
        )
        val out = UnlockWords.nextWords(a, { Int.MAX_VALUE })
        assertEquals(listOf("Zeitgeist"), out.map { it.display })
    }

    @Test fun repeatsAreCountedAndDedupedCaseInsensitively() {
        val a = analysis(tok("Zeitgeist"), tok("zeitgeist"), tok("Abhandlung"))
        val out = UnlockWords.nextWords(a, { Int.MAX_VALUE })
        assertEquals(2, out.size)
        assertEquals(2, out.first { it.key == "zeitgeist" }.occurrences)
    }

    @Test fun knownTextYieldsNoSuggestionsAndMaxCapsTheList() {
        assertTrue(UnlockWords.nextWords(KnowledgeAnalysis.EMPTY, { 1 }).isEmpty())
        val many = (1..8).map { tok("wort$it") }
        assertEquals(5, UnlockWords.nextWords(analysis(*many.toTypedArray()), { 1 }).size)
        assertEquals(0, UnlockWords.nextWords(analysis(*many.toTypedArray()), { 1 }, max = 0).size)
    }
}
