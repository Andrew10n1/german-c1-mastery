package com.example

import com.example.ai.AIRequest
import com.example.ai.GeminiAIProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class AIProviderTest {

    @Test
    fun `generate returns structured response and estimates tokens`() = runTest {
        val provider = GeminiAIProvider(generateJson = { _, _, _, _ -> "{\"ok\":true}" })
        val response = provider.generate(AIRequest(prompt = "Ein C1 Testprompt."))
        assertEquals("{\"ok\":true}", response.text)
        assertTrue(response.estimatedInputTokens > 0)
        assertTrue(response.estimatedOutputTokens > 0)
        assertEquals(response.estimatedTotalTokens.toLong(), provider.estimatedTokensConsumed)
    }

    @Test
    fun `retries a transient failure then succeeds`() = runTest {
        var calls = 0
        val provider = GeminiAIProvider(generateJson = { _, _, _, _ ->
            calls++
            if (calls == 1) throw IOException("transient") else "{\"ok\":true}"
        })
        val response = provider.generate(AIRequest(prompt = "prompt", maxRetries = 2))
        assertEquals("{\"ok\":true}", response.text)
        assertEquals(2, calls)
    }

    @Test
    fun `gives up after exhausting bounded retries`() = runTest {
        var calls = 0
        val provider = GeminiAIProvider(generateJson = { _, _, _, _ ->
            calls++
            throw IOException("always fails")
        })
        assertThrows(IOException::class.java) {
            kotlinx.coroutines.runBlocking {
                provider.generate(AIRequest(prompt = "prompt", maxRetries = 1))
            }
        }
        // 1 initial attempt + 1 retry = 2 calls.
        assertEquals(2, calls)
    }

    @Test
    fun `cancellation is propagated and never retried`() = runTest {
        var calls = 0
        val provider = GeminiAIProvider(generateJson = { _, _, _, _ ->
            calls++
            throw CancellationException("cancelled")
        })
        assertThrows(CancellationException::class.java) {
            kotlinx.coroutines.runBlocking {
                provider.generate(AIRequest(prompt = "prompt", maxRetries = 3))
            }
        }
        assertEquals(1, calls)
    }

    @Test
    fun `blank prompt is rejected before any call`() = runTest {
        var calls = 0
        val provider = GeminiAIProvider(generateJson = { _, _, _, _ ->
            calls++
            "{}"
        })
        assertThrows(IllegalArgumentException::class.java) {
            kotlinx.coroutines.runBlocking {
                provider.generate(AIRequest(prompt = "   "))
            }
        }
        assertEquals(0, calls)
    }
}
