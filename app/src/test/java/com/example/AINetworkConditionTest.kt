package com.example

import com.example.ai.AIRequest
import com.example.ai.AdaptiveGeminiJsonClient
import com.example.ai.AiCallState
import com.example.ai.AiFailureKind
import com.example.ai.GeminiAIProvider
import com.example.ai.GeminiC1Service
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Rule
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

/**
 * AI network-condition contract (QA plan §5.4, mocked-transport part): slow,
 * broken and rate-limited transports are handled states, never crashes, hangs
 * or swallowed cancellations. The transport is the generateJson lambda, so no
 * real network is touched. Live-call sanity checks against the real endpoint
 * are a separate manual pass, not part of the unit suite.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AINetworkConditionTest {
    @get:Rule(order = 0) val watchdog = HangWatchdogRule(60) // fail fast with HANGDUMP instead of freezing the shard (residual fork freeze, 10 Dec 2026)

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

    // ---------------------------------------------------------------
    // Track F (6 Dec 2026): every Gemini-backed surface takes its outcome
    // from the shared AiCallState wrapper. A failed call must surface as an
    // honest error state with real German text — never as fabricated
    // guidance, a stuck spinner or silently swallowed content.
    // ---------------------------------------------------------------

    private fun serviceWith(client: AdaptiveGeminiJsonClient) = GeminiC1Service(client)

    private val coachUnavailableDe =
        "Der KI-Coach ist gerade nicht erreichbar. Versuch es gleich nochmal."
    private val speakingUnavailableDe =
        "Das hat gerade nicht geklappt. Versuch es gleich nochmal."

    @Test
    fun `coach naturalness failure surfaces an honest error state instead of guidance`() = runTest {
        val service = serviceWith(AdaptiveGeminiJsonClient { throw IOException("connection reset") })

        val state = service.runCall(coachUnavailableDe) {
            service.coachNaturalness(
                utterance = "Ich würde sagen, dass der Prozess optimiert werden muss.",
                contextDe = "Bewerbungsgespräch",
                diagnosticBriefing = ""
            )
        }

        assertTrue("coach failure must not become a success: $state", state is AiCallState.Error)
        val failure = (state as AiCallState.Error).failure
        assertEquals(AiFailureKind.UNAVAILABLE, failure.kind)
        assertEquals(coachUnavailableDe, failure.messageDe)
        assertTrue("a failed coach call stays retryable", failure.retryable)
        assertTrue(
            "technical exception text must not leak to the learner, was: ${failure.messageDe}",
            !failure.messageDe.contains("connection reset") && !failure.messageDe.contains("Exception")
        )
        assertTrue(
            "the raw cause stays available for the diagnostics journal",
            failure.technicalDetail.orEmpty().contains("connection reset")
        )
    }

    @Test
    fun `situation speaking failure surfaces an honest error state instead of feedback`() = runTest {
        val service = serviceWith(AdaptiveGeminiJsonClient { throw IOException("timeout talking to provider") })

        val state = service.runCall(speakingUnavailableDe) {
            service.evaluateSituationTurn(
                scenarioTitle = "Gehaltsverhandlung",
                partnerPrompt = "Was stellen Sie sich vor?",
                objective = "Eine begründete Forderung nennen",
                userReply = "Ich stelle mir ein Gehalt im oberen Bereich der Bandbreite vor.",
                contextTrackLabel = "Arbeit"
            )
        }

        assertTrue("situation failure must not become a success: $state", state is AiCallState.Error)
        val failure = (state as AiCallState.Error).failure
        assertEquals(speakingUnavailableDe, failure.messageDe)
        assertTrue(failure.retryable)
    }

    @Test
    fun `spontaneous speaking failure surfaces an honest error state instead of an evaluation`() = runTest {
        val service = serviceWith(AdaptiveGeminiJsonClient { throw IOException("no route to host") })

        val state = service.runCall(speakingUnavailableDe) {
            service.evaluateSpontaneousCounterpart(
                exerciseTitle = "Widerspruch formulieren",
                subRegister = "formell",
                speakingPrompt = "Widersprechen Sie höflich.",
                interactionTwist = "Die Gegenseite bleibt hartnäckig.",
                userReply = "Ich sehe das anders, und zwar aus folgendem Grund."
            )
        }

        assertTrue("spontaneous failure must not become a success: $state", state is AiCallState.Error)
        val failure = (state as AiCallState.Error).failure
        assertEquals(speakingUnavailableDe, failure.messageDe)
        assertFalse("an error state carries no evaluation payload", failure.messageDe.isBlank())
    }

    @Test
    fun `unusable model output is rejected honestly instead of scored`() = runTest {
        // The provider answers, but the payload has none of the required
        // fields: this must end as OUTPUT_REJECTED, not as a zero score.
        val service = serviceWith(AdaptiveGeminiJsonClient { "{}" })

        val state = service.runCall(speakingUnavailableDe) {
            service.evaluateSituationTurn(
                scenarioTitle = "Gehaltsverhandlung",
                partnerPrompt = "Was stellen Sie sich vor?",
                objective = "Eine begründete Forderung nennen",
                userReply = "Ich stelle mir ein Gehalt im oberen Bereich der Bandbreite vor.",
                contextTrackLabel = "Arbeit"
            )
        }

        assertTrue("malformed output must not be scored: $state", state is AiCallState.Error)
        assertEquals(AiFailureKind.OUTPUT_REJECTED, (state as AiCallState.Error).failure.kind)
        assertEquals(
            com.example.ai.AiFailure.REJECTED_MESSAGE_DE,
            state.failure.messageDe
        )
    }

    @Test
    fun `a timed out call maps to the timeout state, not to unavailable`() = runTest {
        val service = serviceWith(AdaptiveGeminiJsonClient { throw IOException("irrelevant") })

        // A real timeout: virtual time jumps past the budget inside runTest.
        val state = service.runCall<Unit>(speakingUnavailableDe) {
            kotlinx.coroutines.withTimeout(1) { kotlinx.coroutines.delay(1_000) }
            Result.success(Unit)
        }

        assertTrue("timeout must be an error state: $state", state is AiCallState.Error)
        assertEquals(AiFailureKind.TIMEOUT, (state as AiCallState.Error).failure.kind)
        assertEquals(com.example.ai.AiFailure.TIMEOUT_MESSAGE_DE, state.failure.messageDe)
    }

    @Test
    fun `cancellation is rethrown so a superseded request never renders as an error`() {
        val service = serviceWith(AdaptiveGeminiJsonClient { throw IOException("irrelevant") })

        assertThrows(CancellationException::class.java) {
            kotlinx.coroutines.runBlocking {
                service.runCall<Unit>(speakingUnavailableDe) { throw CancellationException("superseded") }
            }
        }
    }
}
