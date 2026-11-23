package com.example.domain.engine

/**
 * Speaking reformulation loop (master spec §16.3/§16.5): context → speak →
 * analyze → prioritize 1–2 issues → REFORMULATE (mandatory) → transfer.
 * Pure domain logic; the AI supplies [NaturalnessGuidance], this engine gates
 * progression so feedback is never a dead end and reformulation never optional.
 */
object SpeakingReformulationLoop {
    enum class Stage { DRAFT, FEEDBACK, REFORMULATE, TRANSFER, DONE }

    data class Issue(val labelDe: String, val detailDe: String)

    /** At most two priority issues; naturalness before register (feedback hierarchy §22). */
    fun prioritize(guidance: NaturalnessGuidance): List<Issue> {
        val issues = mutableListOf<Issue>()
        guidance.unnaturalFormDe?.takeIf { it.isNotBlank() }?.let { unnatural ->
            issues += Issue("Natürlichkeit", "„$unnatural“ klingt verständlich, aber unnatürlich. ${guidance.whyDe}")
        }
        if (issues.isEmpty() && guidance.whyDe.isNotBlank()) {
            issues += Issue("Ausdruck", guidance.whyDe)
        }
        guidance.options.firstOrNull()?.labelDe?.takeIf { it.isNotBlank() }?.let { register ->
            issues += Issue("Register", "Passe den Ton an die Situation an (z. B. $register).")
        }
        return issues.take(2)
    }

    fun isUnchanged(original: String, revision: String): Boolean = normalize(original) == normalize(revision)

    fun canSubmit(original: String, revision: String): Boolean =
        revision.isNotBlank() && !isUnchanged(original, revision)

    private fun normalize(text: String): String = text.trim()
        .replace(Regex("[,.;:!?\\s]+"), " ").lowercase()
}
