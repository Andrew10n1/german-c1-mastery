package com.example

import com.example.ai.AIRequest
import com.example.ai.GeminiAIProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * AI network-condition contract (QA plan §5.4, mocked-transport part): slow,
 * broken and rate-limited transports are handled states, never crashes, hangs
 * or swallowed cancellations. The transport is the generateJson lambda, so no
 * real network is touched. Live-call sanity checks against the real endpoint
 * are a separate manual pass, not part of the unit suite.
 */
class AINetworkConditionTest {

    @Test
    fun `a blank response is rejected and retried, not accepted as output`() = runTest {
        var calls = 0
        val provider = GeminiAIProvider(generateJson = { _, _, _, _ ->
            calls++
            if (calls == 1) "   " else "{\"ok\":true}"
        })
        val response = provider.generate(AIRequest(prompt = "prompt", maxRetries = 2))
        assertEquals(2, calls)
        assertEquals("{\"ok\":true}", response.text)
    }

    @Test
    fun `a persistently blank transport exhausts retries as an IOException`() = runTest {
        var calls = 0
        val provider = GeminiAIProvider(generateJson = { _, _, _, _ ->
            calls++
            ""
        })
        assertThrows(IOException::class.java) {
            kotlinx.coroutines.runBlocking {
                provider.generate(AIRequest(prompt = "prompt", maxRetries = 1))
            }
        }
        assertEquals(2, calls)
    }

    @Test
    fun `malformed output failing validation is retried and a valid retry succeeds`() = runTest {
        var calls = 0
        val provider = GeminiAIProvider(generateJson = { _, _, _, _ ->
            calls++
            if (calls == 1) "That is not JSON at all." else "{\"verdict\":\"FLAG\"}"
        })
        val response = provider.generate(
            AIRequest(
                prompt = "prompt",
                maxRetries = 2,
                validate = { it.trim().startsWith("{") }
            )
        )
        assertEquals(2, calls)
        assertEquals("{\"verdict\":\"FLAG\"}", response.text)
    }

    @Test
    fun `persistently malformed output fails validation exhaustively`() = runTest {
        var calls = 0
        val provider = GeminiAIProvider(generateJson = { _, _, _, _ ->
            calls++
            "<html>gateway error page</html>"
        })
        assertThrows(IOException::class.java) {
            kotlinx.coroutines.runBlocking {
                provider.generate(
                    AIRequest(prompt = "prompt", maxRetries = 2, validate = { it.trim().startsWith("{") })
                )
            }
        }
        assertEquals(3, calls)
    }

    @Test
    fun `a rate-limited response honours its Retry-After hint before retrying`() = runTest {
        var calls = 0
        val provider = GeminiAIProvider(generateJson = { _, _, _, _ ->
            calls++
            if (calls == 1) throw IOException("HTTP 429 retry-after: 2 slow down") else "{\"ok\":true}"
        })
        val response = provider.generate(AIRequest(prompt = "prompt", maxRetries = 2))
        assertEquals(2, calls)
        assertEquals("{\"ok\":true}", response.text)
        // The hinted 2 s wait is spent (virtual time) instead of instant retry.
        assertTrue(
            "expected the Retry-After delay to be applied, virtual clock at ${testScheduler.currentTime} ms",
            testScheduler.currentTime >= 2_000L
        )
    }

    @Test
    fun `an oversized Retry-After hint is capped at eight seconds`() = runTest {
        var calls = 0
        val provider = GeminiAIProvider(generateJson = { _, _, _, _ ->
            calls++
            if (calls == 1) throw IOException("HTTP 429 retry-after: 3600") else "{\"ok\":true}"
        })
        provider.generate(AIRequest(prompt = "prompt", maxRetries = 2))
        assertEquals(2, calls)
        assertTrue(
            "wait should be capped at 8 s, virtual clock at ${testScheduler.currentTime} ms",
            testScheduler.currentTime in 8_000L..9_000L
        )
    }

    @Test
    fun `a persistently rate-limited transport exhausts bounded retries`() = runTest {
        var calls = 0
        val provider = GeminiAIProvider(generateJson = { _, _, _, _ ->
            calls++
            throw IOException("HTTP 429 quota exceeded")
        })
        val exception = assertThrows(IOException::class.java) {
            kotlinx.coroutines.runBlocking {
                provider.generate(AIRequest(prompt = "prompt", maxRetries = 1))
            }
        }
        assertEquals(2, calls)
        assertTrue(
            "the surfaced error should name the rate limit, was: ${exception.message}",
            exception.message.orEmpty().contains("429")
        )
    }

    @Test
    fun `timeout exhaustion surfaces as an IOException naming the attempts`() = runTest {
        val provider = GeminiAIProvider(generateJson = { _, _, _, _ ->
            kotlinx.coroutines.delay(5_000)
            "{\"ok\":true}"
        })
        val exception = assertThrows(IOException::class.java) {
            kotlinx.coroutines.runBlocking {
                provider.generate(AIRequest(prompt = "prompt", maxRetries = 1, timeoutMillis = 100))
            }
        }
        assertTrue(
            "timeout message should name attempts and timeout, was: ${exception.message}",
            exception.message.orEmpty().contains("2 attempts") &&
                exception.message.orEmpty().contains("100 ms")
        )
    }
}
