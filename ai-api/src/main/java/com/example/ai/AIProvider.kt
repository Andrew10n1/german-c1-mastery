package com.example.ai

/** Default model for plain text tasks. Single source of truth; GeminiApiClient aliases it. */
const val GEMINI_TEXT_MODEL = "gemini-3.8-flash"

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
    val model: String = GEMINI_TEXT_MODEL,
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
