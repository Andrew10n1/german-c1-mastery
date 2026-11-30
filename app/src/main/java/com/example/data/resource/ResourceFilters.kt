package com.example.data.resource

import com.example.domain.model.C1SkillDomain
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * §12.2 Entdecken content filters. A single value object keeps the filter set
 * explicit and testable; the labels below are what a filter surface renders.
 *
 * N-C-02 (30 Nov 2026): no production screen filters through matches().
 * Entdecken builds its chips from the catalog's `sourceTags` (topic) and exact
 * `sourceName` (source), and this object models both differently — topic as a
 * title/summary substring, source as a case-insensitive `sourceName.contains`.
 * Routing Entdecken through it would widen results (a "DW" chip would also
 * match "DWDS"), so it stays the tested filter model rather than being bolted
 * onto Entdecken.
 *
 * D7 (29 Nov 2026): matches() used to ignore 5 of the 11 fields (difficulty,
 * duration, freshness, seenOnly, recommendedOnly). It now applies every field
 * the resource data can support:
 * - difficulty: matched against practiceTier — the only difficulty-adjacent
 *   signal on GermanLearningResource (see exploreMetaParts: only HARD_MODE is
 *   surfaced as "Anspruchsvoll"; practiceTier is a practice mode, not a CEFR
 *   level, and no difficulty is invented for other resources).
 * - freshness NEW: publishedAt within the last NEW_WINDOW_DAYS days (lenient
 *   parse: RFC 1123, ISO offset, ISO date; an unparseable or missing date is
 *   not NEW).
 * - freshness SEEN / seenOnly and freshness RECOMMENDED / recommendedOnly:
 *   the resource id must be in the seen/recommended sets the caller passes
 *   in (the resource itself carries no seen/recommended state).
 * - duration: DELETED. No duration data exists on GermanLearningResource (no
 *   length, word count or runtime field) and nothing referenced DurationBucket
 *   outside this file, so the field could never have matched anything;
 *   keeping it would only promise a filter that silently does nothing.
 */
data class ResourceFilters(
    val topic: String? = null,
    val skill: C1SkillDomain? = null,
    val format: GermanResourceFormat? = null,
    val difficulty: String? = null,
    val source: String? = null,
    val freshness: Freshness? = null,
    val savedOnly: Boolean = false,
    val seenOnly: Boolean = false,
    val recommendedOnly: Boolean = false,
    val verification: ResourceVerificationState? = null,
) {
    enum class Freshness(val labelDe: String) {
        NEW("Neu"), SEEN("Gesehen"), RECOMMENDED("Empfohlen");
        companion object { val labels = entries.map { it.labelDe } }
    }

    fun activeCount(): Int = listOf(
        topic, skill, format, difficulty, source, freshness,
        savedOnly.takeIf { it }, seenOnly.takeIf { it }, recommendedOnly.takeIf { it }, verification
    ).count { it != null }

    /** §12.5 verification-state filter applied to a resource's derived state. */
    fun matches(
        resource: GermanLearningResource,
        saved: Boolean,
        seenIds: Set<String> = emptySet(),
        recommendedIds: Set<String> = emptySet(),
    ): Boolean {
        if (format != null && resource.format != format) return false
        if (savedOnly && !saved) return false
        if (verification != null && resource.verificationState != verification) return false
        if (skill != null && resource.relatedSkills.none { it == skill }) return false
        if (source != null && !resource.sourceName.contains(source, ignoreCase = true)) return false
        if (topic != null && !"${resource.title} ${resource.summaryDe}".contains(topic, ignoreCase = true)) return false
        if (difficulty != null && !(resource.practiceTier?.contains(difficulty, ignoreCase = true) ?: false)) return false
        if (seenOnly && resource.id !in seenIds) return false
        if (recommendedOnly && resource.id !in recommendedIds) return false
        when (freshness) {
            Freshness.NEW -> if (!isNew(resource.publishedAt)) return false
            Freshness.SEEN -> if (resource.id !in seenIds) return false
            Freshness.RECOMMENDED -> if (resource.id !in recommendedIds) return false
            null -> Unit
        }
        return true
    }

    companion object {
        /** "Neu" means published within the last 30 days. */
        const val NEW_WINDOW_DAYS = 30L

        internal fun isNew(publishedAt: String?): Boolean {
            val raw = publishedAt?.trim().orEmpty()
            if (raw.isEmpty()) return false
            val epochDay = parsePublishedAtDay(raw) ?: return false
            val ageDays = LocalDate.now().toEpochDay() - epochDay
            return ageDays in 0..NEW_WINDOW_DAYS
        }

        /** Lenient parse of the raw RSS pubDate / ISO date strings the feeds ship. */
        private fun parsePublishedAtDay(raw: String): Long? {
            runCatching { ZonedDateTime.parse(raw, DateTimeFormatter.RFC_1123_DATE_TIME).toLocalDate().toEpochDay() }.getOrNull()?.let { return it }
            runCatching { ZonedDateTime.parse(raw, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toLocalDate().toEpochDay() }.getOrNull()?.let { return it }
            runCatching { LocalDate.parse(raw, DateTimeFormatter.ISO_LOCAL_DATE).toEpochDay() }.getOrNull()?.let { return it }
            return null
        }
    }
}
