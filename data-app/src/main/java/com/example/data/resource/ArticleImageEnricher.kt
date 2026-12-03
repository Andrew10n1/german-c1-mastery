package com.example.data.resource

import kotlinx.coroutines.CancellationException
import java.util.Collections
import java.util.LinkedHashMap
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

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
 *
 * D27 (29 Nov 2026): the cache was an unbounded ConcurrentHashMap and a
 * "no image" verdict was cached forever (process lifetime). It is now an
 * access-ordered LRU capped at MAX_ENTRIES, and a NO_IMAGE entry expires
 * after NO_IMAGE_TTL_MS so a publisher adding an og:image later in the
 * same session is picked up on the next warm(). Positive entries never
 * expire — publisher images are stable — the LRU bounds them instead.
 */
object ArticleImageEnricher {
    private const val NO_IMAGE = ""
    private const val MAX_ENTRIES = 600
    /** At most this many image lookups run at once (3 Dec 2026, Instinct: the 16-item cap is gone). */
    const val MAX_CONCURRENT_FETCHES = 4
    private const val NO_IMAGE_TTL_MS = 60L * 60 * 1000

    private data class Entry(val url: String, val storedAtMs: Long)

    private val images: MutableMap<String, Entry> = Collections.synchronizedMap(
        object : LinkedHashMap<String, Entry>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?): Boolean =
                size > MAX_ENTRIES
        }
    )

    /** The harvested publisher image for a resource, or null when none is known. */
    fun cachedImageUrl(resourceId: String): String? =
        images[resourceId]?.url?.takeIf { it != NO_IMAGE }

    /** True once a resource was fetched (with or without a resulting image). */
    fun isResolved(resourceId: String): Boolean {
        val entry = images[resourceId] ?: return false
        // An expired "no image" verdict is unresolved: the next warm() retries it.
        if (entry.url == NO_IMAGE && System.currentTimeMillis() - entry.storedAtMs > NO_IMAGE_TTL_MS) return false
        return true
    }

    /**
     * Fetch and cache the og:image for each eligible resource. Idempotent;
     * already-resolved ids are skipped. Eligibility mirrors
     * NativeArticleRepository.load: article-like formats, never preferOriginal.
     */
    suspend fun warm(
        resources: List<GermanLearningResource>,
        fetch: suspend (GermanLearningResource) -> String? = {
            NativeArticleRepository.leadImage(it)
        }
    ) {
        val pending = resources.filter { isEligible(it) && !isResolved(it.id) }.distinctBy { it.id }
        val gate = Semaphore(MAX_CONCURRENT_FETCHES)
        coroutineScope {
            pending.map { resource ->
                async {
                    gate.withPermit {
                        val url = try {
                            fetch(resource)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            null
                        }
                        images[resource.id] = Entry(
                            url?.takeIf { it.startsWith("https://") } ?: NO_IMAGE,
                            System.currentTimeMillis()
                        )
                    }
                }
            }.awaitAll()
        }
    }

    /**
     * 3 Dec 2026 (Instinct): the original image for every feed format. Podcasts use the
     * RSS episode or channel artwork ([podcastArtwork] takes the verified feed id), videos
     * use the platform's own thumbnail for the video, everything else the page og:image.
     */
    suspend fun warmAll(
        resources: List<GermanLearningResource>,
        podcastArtwork: suspend (feedId: String) -> String? = { null }
    ) = warm(resources) { r ->
        when (r.format) {
            GermanResourceFormat.PODCAST ->
                r.podcastFeedId?.let { podcastArtwork(it) } ?: NativeArticleRepository.leadImage(r)
            GermanResourceFormat.VIDEO ->
                youTubeThumbnail(r.url) ?: NativeArticleRepository.leadImage(r)
            else -> NativeArticleRepository.leadImage(r)
        }
    }

    /** Article, magazine, video and podcast items are eligible; preferOriginal only for RSS podcasts. */
    fun isEligible(resource: GermanLearningResource): Boolean {
        if (resource.format !in setOf(
                GermanResourceFormat.ARTICLE,
                GermanResourceFormat.VISUAL_MAGAZINE,
                GermanResourceFormat.VIDEO,
                GermanResourceFormat.PODCAST
            )
        ) return false
        if (resource.preferOriginal) {
            return resource.format == GermanResourceFormat.PODCAST && resource.podcastFeedId != null
        }
        return true
    }

    private val youTubeId = Regex("^[A-Za-z0-9_-]{11}$")

    /** The video's own YouTube thumbnail, or null for channel, playlist and non-YouTube URLs. */
    fun youTubeThumbnail(url: String): String? {
        val uri = runCatching { java.net.URI(url) }.getOrNull() ?: return null
        val host = uri.host?.lowercase()?.removePrefix("www.")?.removePrefix("m.") ?: return null
        val id = when (host) {
            "youtu.be" -> uri.path?.trim('/')?.substringBefore('/')
            "youtube.com", "youtube-nocookie.com" -> {
                val path = uri.path.orEmpty()
                when {
                    path == "/watch" -> uri.rawQuery.orEmpty().split('&')
                        .firstOrNull { it.startsWith("v=") }?.removePrefix("v=")
                    path.startsWith("/shorts/") || path.startsWith("/embed/") || path.startsWith("/live/") ->
                        path.split('/').getOrNull(2)
                    else -> null
                }
            }
            else -> null
        }
        return id?.takeIf { youTubeId.matches(it) }?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }
    }

    /** Test hook: drop all cached entries. */
    fun clear() = images.clear()
}
