package com.example.domain.engine

/**
 * Shared guard for all AI-generated JSON. Prevents malformed, fenced,
 * placeholder, or wrong-language model output from entering learner data.
 */
object AiOutputGuard {

    data class Result(val isValid: Boolean, val reason: String)

    /** Strip markdown fences and surrounding prose; keep the outermost JSON value. */
    fun sanitize(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return trimmed
        val withoutFences = trimmed
            .replace(Regex("^```[a-zA-Z]*\\s*"), "")
            .replace(Regex("\\s*```$"), "")
            .trim()
        val startObj = withoutFences.indexOf('{')
        val startArr = withoutFences.indexOf('[')
        val start = when {
            startObj < 0 -> startArr
            startArr < 0 -> startObj
            else -> minOf(startObj, startArr)
        }
        if (start < 0) return withoutFences
        val end = maxOf(withoutFences.lastIndexOf('}'), withoutFences.lastIndexOf(']'))
        if (end < start) return withoutFences
        return withoutFences.substring(start, end + 1)
    }

    /** Reject empty, fenced, placeholder, non-German, or non-JSON output. */
    fun validate(text: String): Result {
        if (text.isBlank()) return Result(false, "empty output")
        if (text.contains("```")) return Result(false, "markdown fences present")
        val placeholders = listOf("Lorem", "TODO", "N/A", "placeholder", "example response")
        if (placeholders.any { text.contains(it, ignoreCase = true) }) {
            return Result(false, "placeholder text present")
        }
        val hasUmlaut = text.any { it in "äöüÄÖÜß" }
        // A single common word ("der", "gut") is not evidence of German output
        // (29 Nov 2026): require at least two independent German signals, one
        // of which must be a marker word.
        val germanMarkerCount = Regex(
            "\\b(der|die|das|und|ist|nicht|mit|für|sich|gut|besser|gültig|antwort)",
            RegexOption.IGNORE_CASE
        ).findAll(text).count()
        val germanSignals = germanMarkerCount + if (hasUmlaut) 1 else 0
        if (germanMarkerCount < 1 || germanSignals < 2) {
            return Result(false, "no German language markers detected")
        }
        if (!text.contains('{') && !text.contains('[')) {
            return Result(false, "no JSON delimiter")
        }
        return Result(true, "ok")
    }

    /** Sanitize then validate; throws with a clear reason on failure. */
    fun enforce(raw: String): String {
        val sanitized = sanitize(raw)
        val result = validate(sanitized)
        require(result.isValid) { "AI output failed validation: ${result.reason}" }
        return sanitized
    }
}
