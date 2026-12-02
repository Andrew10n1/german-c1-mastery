package com.example.domain.engine

import org.json.JSONObject

/**
 * Naturalness coaching for the speak tab (doc 1 §10): an utterance can be
 * grammatically fine and still not sound like German. The coach recognizes
 * the understandable-but-unnatural formulation, offers reformulations across
 * registers, and produces a new-scenario reuse prompt so the improved
 * expression is re-tested days later through the SRS lane.
 *
 * Everything here is model-assisted coaching content, honestly labeled:
 * provenance AI_NATURALNESS_COACH_V1 travels with anything persisted.
 */
data class RegisterOption(
    /** Machine-stable register id: casual | neutral | professional. */
    val register: String,
    /** Short learner-facing German label, e.g. "locker unter Freunden". */
    val labelDe: String,
    /** The reformulated utterance. */
    val textDe: String
)

data class NaturalnessGuidance(
    /** True when the original message was communicatively understandable. */
    val understoodIntent: Boolean,
    /** The specific unnatural formulation, quoted from the utterance. */
    val unnaturalFormDe: String?,
    /** 2-3 reformulations across distinct registers. */
    val options: List<RegisterOption>,
    /** Why the original sounds off, one or two German sentences. */
    val whyDe: String,
    /** A NEW scenario prompt asking the learner to reuse the expression. */
    val reusePromptDe: String,
    val evaluatorVersion: String,
    /** G7 (2 Dec 2026, Instinct): the phrase the learner got right, quoted from their own turn. */
    val strongestSentenceDe: String? = null,
    /** G7: one short challenge for the learner's next attempt. */
    val followUpChallengeDe: String? = null
) {
    companion object {
        const val PROVENANCE = "AI_NATURALNESS_COACH_V1"
        private val REGISTERS = setOf("casual", "neutral", "professional")

        /** Strict parse: malformed or thin coaching is a failure, never a guess. */
        fun fromJson(json: JSONObject, evaluatorVersion: String): NaturalnessGuidance {
            val optionsJson = json.getJSONArray("options")
            val options = (0 until optionsJson.length()).map { i ->
                val o = optionsJson.getJSONObject(i)
                RegisterOption(
                    register = o.getString("register").trim().lowercase(),
                    labelDe = o.getString("labelDe").trim(),
                    textDe = o.getString("textDe").trim()
                )
            }
            require(options.size in 2..3) { "Coaching must offer 2-3 register options." }
            require(options.map { it.register }.toSet().size == options.size) {
                "Register options must be distinct."
            }
            require(options.all { it.register in REGISTERS }) {
                "Unknown register in coaching options."
            }
            require(options.all { it.textDe.isNotBlank() && it.labelDe.isNotBlank() }) {
                "Coaching options must carry text and a label."
            }
            val reuse = json.getString("reusePromptDe").trim()
            val why = json.getString("whyDe").trim()
            require(reuse.isNotBlank() && why.isNotBlank()) {
                "Coaching must carry a reason and a reuse prompt."
            }
            return NaturalnessGuidance(
                understoodIntent = json.optBoolean("understoodIntent", true),
                unnaturalFormDe = json.optString("unnaturalFormDe").trim().ifBlank { null },
                options = options,
                whyDe = why,
                reusePromptDe = reuse,
                evaluatorVersion = evaluatorVersion,
                strongestSentenceDe = json.optString("strongestSentenceDe").trim().ifBlank { null },
                followUpChallengeDe = json.optString("followUpChallengeDe").trim().ifBlank { null }
            )
        }
    }
}
