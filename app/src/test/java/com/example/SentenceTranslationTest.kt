package com.example

import com.example.ai.AdaptiveGeminiJsonClient
import com.example.domain.vocabulary.SentenceTranslator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SentenceTranslationTest {
    private class FakeClient(private val response: String) : AdaptiveGeminiJsonClient {
        override suspend fun generate(prompt: String): String = response
    }

    @Test
    fun returnsTranslationFromJsonAnswer() = runTest {
        val translator = SentenceTranslator(FakeClient("""{"translation":"The court decides tomorrow."}"""))
        val result = translator.translate("Das Gericht entscheidet morgen.")
        assertEquals("The court decides tomorrow.", result.getOrThrow())
    }

    @Test
    fun rejectsEmptyAndOversizedSentencesBeforeCallingTheModel() = runTest {
        val translator = SentenceTranslator(FakeClient("""{"translation":"x"}"""))
        assertTrue(translator.translate("").isFailure)
        assertTrue(translator.translate("a".repeat(601)).isFailure)
    }

    @Test
    fun treatsBlankModelAnswerAsFailure() = runTest {
        val translator = SentenceTranslator(FakeClient("""{"translation":"  "}"""))
        assertTrue(translator.translate("Das Gericht entscheidet morgen.").isFailure)
    }
}
