package com.example.ai

/**
 * Task routing for the AI layer (Phase 6, "AI task routing"): different tasks
 * use different model tiers so an expensive reasoning model is never spent on
 * a trivial request. The tier resolves to an ordered model list; the
 * orchestrator walks it as automatic fallback when a call fails.
 */
enum class AiTask(
    val id: String,
    val tier: ModelTier,
    /** Deterministic-enough tasks whose identical prompts may be served from cache. */
    val cacheable: Boolean = false,
) {
    /** Simple vocabulary explanation — fast, low-cost model. */
    VOCAB_EXPLANATION("vocab_explanation", ModelTier.FAST_CHEAP, cacheable = true),

    /** Grammar explanation — reliable reasoning model. */
    GRAMMAR_EXPLANATION("grammar_explanation", ModelTier.RELIABLE_REASONING),

    /** Speaking evaluation (audio in) — strong language model. */
    SPEAKING_EVALUATION("speaking_evaluation", ModelTier.STRONG_LANGUAGE),

    /** Writing evaluation — strong language model. */
    WRITING_EVALUATION("writing_evaluation", ModelTier.STRONG_LANGUAGE),

    /** Adaptive session planning — structured reasoning. */
    SESSION_PLANNING("session_planning", ModelTier.STRUCTURED_REASONING),

    /** Coach conversation — strong conversational model. */
    COACH_CONVERSATION("coach_conversation", ModelTier.STRONG_CONVERSATIONAL),

    /** Comprehension questions from a publisher transcript (8 Dec 2026): explicit tap only, always labelled modellgeschätzt. */
    COMPREHENSION_QUESTIONS("comprehension_questions", ModelTier.RELIABLE_REASONING),

    /** Simple content tagging — cheap model, cacheable (same text, same tags). */
    CONTENT_TAGGING("content_tagging", ModelTier.FAST_CHEAP, cacheable = true),
}

/**
 * A model tier is an ordered list of models (and, via [ModelDescriptor],
 * providers): the first entry is the routing target, the rest are automatic
 * fallbacks. Costs are estimates only (per 1k tokens, in US cents) and are
 * clearly labelled as estimates in the usage report.
 */
enum class ModelTier(val chain: List<ModelDescriptor>) {
    FAST_CHEAP(listOf(ModelDescriptor("gemini", GeminiApiClient.TEXT_MODEL_FALLBACK, costUsdCentsPer1kOutput = 0.10), ModelDescriptor("gemini", GeminiApiClient.TEXT_MODEL, costUsdCentsPer1kOutput = 0.40))),
    RELIABLE_REASONING(listOf(ModelDescriptor("gemini", GeminiApiClient.TEXT_MODEL, costUsdCentsPer1kOutput = 0.40))),
    STRONG_LANGUAGE(listOf(ModelDescriptor("gemini", GeminiApiClient.TEXT_MODEL, costUsdCentsPer1kOutput = 0.40))),
    STRUCTURED_REASONING(listOf(ModelDescriptor("gemini", GeminiApiClient.TEXT_MODEL, costUsdCentsPer1kOutput = 0.40))),
    STRONG_CONVERSATIONAL(listOf(ModelDescriptor("gemini", GeminiApiClient.TEXT_MODEL, costUsdCentsPer1kOutput = 0.40))),
}

/** One (provider, model) hop in a tier's fallback chain. */
data class ModelDescriptor(
    val providerId: String,
    val model: String,
    /** Estimated output cost per 1k tokens, in US cents — an estimate, never a bill. */
    val costUsdCentsPer1kOutput: Double,
)
