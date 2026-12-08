package com.example

import com.example.ai.GeminiApiClient
import com.example.ai.GeminiApiException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * Phase 5 offline/provider-failure contract: the network fallback chain must
 * fail over only on retriable provider states (503, 429), propagate every
 * other failure immediately, and end in an IOException (never a cancellation)
 * when the whole chain is down — so offline behavior is a handled failure
 * state, not a crash or a hang.
 */
class GeminiApiFallbackChainTest {

    @Test
    fun `falls over to the fallback model on 503 and 429`() = runBlocking {
        val tried = mutableListOf<String>()
        val result = GeminiApiClient.withTextFallback { model ->
            tried.add(model)
            if (model == GeminiApiClient.TEXT_MODEL) throw GeminiApiException(503, "overloaded")
            "ok:${model}"
        }
        assertEquals(listOf(GeminiApiClient.TEXT_MODEL, GeminiApiClient.TEXT_MODEL_FALLBACK), tried)
        assertTrue(result.startsWith("ok:${GeminiApiClient.TEXT_MODEL_FALLBACK}"))
    }

    @Test
    fun `a 429 on the primary is retried on the fallback model`() = runBlocking {
        val tried = mutableListOf<String>()
        val result = GeminiApiClient.withTextFallback { model ->
            tried.add(model)
            if (model == GeminiApiClient.TEXT_MODEL) throw GeminiApiException(429, "rate limited")
            "ok"
        }
        assertEquals(2, tried.size)
        assertEquals("ok", result)
    }

    @Test
    fun `a non-retriable status propagates immediately without trying the fallback`() = runBlocking {
        val tried = mutableListOf<String>()
        assertThrows(GeminiApiException::class.java) {
            runBlocking {
                GeminiApiClient.withTextFallback { model ->
                    tried.add(model)
                    throw GeminiApiException(401, "bad key")
                }
            }
        }
        assertEquals(listOf(GeminiApiClient.TEXT_MODEL), tried)
    }

    @Test
    fun `exhausting the chain throws the last provider error as an IOException`() = runBlocking {
        val exception = assertThrows(IOException::class.java) {
            runBlocking {
                GeminiApiClient.withTextFallback { throw GeminiApiException(503, "down") }
            }
        }
        assertTrue(exception.message!!.contains("down"))
    }

    @Test
    fun `a caller cancellation is never swallowed by the chain`() {
        assertThrows(kotlinx.coroutines.CancellationException::class.java) {
            runBlocking {
                GeminiApiClient.withTextFallback { throw kotlinx.coroutines.CancellationException("caller cancelled") }
            }
        }
    }

    @Test
    fun `a rate limit on both flash models reaches the lite model`() = runBlocking {
        val tried = mutableListOf<String>()
        val result = GeminiApiClient.withTextFallback { model ->
            tried.add(model)
            if (model != GeminiApiClient.TEXT_MODEL_LITE) throw GeminiApiException(429, "rate limited")
            "ok"
        }
        assertEquals(listOf(GeminiApiClient.TEXT_MODEL, GeminiApiClient.TEXT_MODEL_FALLBACK, GeminiApiClient.TEXT_MODEL_LITE), tried)
        assertEquals("ok", result)
    }

    @Test
    fun `an unknown lite model id keeps the earlier rate limit error`() {
        val e = assertThrows(GeminiApiException::class.java) {
            runBlocking {
                GeminiApiClient.withTextFallback { model ->
                    if (model == GeminiApiClient.TEXT_MODEL_LITE) throw GeminiApiException(404, "model not found")
                    throw GeminiApiException(429, "rate limited")
                }
            }
        }
        assertEquals(429, e.statusCode)
    }
}
