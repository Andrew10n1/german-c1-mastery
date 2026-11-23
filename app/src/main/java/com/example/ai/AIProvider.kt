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
        val inputTokens = estimateTokens(request.prompt)
        var attempt = 0
        var lastError: Throwable? = null
        while (attempt <= request.maxRetries) {
            try {
                val text = withTimeout(request.timeoutMillis) {
                    generateJson(request.prompt, request.audio, request.model, request.temperature)
                }
                if (text.isBlank()) throw IOException("AI returned an empty response.")
                val outputTokens = estimateTokens(text)
                totalEstimatedTokens.addAndGet((inputTokens + outputTokens).toLong())
                return AIResponse(
                    text = text,
                    model = request.model,
                    estimatedInputTokens = inputTokens,
                    estimatedOutputTokens = outputTokens,
                )
            } catch (cancellation: CancellationException) {
                // Cooperative cancellation must never be swallowed or retried.
                throw cancellation
            } catch (timeout: TimeoutCancellationException) {
                lastError = timeout
            } catch (error: Exception) {
                lastError = error
            }
            attempt++
            if (attempt <= request.maxRetries) {
                // Bounded linear backoff between retries.
                delay(400L * attempt)
            }
        }
        throw lastError ?: IOException("AI generation failed after ${request.maxRetries + 1} attempts.")
    }

    /** Rough ~4 chars/token estimate; clearly an estimate, never billed as exact. */
    private fun estimateTokens(text: String): Int = (text.length / 4).coerceAtLeast(1)
}

/** Adapts an [AIProvider] to the narrow JSON-client seam used by [GeminiC1Service]. */
class ProviderGeminiJsonClient(
    private val provider: AIProvider = GeminiAIProvider(),
) : AdaptiveGeminiJsonClient {
    override suspend fun generate(prompt: String): String =
        provider.generate(AIRequest(prompt = prompt)).text
}
