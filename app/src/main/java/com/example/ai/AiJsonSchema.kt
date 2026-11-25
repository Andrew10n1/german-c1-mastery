package com.example.ai

import org.json.JSONObject

/**
 * Declarative schema validation for structured AI responses (Phase 6): a
 * response is accepted only when it parses as JSON and carries every required
 * field with the required type. Validation failures are retried by the
 * provider (§36) and never surface as a crash.
 */
data class AiJsonSchema(
    val requiredStrings: List<String> = emptyList(),
    val requiredIntegers: List<String> = emptyList(),
    val requiredNumbers: List<String> = emptyList(),
    val requiredBooleans: List<String> = emptyList(),
    val requiredArrays: List<String> = emptyList(),
    val requiredObjects: List<String> = emptyList(),
) {
    fun validate(raw: String): Boolean = try {
        val obj = JSONObject(raw)
        requiredStrings.all { obj.has(it) && !obj.isNull(it) && obj.opt(it) is String } &&
            requiredIntegers.all { obj.opt(it) is Int || (obj.opt(it) is Long) } &&
            requiredNumbers.all { obj.opt(it) is Number } &&
            requiredBooleans.all { obj.opt(it) is Boolean } &&
            requiredArrays.all { obj.opt(it) is org.json.JSONArray } &&
            requiredObjects.all { obj.opt(it) is JSONObject }
    } catch (_: Exception) {
        false
    }
}
