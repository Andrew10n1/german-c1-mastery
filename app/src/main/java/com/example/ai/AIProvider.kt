package com.example.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.util.concurrent.atomic.AtomicLong

/**
 * Provider abstraction for the AI layer (master spec §36).
 *
 * Decouples feature code from a concrete vendor (Gemini today) and centralizes
 * the cross-cutting policies the spec requires: model selection per task,
 * timeouts, bounded retries, structured (JSON) outputs and token-cost estimation.
 * Feature code asks for an [AIRequest]; it never talks to an HTTP client directly.
 */
data class AIRequest(
    val prompt: String,
    /** Task-specific model; defaults to the fast text model. */
    val model: String = GeminiApiClient.TEXT_MODEL,
    val temperature: Double = 0.35,
    /** Optional inline audio for multimodal tasks (ASR / speaking evaluation). */
    val audio: ByteArray? = null,
    /** Bounded retries on transient failures (0 = single attempt). */
    val maxRetries: Int = 2,
    val timeoutMillis: Long = 60_000L,
    /** Optional provider id for multi-provider routing (default = Gemini). */
    val providerId: String = "gemini",
    /** Optional structured-output validator; returning false triggers a retry. */
    val validate: ((String) -> Boolean)? = null,
)

/** Structured result plus an honest, estimate-only token-cost figure. */
data class AIResponse(
    val text: String,
    val model: String,
    val estimatedInputTokens: Int,
    val estimatedOutputTokens: Int,
) {
    val estimatedTotalTokens: Int get() = estimatedInputTokens + estimatedOutputTokens
}

interface AIProvider {
    /** Generates structured (JSON) text for [request]; throws on unrecoverable failure. */
    suspend fun generate(request: AIRequest): AIResponse
}

/**
 * Gemini-backed [AIProvider]. Wraps [GeminiApiClient] with the §36 policies:
 * per-call timeout, bounded exponential-backoff retries, empty-output rejection,
 * and a running estimate of tokens consumed (cost tracking). Cancellation is
 * always propagated, never retried.
 */
class GeminiAIProvider(
    private val generateJson: suspend (prompt: String, audio: ByteArray?, model: String, temperature: Double) -> String =
        { prompt, audio, model, temperature -> GeminiApiClient.generateJson(prompt, audio, model, temperature) },
) : AIProvider {

    private val totalEstimatedTokens = AtomicLong(0)

    /** Running estimate of tokens consumed across this provider's lifetime (cost tracking). */
    val estimatedTokensConsumed: Long get() = totalEstimatedTokens.get()

    override suspend fun generate(request: AIRequest): AIResponse {
        require(request.prompt.isNotBlank()) { "AI prompt cannot be blank." }
        require(request.audio == null || request.audio.size <= 10 * 1024 * 1024) {
            "Audio input exceeds the 10 MB limit."
        }
        // Multi-provider routing: delegate to a registered provider when requested.
        if (request.providerId != "gemini") {
            val delegate = AIProviderRegistry.get(request.providerId)
            if (delegate != null && delegate !== this) return delegate.generate(request)
        }
        val inputTokens = estimateTokens(request.prompt)
        var attempt = 0
        var lastError: Throwable? = null
        while (attempt <= request.maxRetries) {
            try {
                val text = withTimeout(request.timeoutMillis) {
                    generateJson(request.prompt, request.audio, request.model, request.temperature)
                }
                if (text.isBlank()) throw IOException("AI returned an empty response.")
                // §36 structured-output validation: a failed validation is retried
                // (it counts as a transient failure), not silently accepted.
                val validator = request.validate
                if (validator != null && !validator(text)) {
                    throw IOException("AI output failed validation.")
                }
                val outputTokens = estimateTokens(text)
                totalEstimatedTokens.addAndGet((inputTokens + outputTokens).toLong())
                return AIResponse(
                    text = text,
                    model = request.model,
                    estimatedInputTokens = inputTokens,
                    estimatedOutputTokens = outputTokens,
                )
            } catch (timeout: TimeoutCancellationException) {
                // The per-call timeout is a retriable failure, not a caller
                // cancellation: it must be caught before the broad
                // CancellationException branch (a TimeoutCancellationException
                // IS a CancellationException, so branch order decides).
                lastError = timeout
            } catch (cancellation: CancellationException) {
                // Cooperative cancellation must never be swallowed or retried.
                throw cancellation
            } catch (error: Exception) {
                lastError = error
                // §36 rate-limit handling: honour a Retry-After hint when present.
                if (isRateLimit(error) && attempt < request.maxRetries) {
                    val waitMs = parseRetryAfterMs(error.message) ?: (1_000L * (attempt + 1))
                    delay(waitMs.coerceAtMost(8_000L))
                    attempt++
                    continue
                }
            }
            attempt++
            if (attempt <= request.maxRetries) {
                // Bounded linear backoff between retries.
                delay(400L * attempt)
            }
        }
        // A timeout exhaustion must surface as a normal failure (IOException),
        // not as a TimeoutCancellationException: the orchestrator treats
        // CancellationException as "stop everything" and would never fall back
        // to the next provider in the chain.
        throw lastError?.let { err ->
            if (err is TimeoutCancellationException) IOException(
                "AI generation timed out after ${request.maxRetries + 1} attempts (timeout ${request.timeoutMillis} ms).",
                err
            ) else err
        } ?: IOException("AI generation failed after ${request.maxRetries + 1} attempts.")
    }

    private fun isRateLimit(error: Exception): Boolean {
        val msg = error.message.orEmpty().lowercase()
        return msg.contains("429") || msg.contains("rate") || msg.contains("quota") || msg.contains("resource exhausted")
    }

    private fun parseRetryAfterMs(message: String?): Long? {
        val m = Regex("retry[- ]?after[: ]*(\\d+)", RegexOption.IGNORE_CASE).find(message.orEmpty())
        return m?.groupValues?.get(1)?.toLongOrNull()?.times(1_000L)
    }

    /** Rough ~4 chars/token estimate; clearly an estimate, never billed as exact. */
    private fun estimateTokens(text: String): Int = (text.length / 4).coerceAtLeast(1)
}

/** Registry for multi-provider routing (§36). Providers register under an id; the
 *  default "gemini" provider is always available. */
object AIProviderRegistry {
    private val providers = mutableMapOf<String, AIProvider>("gemini" to GeminiAIProvider())
    fun register(id: String, provider: AIProvider) { providers[id] = provider }
    fun get(id: String): AIProvider? = providers[id]
    fun ids(): Set<String> = providers.keys.toSet()
}

/** Adapts an [AIProvider] to the narrow JSON-client seam used by [GeminiC1Service]. */
class ProviderGeminiJsonClient(
    private val provider: AIProvider = GeminiAIProvider(),
) : AdaptiveGeminiJsonClient {
    override suspend fun generate(prompt: String): String =
        provider.generate(AIRequest(prompt = prompt)).text
}
