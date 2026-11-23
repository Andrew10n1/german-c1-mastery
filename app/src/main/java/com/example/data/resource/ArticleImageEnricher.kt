package com.example.data.resource

import kotlinx.coroutines.CancellationException
import java.util.concurrent.ConcurrentHashMap

/**
 * Write-back bridge for topic imagery. The article lesson projection is
 * synchronous, but harvesting a publisher's own og:image needs a network
 * fetch. A suspending warm step (session preparation) fills this cache; the
 * synchronous projection reads it. A cached empty marker means "fetched, no
 * usable image": the beat honestly keeps the icon band and the projection
 * does not re-fetch on every recompute.
 *
 * Honesty rules enforced here: only the publisher's own declared image URL
 * (https) ever enters the cache - never a stock substitute - and sources
 * that require visiting the provider (preferOriginal) are never fetched.
 */
object ArticleImageEnricher {
    private const val NO_IMAGE = ""
    private val images = ConcurrentHashMap<String, String>()

    /** The harvested publisher image for a resource, or null when none is known. */
    fun cachedImageUrl(resourceId: String): String? =
        images[resourceId]?.takeIf { it != NO_IMAGE }

    /** True once a resource was fetched (with or without a resulting image). */
    fun isResolved(resourceId: String): Boolean = images.containsKey(resourceId)

    /**
     * Fetch and cache the og:image for each eligible resource. Idempotent;
     * already-resolved ids are skipped. Eligibility mirrors
     * NativeArticleRepository.load: article-like formats, never preferOriginal.
     */
    suspend fun warm(
        resources: List<GermanLearningResource>,
        fetch: suspend (GermanLearningResource) -> String? = {
            NativeArticleRepository.load(it).getOrNull()?.imageUrl
        }
    ) {
        for (resource in resources) {
            if (images.containsKey(resource.id)) continue
            if (resource.preferOriginal) continue
            if (resource.format !in setOf(
                    GermanResourceFormat.ARTICLE,
                    GermanResourceFormat.VISUAL_MAGAZINE
                )
            ) continue
            val url = try {
                fetch(resource)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                null
            }
            images[resource.id] = url?.takeIf { it.startsWith("https://") } ?: NO_IMAGE
        }
    }

    /** Test hook: drop all cached entries. */
    fun clear() = images.clear()
}
