package com.example

import com.example.ai.AIRequest
import com.example.ai.GeminiAIProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * AI network-condition contract (QA plan §5.4, mocked-transport part): slow,
 * broken and rate-limited transports are handled states, never crashes, hangs
 * or swallowed cancellations. The transport is the generateJson lambda, so no
 * real network is touched. Live-call sanity checks against the real endpoint
 * are a separate manual pass, not part of the unit suite.
 *
 * Everything here runs inside the [runTest] virtual clock. Do not wrap a call in
 * [kotlinx.coroutines.runBlocking]: that parks the test thread on the real clock
 * for every retry backoff (see [expectIOException]).
 */
class AINetworkConditionTest {

    /**
     * Runs [request] in the caller's coroutine and returns the IOException it must fail with.
     *
     * Called straight from the `runTest` body on purpose. This class used to wrap the
     * same calls in `runBlocking`, which gives the call its own event loop: every retry
     * backoff (400/800/1000 ms) then slept on the *real* clock, the virtual clock stayed
     * at 0, `runTest`'s timeout could no longer interrupt the parked test thread, and on a
     * loaded CI runner a stall became an unbounded wait that only the 150 s hang watchdog
     * could kill. Suspending here keeps the backoff virtual and the test interruptible.
     */
    private suspend fun expectIOException(request: AIRequest, provider: GeminiAIProvider): IOException {
        try {
            provider.generate(request)
        } catch (error: IOException) {
            return error
        }
        throw AssertionError("expected an IOException for '${request.prompt}', but generate() succeeded")
    }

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
        expectIOException(AIRequest(prompt = "prompt", maxRetries = 1), provider)
        assertEquals(2, calls)
        assertEquals("the 400 ms backoff must be spent on the virtual clock", 400L, testScheduler.currentTime)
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
        expectIOException(
            AIRequest(prompt = "prompt", maxRetries = 2, validate = { it.trim().startsWith("{") }),
            provider
        )
        assertEquals(3, calls)
        assertEquals("400 ms + 800 ms of backoff belong to the virtual clock", 1_200L, testScheduler.currentTime)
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
        val exception = expectIOException(AIRequest(prompt = "prompt", maxRetries = 1), provider)
        assertEquals(2, calls)
        assertTrue(
            "the surfaced error should name the rate limit, was: ${exception.message}",
            exception.message.orEmpty().contains("429")
        )
        assertEquals("the 1 s Retry-After wait must be spent on the virtual clock", 1_000L, testScheduler.currentTime)
    }

    @Test
    fun `timeout exhaustion surfaces as an IOException naming the attempts`() = runTest {
        val provider = GeminiAIProvider(generateJson = { _, _, _, _ ->
            kotlinx.coroutines.delay(5_000)
            "{\"ok\":true}"
        })
        val exception = expectIOException(
            AIRequest(prompt = "prompt", maxRetries = 1, timeoutMillis = 100),
            provider
        )
        assertTrue(
            "timeout message should name attempts and timeout, was: ${exception.message}",
            exception.message.orEmpty().contains("2 attempts") &&
                exception.message.orEmpty().contains("100 ms")
        )
        assertEquals(
            "two 100 ms timeouts plus the 400 ms backoff belong to the virtual clock",
            600L,
            testScheduler.currentTime
        )
    }

    /**
     * Regression pin for the CI shard-3 hang: the retry backoff must be scheduled on the
     * [runTest] virtual clock. A nested `runBlocking` spends 1.2 s of real time here,
     * leaves [testScheduler] at 0 ms, and cannot be interrupted when the fork stalls.
     */
    @Test
    fun `exhausting retries never parks the test thread on the real clock`() = runTest {
        var calls = 0
        val provider = GeminiAIProvider(generateJson = { _, _, _, _ ->
            calls++
            throw IOException("transient")
        })
        val startedAtNanos = System.nanoTime()
        expectIOException(AIRequest(prompt = "prompt", maxRetries = 2), provider)
        val realElapsedMs = (System.nanoTime() - startedAtNanos) / 1_000_000
        assertEquals(3, calls)
        assertEquals("400 ms + 800 ms of backoff belong to the virtual clock", 1_200L, testScheduler.currentTime)
        assertTrue(
            "retry exhaustion slept for $realElapsedMs ms of real time; the backoff must stay virtual",
            realElapsedMs < 900L
        )
    }
}
