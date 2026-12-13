package com.example.domain.engine

import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.InterestTopics

/**
 * Chooses which newly discovered live articles to fetch in the background today (12 Dec 2026, resource pipeline).
 * Pure. The fetch itself goes through the existing reader path (NativeArticleRepository.loadWithCache), which refuses
 * paywalled pages and stores the body in the offline cache; the cache then feeds the daily "Text des Tages" pool.
 *
 * Rules: only feed items (never curated portal cards), only formats the reader opens, never preferOriginal sources,
 * never a URL already cached. Interest matches first, then one item per source in turn (round robin) so a single feed
 * cannot fill the pool. At most [max] per run keeps the traffic small (a handful of article pages a day).
 */
object ResourceHarvestPlanner {
    const val MAX_PER_RUN = 6

    /**
     * The learner's home region (owner, 12 Dec 2026: lives in Stuttgart, wants Stuttgart/Baden-Württemberg content and
     * Swabian listening). Always added to the topic preferences of the pipeline, so regional texts are fetched first and win
     * near-ties in the ranking. Like every interest it never outranks a better fit for the learner's mistakes and skills.
     */
    const val HOME_REGION_TOPIC = "Baden-Württemberg"

    fun withHomeRegion(interests: Set<String>): Set<String> = interests + HOME_REGION_TOPIC

    fun select(
        live: List<GermanLearningResource>,
        cachedUrls: Set<String>,
        interests: Set<String> = emptySet(),
        max: Int = MAX_PER_RUN
    ): List<GermanLearningResource> {
        if (max <= 0) return emptyList()
        val eligible = live.filter {
            !it.preferOriginal &&
                it.format in setOf(GermanResourceFormat.ARTICLE, GermanResourceFormat.VISUAL_MAGAZINE) &&
                it.url.startsWith("https://") &&
                it.url !in cachedUrls
        }.distinctBy { it.url }
        if (eligible.isEmpty()) return emptyList()
        val ordered = eligible.sortedByDescending { InterestTopics.matchCount(it, interests) } // stable: feed order inside groups
        val bySource = LinkedHashMap<String, ArrayDeque<GermanLearningResource>>()
        ordered.forEach { bySource.getOrPut(it.sourceName) { ArrayDeque() }.addLast(it) }
        val out = mutableListOf<GermanLearningResource>()
        while (out.size < max && bySource.values.any { it.isNotEmpty() }) {
            for (queue in bySource.values) {
                if (out.size >= max) break
                queue.removeFirstOrNull()?.let { out += it }
            }
        }
        return out
    }

    /**
     * Orders [items] by [tier] (lower first) and rotates each tier by [day], so a run reads the best tier first but
     * every source in it comes up over the days instead of the same first few every time.
     */
    fun <T> rotateWithinTiers(items: List<T>, day: Long, tier: (T) -> Int): List<T> =
        items.groupBy(tier).toSortedMap().values.flatMap { group ->
            val k = Math.floorMod(day, group.size.toLong()).toInt()
            group.drop(k) + group.take(k)
        }
}
