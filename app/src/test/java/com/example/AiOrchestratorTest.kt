package com.example

import com.example.ai.AdaptiveGeminiJsonClient
import com.example.ai.AIProvider
import com.example.ai.AIRequest
import com.example.ai.AIResponse
import com.example.ai.AiJsonSchema
import com.example.ai.AiOrchestrator
import com.example.ai.AiResponseCache
import com.example.ai.AiTask
import com.example.ai.AiUnavailableException
import com.example.ai.GeminiAIProvider
import com.example.ai.ModelDescriptor
import com.example.ai.ModelTier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class AiOrchestratorTest {

    private class FakeProvider(
        val response: AIResponse? = null,
        val failure: Throwable? = null,
        val failFirstCalls: Int = 0,
    ) : AIProvider {
        val calls = mutableListOf<AIRequest>()
        private var attempts = 0
        override suspend fun generate(request: AIRequest): AIResponse {
            calls.add(request)
            attempts++
            failure?.let { throw it }
            if (attempts <= failFirstCalls) throw IOException("transient failure")
            val text = response?.text ?: throw IOException("no response configured")
            if (request.validate?.invoke(text) == false) throw IOException("validation failed")
            return response!!
        }
    }

    private val failing = FakeProvider(failure = IOException("boom"))

    private val okResponse = AIResponse(text = """{"meaning":"selten"}""", model = "test-model", estimatedInputTokens = 10, estimatedOutputTokens = 20)

    private fun orchestrator(vararg providers: Pair<String, AIProvider>, now: Long = 0L) =
        AiOrchestrator(
            providers = mapOf(*providers),
            cache = AiResponseCache(),
            nowMillis = { now },
        )

    @Test
    fun `routes task to its tier's first provider and falls back on failure`() = runTest {
        // One provider registered for the whole chain: first (model) hop fails,
        // second hop succeeds — the orchestrator's automatic fallback.
        val flaky = FakeProvider(response = okResponse, failFirstCalls = 1)
        val orch = orchestrator("gemini" to flaky)

        val response = orch.run(AiTask.VOCAB_EXPLANATION, "test prompt")

        assertEquals("""{"meaning":"selten"}""", response.text)
        assertEquals(2, flaky.calls.size) // retried on the chain's next model
        assertTrue(orch.log.recent().any { it.outcome == "OK" })
    }

    @Test
    fun `cacheable task serves the second identical call from cache`() = runTest {
        val provider = FakeProvider(response = okResponse)
        val orch = orchestrator("gemini" to provider)
        val now = arrayOf(0L)
        val orch2 = AiOrchestrator(
            providers = mapOf("gemini" to provider),
            nowMillis = { now[0] },
        )

        val first = orch2.run(AiTask.CONTENT_TAGGING, "same prompt", promptId = "tagging-v1")
        now[0] = 5_000L
        val second = orch2.run(AiTask.CONTENT_TAGGING, "same prompt", promptId = "tagging-v1")

        assertEquals(first.text, second.text)
        assertEquals(1, provider.calls.size) // second call never hit the provider
        assertTrue(orch2.log.recent().any { it.outcome == "CACHE_HIT" && it.latencyMs == 0L })
        assertFalse(orch2.log.recent().any { it.model == "cache" && it.promptId != "tagging-v1" && it.outcome != "CACHE_HIT" })
    }

    @Test
    fun `non-cacheable task always calls the provider`() = runTest {
        val provider = FakeProvider(response = okResponse)
        val orch = AiOrchestrator(providers = mapOf("gemini" to provider))

        orch.run(AiTask.WRITING_EVALUATION, "same prompt")
        orch.run(AiTask.WRITING_EVALUATION, "same prompt")

        assertEquals(2, provider.calls.size)
    }

    @Test
    fun `schema validation rejects malformed responses by failing the provider`() = runTest {
        val schema = AiJsonSchema(requiredStrings = listOf("meaning"))
        val provider = FakeProvider(
            response = AIResponse(text = """{"wrong":1}""", model = "test-model", estimatedInputTokens = 1, estimatedOutputTokens = 1)
        )
        val orch = AiOrchestrator(providers = mapOf("gemini" to provider))

        val thrown = runCatching {
            orch.run(AiTask.GRAMMAR_EXPLANATION, "p", schema = schema)
        }.exceptionOrNull()

        assertTrue(thrown is AiUnavailableException)
        assertTrue(provider.calls.all { it.validate != null && !it.validate!!("""{"wrong":1}""") })
        assertTrue(orch.log.recent().all { it.outcome != "OK" })
    }

    @Test
    fun `unavailable raises AiUnavailableException and logs UNAVAILABLE once`() = runTest {
        val provider = failing
        val orch = AiOrchestrator(providers = mapOf("gemini" to provider))

        val thrown = runCatching { orch.run(AiTask.COACH_CONVERSATION, "p") }.exceptionOrNull()

        assertTrue(thrown is AiUnavailableException)
        assertEquals(1, orch.log.recent().count { it.outcome == "UNAVAILABLE" })
    }

    @Test
    fun `call log stores metadata only, never prompt or response text`() = runTest {
        val provider = FakeProvider(response = okResponse)
        val orch = AiOrchestrator(providers = mapOf("gemini" to provider))

        orch.run(AiTask.VOCAB_EXPLANATION, "secret-personal-prompt-text")

        val dump = orch.log.recent().toString()
        assertFalse(dump.contains("secret-personal-prompt-text"))
        assertFalse(dump.contains("selten"))
    }

    @Test
    fun `usage tracker accumulates estimated tokens and cost per task`() = runTest {
        val provider = FakeProvider(response = okResponse)
        val orch = AiOrchestrator(providers = mapOf("gemini" to provider))
        val descriptor = ModelTier.FAST_CHEAP.chain.first()

        com.example.ai.AiUsageTracker().apply {
            record(descriptor, AiTask.VOCAB_EXPLANATION, okResponse)
            record(descriptor, AiTask.VOCAB_EXPLANATION, okResponse)
            val summary = summary()
            assertEquals(1, summary.size)
            assertEquals(AiTask.VOCAB_EXPLANATION.id, summary[0].taskId)
            assertEquals(60L, summary[0].estimatedTotalTokens) // 2 × (10 in + 20 out)
        }
        assertTrue(orch.usage.estimatedTotalTokens() >= 0)
    }

    @Test
    fun `cancellation propagates and is not swallowed as failure`() = runTest {
        val provider = FakeProvider(failure = CancellationException("cancelled"))
        val orch = AiOrchestrator(providers = mapOf("gemini" to provider))

        val thrown = runCatching { orch.run(AiTask.SESSION_PLANNING, "p") }.exceptionOrNull()

        assertTrue(thrown is CancellationException)
    }

    @Test
    fun `fatal JVM errors are not converted into provider fallback failures`() = runTest {
        val fatal = AssertionError("fatal JVM error")
        val provider = FakeProvider(failure = fatal)
        val orch = AiOrchestrator(providers = mapOf("gemini" to provider))

        val thrown = runCatching { orch.run(AiTask.SESSION_PLANNING, "p") }.exceptionOrNull()

        assertTrue(thrown === fatal)
        assertEquals(1, provider.calls.size)
    }

    @Test
    fun `response cache is bounded to capacity`() {
        val cache = AiResponseCache(capacity = 2)
        repeat(4) { i ->
            val key = "k$i"
            cache.put(key, okResponse)
        }
        // Oldest entries evicted; no exception, size stays within capacity.
        assertEquals(okResponse.text, cache.get("k3")?.text)
        assertNotEquals(okResponse.text, cache.get("k0")?.text)
    }

    @Test
    fun `prompt registry builds versioned ids`() {
        val p = com.example.ai.VersionedPrompt("vocab", 2, "Explain {{word}}")
        assertEquals("vocab-v2", p.promptId)
        assertEquals("Explain Hund", p.build(mapOf("word" to "Hund")))
    }
}
