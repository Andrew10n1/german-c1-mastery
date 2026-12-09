package com.example.data.resource

import com.example.domain.engine.RealVideoAttachment
import com.example.domain.engine.VideoSourcePolicy
import com.example.domain.model.C1SkillDomain

/**
 * In-memory pool of publisher video episodes from the video feeds (8 Dec 2026).
 *
 * Filled by a startup warm-up after a successful feed fetch (same shape as [LiveResourcePool]); the daily plan only
 * READS it, so building the Tagesplan never waits on the network. Empty offline / on first launch: then
 * [attachmentFor] is null and the listening beat is exactly what it was before. Only direct files that
 * [VideoSourcePolicy.isPermittedDirectMedia] allows are kept, so nothing here can bypass the source policy.
 */
object LiveVideoPool {

    @Volatile
    private var items: List<RealVideoAttachment> = emptyList()

    /** YouTube channel videos (official embed); kept apart so a feed refresh of one kind never wipes the other. */
    @Volatile
    private var youTubeItems: List<RealVideoAttachment> = emptyList()

    /** Keeps permitted direct media only; an update with no usable item leaves the previous pool untouched. */
    fun update(candidates: List<RealVideoAttachment>) {
        val usable = candidates.filter {
            it.title.isNotBlank() && it.sourceName.isNotBlank() && VideoSourcePolicy.isPermittedDirectMedia(it.videoUrl)
        }.distinctBy { it.videoUrl }
        if (usable.isNotEmpty()) items = usable
    }

    /** Newest [limit] episodes of a video feed that carry a direct file; [feedPageUrl] is the source link when an episode has none. */
    fun updateFromEpisodes(episodes: List<com.example.audio.PodcastEpisodeItem>, feedPageUrl: String, limit: Int = 3) {
        update(
            episodes.filter { it.videoUrl != null }.take(limit).map {
                RealVideoAttachment(
                    id = "${it.feedId}:${it.videoUrl.hashCode().toUInt()}",
                    title = it.title,
                    sourceName = it.sourceName,
                    pageUrl = it.sourceUrl ?: feedPageUrl,
                    videoUrl = it.videoUrl.orEmpty()
                )
            }
        )
    }

    /**
     * YouTube channel videos (9 Dec 2026). Only valid 11-character ids are kept, Shorts are left out by the caller, and the
     * attachment carries the channel's interest topics so [attachmentFor] can prefer them. An update with nothing usable keeps the previous list.
     */
    fun updateFromYouTube(videos: List<com.example.youtube.YouTubeVideoItem>, channel: com.example.youtube.YouTubeChannelSource, limit: Int = 4, isBlocked: (String) -> Boolean = { false }) {
        val usable = videos.filter { !it.isShort && com.example.youtube.YouTubeEmbed.isValidId(it.videoId) && it.title.isNotBlank() && !isBlocked(it.videoId) }
            .take(limit).map {
                RealVideoAttachment(
                    id = "yt:${it.videoId}", title = it.title, sourceName = "${channel.name} (YouTube)",
                    pageUrl = com.example.youtube.YouTubeEmbed.watchUrl(it.videoId),
                    videoUrl = com.example.youtube.YouTubeEmbed.embedUrl(it.videoId),
                    youTubeId = it.videoId, topics = channel.topics
                )
            }
        if (usable.isNotEmpty()) youTubeItems = (youTubeItems.filter { y -> y.sourceName != usable.first().sourceName } + usable).takeLast(24)
    }

    fun snapshot(): List<RealVideoAttachment> = (items + youTubeItems).toList()

    /** Test hook and offline reset. */
    fun clear() {
        items = emptyList()
        youTubeItems = emptyList()
    }

    /**
     * The day's video, or null. Offered only on days whose weekly focus includes LISTENING (Tuesday, Saturday), so a
     * session carries at most one real-media attachment and only where it serves the day's skill.
     */
    fun attachmentFor(focusSkills: Set<C1SkillDomain>, rotation: Int, interests: Set<String> = emptySet()): RealVideoAttachment? {
        if (C1SkillDomain.LISTENING !in focusSkills) return null
        val pool = items + youTubeItems
        if (pool.isEmpty()) return null
        val preferred = InterestTopics.preferMatching(pool, interests, rotation) { it.topics + InterestTopics.topicsOfText(it.title, it.sourceName) }
        return preferred[Math.floorMod(rotation, preferred.size)]
    }
}
