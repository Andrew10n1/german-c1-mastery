package com.example.data.resource

import com.example.domain.model.C1SkillDomain

/**
 * §12.2 Entdecken content filters. A single value object keeps the filter set
 * explicit and testable; ExploreScreen composes pills from these options.
 */
data class ResourceFilters(
    val topic: String? = null,
    val skill: C1SkillDomain? = null,
    val format: GermanResourceFormat? = null,
    val difficulty: String? = null,
    val duration: DurationBucket? = null,
    val source: String? = null,
    val freshness: Freshness? = null,
    val savedOnly: Boolean = false,
    val seenOnly: Boolean = false,
    val recommendedOnly: Boolean = false,
    val verification: ResourceVerificationState? = null,
) {
    enum class DurationBucket(val labelDe: String) {
        SHORT("≤ 5 Min"), MEDIUM("5–15 Min"), LONG("> 15 Min");
        companion object { val labels = entries.map { it.labelDe } }
    }

    enum class Freshness(val labelDe: String) {
        NEW("Neu"), SEEN("Gesehen"), RECOMMENDED("Empfohlen");
        companion object { val labels = entries.map { it.labelDe } }
    }

    fun activeCount(): Int = listOf(
        topic, skill, format, difficulty, duration, source, freshness,
        savedOnly.takeIf { it }, seenOnly.takeIf { it }, recommendedOnly.takeIf { it }, verification
    ).count { it != null }

    /** §12.5 verification-state filter applied to a resource's derived state. */
    fun matches(resource: GermanLearningResource, saved: Boolean): Boolean {
        if (format != null && resource.format != format) return false
        if (savedOnly && !saved) return false
        if (verification != null && resource.verificationState != verification) return false
        if (skill != null && resource.relatedSkills.none { it == skill }) return false
        if (source != null && !resource.sourceName.contains(source, ignoreCase = true)) return false
        if (topic != null && !"${resource.title} ${resource.summaryDe}".contains(topic, ignoreCase = true)) return false
        return true
    }
}
