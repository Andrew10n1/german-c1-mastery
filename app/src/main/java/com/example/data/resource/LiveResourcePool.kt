package com.example.data.resource

import com.example.domain.model.C1SkillDomain

/**
 * In-memory pool of the latest fetched live resources (30 Nov 2026).
 *
 * Entdecken and a startup warm-up fill it. The daily plan only READS it, so
 * building the Tagesplan never waits on the network. When the pool is empty
 * (first launch offline) the plan falls back to its local reading bank.
 * Only feed-backed items that open in the in-app reader (articles) or player
 * (podcasts) are offered; portal cards and rights-protected originals are not.
 */
object LiveResourcePool {

    data class Pick(val id: String, val title: String, val sourceName: String, val url: String)

    @Volatile
    private var items: List<GermanLearningResource> = emptyList()

    fun update(resources: List<GermanLearningResource>) {
        val live = resources.filter {
            it.origin != ResourceOrigin.CURATED &&
                !it.preferOriginal &&
                (it.format == GermanResourceFormat.ARTICLE ||
                    it.format == GermanResourceFormat.VISUAL_MAGAZINE ||
                    it.format == GermanResourceFormat.PODCAST)
        }
        if (live.isNotEmpty()) items = live
    }

    fun find(resourceId: String): GermanLearningResource? = items.firstOrNull { it.id == resourceId }

    /** Snapshot used by daily source selection; the pool remains immutable to callers. */
    fun snapshot(): List<GermanLearningResource> = items.toList()

    /**
     * Deterministic pick for the day: prefers items related to [skill], then
     * rotates by [rotation] so different stints get different sources.
     */
    fun pick(skill: C1SkillDomain?, rotation: Int): Pick? {
        val pool = items
        if (pool.isEmpty()) return null
        val matching = skill?.let { s -> pool.filter { s in it.relatedSkills } }.orEmpty()
        val source = matching.ifEmpty { pool }
        val chosen = source[Math.floorMod(rotation, source.size)]
        return Pick(chosen.id, chosen.title, chosen.sourceName, chosen.url)
    }
}
