package com.example.domain.engine

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Topic-interest engine (doc 1 §9 P2): article selection by interests AND
 * learning needs.
 *
 * Two honestly separated signals feed the profile: topics the learner
 * DECLARED (full weight - the learner's word is the strongest signal) and
 * topics OBSERVED through engagement with tagged sources (a gentle, capped
 * boost - behavior adjusts, it does not override). An exploration floor
 * keeps unfamiliar topics surfacing: C1 needs thematic breadth, so a pure
 * interest maximizer would be the wrong target.
 *
 * Pure domain logic; matching is prefix-tolerant German term matching, the
 * same shape the resource discovery uses for its unweighted interest score.
 */
data class TopicEngagement(
    val topic: String,
    /** Completed, validly scored pieces of content on this topic. */
    val completions: Int,
    /** Started but not completed; counts weaker. */
    val starts: Int = 0,
)

data class TopicInterestProfile(
    val declaredTopics: Set<String>,
    val observedTopics: Set<String>,
    /** Normalized topic -> weight. Declared topics sit at 1.0. */
    val weights: Map<String, Float>,
)

class TopicInterestEngine(
    private val observedWeightPerCompletion: Float = 0.15f,
    private val observedWeightPerStart: Float = 0.05f,
    private val maxObservedBoostPerTopic: Float = 0.6f,
    private val explorationFloor: Float = 0.2f,
) {
    init {
        require(observedWeightPerCompletion >= observedWeightPerStart) {
            "A completion must count at least as much as a start."
        }
        require(explorationFloor in 0f..1f) { "Exploration floor must stay a fraction." }
    }

    fun buildProfile(
        declaredTopics: Set<String>,
        engagements: List<TopicEngagement>,
    ): TopicInterestProfile {
        val declared = declaredTopics.map(::normalizeTopic).filter { it.isNotBlank() }.toSet()
        val observed = mutableSetOf<String>()
        val weights = mutableMapOf<String, Float>()
        declared.forEach { weights[it] = 1f }
        engagements.forEach { engagement ->
            val topic = normalizeTopic(engagement.topic)
            if (topic.isBlank()) return@forEach
            if (engagement.completions <= 0 && engagement.starts <= 0) return@forEach
            observed += topic
            val boost = (
                engagement.completions * observedWeightPerCompletion +
                    engagement.starts * observedWeightPerStart
                ).coerceAtMost(maxObservedBoostPerTopic)
            weights[topic] = (weights[topic] ?: 0f) + boost
        }
        return TopicInterestProfile(declared, observed, weights)
    }

    /**
     * Weighted interest score for a piece of content text (title, summary,
     * source name). Content matching no profile topic still scores the
     * exploration floor so new topics can surface.
     */
    fun scoreText(text: String, profile: TopicInterestProfile?): Float {
        if (profile == null || profile.weights.isEmpty()) return 0f
        val contentTerms = terms(text)
        if (contentTerms.isEmpty()) return explorationFloor
        val matched = profile.weights.entries.sumOf { (topic, weight) ->
            if (contentTerms.any { termsMatch(it, topic) }) weight.toDouble() else 0.0
        }.toFloat()
        return if (matched > 0f) matched else explorationFloor
    }

    /**
     * Select a source by declared/observed topic interests, while retaining stable
     * rotation among equally scored sources. Matching sources are preferred, but
     * when interests have no match the rotation still guarantees topic exploration.
     */
    fun selectIndex(
        candidates: List<String>,
        profile: TopicInterestProfile?,
        rotationOffset: Int
    ): Int? {
        if (candidates.isEmpty()) return null
        val rotationStart = Math.floorMod(rotationOffset, candidates.size)
        val scores = candidates.map { scoreText(it, profile) }
        return candidates.indices.maxWithOrNull(
            compareBy<Int> { scores[it] }
                .thenBy { -Math.floorMod(it - rotationStart, candidates.size) }
        )
    }

    /** Integer score on the discovery scale (a direct skill match scores 4). */
    fun scoreForDiscovery(text: String, profile: TopicInterestProfile?): Int =
        (scoreText(text, profile) * DISCOVERY_SCALE).roundToInt()

    /**
     * German inflection tolerance: a term matches its topic on a full prefix
     * either way ("gesellschaft" ~ "gesellschaftliche") or on a long shared
     * stem ("technologie" ~ "technologische" share "technologi"). The stem
     * threshold only kicks in for stems of at least 8 characters, so short
     * topics like "sport" still require a real prefix and cannot bleed into
     * unrelated words.
     */
    private fun termsMatch(contentTerm: String, topic: String): Boolean =
        contentTerm.startsWith(topic) ||
            topic.startsWith(contentTerm) ||
            commonPrefixLength(contentTerm, topic) >= MIN_SHARED_STEM

    private fun commonPrefixLength(a: String, b: String): Int {
        val limit = minOf(a.length, b.length)
        var i = 0
        while (i < limit && a[i] == b[i]) i++
        return i
    }

    private fun normalizeTopic(topic: String): String =
        topic.trim().lowercase(Locale.GERMANY)

    private fun terms(text: String): List<String> = text
        .lowercase(Locale.GERMANY)
        .split(Regex("[^\\p{L}\\p{M}]+"))
        .filter { it.length >= 4 }

    private companion object {
        const val DISCOVERY_SCALE = 4f
        const val MIN_SHARED_STEM = 8
    }
}
