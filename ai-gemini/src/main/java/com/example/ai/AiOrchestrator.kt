package com.example.ai

import kotlinx.coroutines.CancellationException
import java.io.IOException
import java.security.MessageDigest
import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap

/**
 * Central AI orchestration layer (Phase 6, "sustainable AI layer"). Feature
 * code never calls a provider or model directly: it asks the orchestrator for
 * a task, and the orchestrator applies — in one place —
 *
 *  - task routing ([AiTask] → model tier, cheap models for trivial requests),
 *  - automatic fallback across the tier's (provider, model) chain,
 *  - response timeout and cancellation (via the §36 provider policies),
 *  - JSON/schema validation for structured responses ([AiJsonSchema]),
 *  - prompt versioning ([PromptRegistry] ids travel with every log entry),
 *  - token and cost tracking ([AiUsageTracker], estimates only),
 *  - response caching for deterministic tasks,
 *  - privacy-safe logging: entries record task, model, latency, outcome and
 *    token counts — never prompt text or response content,
 *  - a clear failure contract: when every provider/model fails, the caller
 *    gets [AiUnavailableException] and can fall back to offline behaviour.
 */
class AiOrchestrator(
    providers: Map<String, AIProvider> = emptyMap(),
    private val cache: AiResponseCache = AiResponseCache(),
    private val usageTracker: AiUsageTracker = AiUsageTracker(),
    private val callLog: AiCallLog = AiCallLog(),
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    private val providerById: Map<String, AIProvider> = buildMap {
        putAll(providers)
        if ("gemini" !in keys) put("gemini", GeminiAIProvider())
    }

    /** Privacy-safe usage tracker and call log, exposed read-only for the UI. */
    val usage: AiUsageTracker get() = usageTracker
    val log: AiCallLog get() = callLog

    suspend fun run(
        task: AiTask,
        prompt: String,
        promptId: String? = null,
        schema: AiJsonSchema? = null,
        audio: ByteArray? = null,
        temperature: Double = 0.35,
        maxRetries: Int = 2,
    ): AIResponse {
        val cacheKey = if (task.cacheable && audio == null) {
            cache.key(task, promptId, prompt, schema, temperature)
        } else {
            null
        }
        if (cacheKey != null) {
            val cached = cache.get(cacheKey)
            // D-23: a cached response is only served when it still validates
            // against the requested schema. The key now includes the schema, so
            // this is belt-and-braces — but a schema whose fields changed must
            // never silently serve a response that lacks what the caller needs.
            if (cached != null && (schema == null || schema.validate(cached.text))) {
                log.record(
                    AiCallLogEntry(
                        taskId = task.id, providerId = "cache", model = "cache", promptId = promptId,
                        latencyMs = 0, outcome = "CACHE_HIT", estimatedTotalTokens = 0,
                        atMillis = nowMillis(),
                    )
                )
                return cached
            }
        }

        val lastError: Throwable = try {
            return runChain(task, prompt, promptId, schema, audio, temperature, cacheKey, maxRetries)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: Exception) {
            failure
        }
        // Every provider/model failed: the offline fallback is the caller's job,
        // but the failure is named honestly and logged.
        log.record(
            AiCallLogEntry(
                taskId = task.id, providerId = "none", model = "none", promptId = promptId,
                latencyMs = 0, outcome = "UNAVAILABLE", estimatedTotalTokens = 0,
                atMillis = nowMillis(),
            )
        )
        throw AiUnavailableException(task, lastError)
    }

    private suspend fun runChain(
        task: AiTask,
        prompt: String,
        promptId: String?,
        schema: AiJsonSchema?,
        audio: ByteArray?,
        temperature: Double,
        cacheKey: String?,
        maxRetries: Int,
    ): AIResponse {
        var lastError: Throwable = IOException("AI task ${task.id} had no provider configured.")
        for (descriptor in task.tier.chain) {
            val provider = providerById[descriptor.providerId] ?: continue
            val startedAt = nowMillis()
            try {
                val response = provider.generate(
                    AIRequest(
                        prompt = prompt,
                        model = descriptor.model,
                        temperature = temperature,
                        audio = audio,
                        maxRetries = maxRetries,
                        validate = schema?.let { s -> { raw: String -> s.validate(raw) } },
                    )
                )
                val latency = (nowMillis() - startedAt).coerceAtLeast(0)
                usageTracker.record(descriptor, task, response)
                log.record(
                    AiCallLogEntry(
                        taskId = task.id, providerId = descriptor.providerId, model = descriptor.model,
                        promptId = promptId, latencyMs = latency, outcome = "OK",
                        estimatedTotalTokens = response.estimatedTotalTokens, atMillis = nowMillis(),
                    )
                )
                if (cacheKey != null) cache.put(cacheKey, response)
                return response
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (failure: Exception) {
                lastError = failure
                log.record(
                    AiCallLogEntry(
                        taskId = task.id, providerId = descriptor.providerId, model = descriptor.model,
                        promptId = promptId, latencyMs = (nowMillis() - startedAt).coerceAtLeast(0),
                        outcome = "FAILED", estimatedTotalTokens = 0, atMillis = nowMillis(),
                    )
                )
            }
        }
        throw lastError
    }
}

/** Raised when every provider/model in a task's chain failed; callers degrade offline. */
class AiUnavailableException(task: AiTask, cause: Throwable) :
    IOException("AI unavailable for task '${task.id}': ${cause.message}", cause)

/**
 * LRU response cache for deterministic AI tasks (Phase 6: "AI response caching
 * where appropriate"). Keyed by task + prompt id + prompt hash + schema +
 * temperature (D-23); bounded to keep memory predictable. Holds only
 * cacheable, non-audio responses.
 */
class AiResponseCache(private val capacity: Int = 64) {
    private val map = LinkedHashMap<String, AIResponse>(capacity, 0.75f, true)

    fun key(
        task: AiTask,
        promptId: String?,
        prompt: String,
        schema: AiJsonSchema? = null,
        temperature: Double = 0.35,
    ): String {
        // D-23 (29 Nov 2026): the key must distinguish requests whose
        // acceptable responses differ — the required schema (a response valid
        // under one schema may lack fields another requires) and the
        // temperature (a deterministic response is not a creative one).
        // Previously only task + prompt id + prompt were hashed, so a cached
        // response could be served to a request with a different schema or
        // temperature. AiJsonSchema carries no version, so its identity here
        // is its six required-field lists.
        val schemaPart = schema?.let {
            listOf(
                it.requiredStrings, it.requiredIntegers, it.requiredNumbers,
                it.requiredBooleans, it.requiredArrays, it.requiredObjects,
            ).toString()
        }.orEmpty()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("${task.id}|${promptId.orEmpty()}|$prompt|$schemaPart|$temperature".toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    @Synchronized
    fun get(key: String): AIResponse? = map[key]

    @Synchronized
    fun put(key: String, response: AIResponse) {
        map[key] = response
        while (map.size > capacity) {
            val eldest = map.keys.firstOrNull() ?: break
            map.remove(eldest)
        }
    }

    @Synchronized
    fun clear() = map.clear()
}

/** One privacy-safe call-log entry: metadata only, never conversation content. */
data class AiCallLogEntry(
    val taskId: String,
    val providerId: String,
    val model: String,
    val promptId: String?,
    val latencyMs: Long,
    /** OK | CACHE_HIT | FAILED | UNAVAILABLE. */
    val outcome: String,
    val estimatedTotalTokens: Int,
    val atMillis: Long,
)

/**
 * In-memory call log with a bounded tail. Entries are metadata only — the
 * orchestrator never stores prompt or response text, so the log cannot leak
 * personal conversation data.
 */
class AiCallLog(private val capacity: Int = 500) {
    private val entries = ArrayDeque<AiCallLogEntry>()

    @Synchronized
    fun record(entry: AiCallLogEntry) {
        entries.addLast(entry)
        while (entries.size > capacity) entries.removeFirst()
    }

    @Synchronized
    fun recent(count: Int = 50): List<AiCallLogEntry> = entries.toList().takeLast(count)
}

/**
 * Token and cost tracking (Phase 6). All costs are estimates derived from the
 * tier's per-model estimate and are surfaced as estimates, never as billing.
 */
class AiUsageTracker {
    data class TaskUsage(
        val taskId: String,
        val calls: Long,
        val estimatedTotalTokens: Long,
        val estimatedCostUsdCents: Double,
    )

    private val byTask = ConcurrentHashMap<String, LongAdders>()

    @Synchronized
    fun record(descriptor: ModelDescriptor, task: AiTask, response: AIResponse) {
        val adders = byTask.computeIfAbsent(task.id) { LongAdders() }
        adders.calls++
        adders.tokens += response.estimatedTotalTokens.toLong()
        adders.costUsdCents += response.estimatedOutputTokens / 1000.0 * descriptor.costUsdCentsPer1kOutput
    }

    fun summary(): List<TaskUsage> = byTask.map { (task, adders) ->
        TaskUsage(task, adders.calls, adders.tokens, adders.costUsdCents)
    }.sortedByDescending { it.estimatedTotalTokens }

    fun estimatedTotalTokens(): Long = byTask.values.sumOf { it.tokens }

    private class LongAdders {
        var calls: Long = 0
        var tokens: Long = 0
        var costUsdCents: Double = 0.0
    }
}

/** Adapter: routes the narrow [AdaptiveGeminiJsonClient] seam through the orchestrator. */
class OrchestratedJsonClient(
    private val task: AiTask,
    private val orchestrator: AiOrchestrator = AiOrchestrator(),
    private val promptId: String? = null,
    private val schema: AiJsonSchema? = null,
) : AdaptiveGeminiJsonClient {
    override suspend fun generate(prompt: String): String =
        orchestrator.run(task, prompt, promptId = promptId, schema = schema).text
}
