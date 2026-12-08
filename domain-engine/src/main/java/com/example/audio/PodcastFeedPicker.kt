package com.example.audio

import com.example.domain.model.C1SkillDomain
import kotlin.random.Random

/**
 * Chooses which podcast feeds to offer next from what the learner is weak at and what they listened to (8 Dec 2026).
 * Pure and deterministic for a given seed: the same weak skills, interests and seed give the same list.
 *
 * - A weak skill maps to the feed tags that train it (Sprechen and Pragmatik: Interview and Gesellschaft; Wortschatz and
 *   Kollokationen: Feature, Kultur and Wissen; Hören: everything, longer formats first).
 * - Topics the learner finished before add interest tags.
 * - Feeds the learner already used are pushed down, so the list keeps bringing new shows.
 */
object PodcastFeedPicker {

    fun tagsForSkill(skill: C1SkillDomain): Set<String> = when (skill) {
        C1SkillDomain.SPEAKING, C1SkillDomain.PRAGMATICS -> setOf("INTERVIEW", "GESELLSCHAFT")
        C1SkillDomain.VOCABULARY, C1SkillDomain.COLLOCATIONS -> setOf("FEATURE", "KULTUR", "WISSEN")
        C1SkillDomain.READING -> setOf("KULTUR", "HOERSPIEL")
        C1SkillDomain.LISTENING, C1SkillDomain.RETENTION, C1SkillDomain.TRANSFER -> setOf("FEATURE", "WISSEN", "GESCHICHTE")
        C1SkillDomain.GRAMMAR, C1SkillDomain.WRITING -> setOf("FEATURE", "POLITIK")
    }

    fun pick(
        feeds: List<PodcastFeedSpec>,
        weakSkills: List<C1SkillDomain>,
        interestTags: Set<String> = emptySet(),
        usedFeedIds: Set<String> = emptySet(),
        count: Int = 6,
        seed: Long = 0L
    ): List<PodcastFeedSpec> {
        if (count <= 0) return emptyList()
        val wanted = weakSkills.flatMap { tagsForSkill(it) }.toSet()
        val interests = interestTags.map { it.uppercase() }.toSet()
        val rnd = Random(seed)
        return feeds
            .filter { it.tags.isNotEmpty() }
            .map { f ->
                val skillHits = f.tags.count { it in wanted }
                val interestHits = f.tags.count { it in interests }
                val fresh = if (f.id in usedFeedIds) -4.0 else 0.0
                f to (skillHits * 3.0 + interestHits * 2.0 + fresh + rnd.nextDouble() * 0.9)
            }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(count)
    }
}
