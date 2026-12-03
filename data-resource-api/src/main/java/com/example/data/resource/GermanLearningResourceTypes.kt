package com.example.data.resource

import com.example.domain.model.C1SkillDomain

enum class GermanResourceFormat {
    ARTICLE,
    VISUAL_MAGAZINE,
    VIDEO,
    PODCAST,
    NEWS_BRIEF,
    NEWS_ANALYSIS,
    SCIENCE_TALK,
    LEARNING_REFERENCE
}

enum class ResourceOrigin { CURATED, LIVE_FEED, CACHED_FEED, STALE_FEED }

/**
 * §12.5 content verification lifecycle. Maps the app's existing [ResourceOrigin]
 * signals onto the spec's explicit states so Entdecken can show honest status
 * instead of implying every source is available.
 */
enum class ResourceVerificationState {
    DISCOVERED,   // seen in a feed / catalog, not yet checked
    VERIFIED,     // source existence + German language checked
    AVAILABLE,    // verified and currently reachable
    EXPIRED,      // was available, now unreachable
    UNAVAILABLE;  // known-bad source (paywall/broken/unsupported)

    companion object {
        fun from(origin: ResourceOrigin, reachable: Boolean = true): ResourceVerificationState =
            when (origin) {
                ResourceOrigin.CURATED -> if (reachable) AVAILABLE else EXPIRED
                ResourceOrigin.LIVE_FEED -> if (reachable) VERIFIED else UNAVAILABLE
                ResourceOrigin.CACHED_FEED -> VERIFIED
                ResourceOrigin.STALE_FEED -> EXPIRED
            }
    }
}

data class GermanLearningResource(
    val id: String,
    val title: String,
    val sourceName: String,
    val url: String,
    val format: GermanResourceFormat,
    val summaryDe: String,
    val publishedAt: String?,
    val relatedSkills: Set<C1SkillDomain>,
    val accessNoteDe: String,
    val sourceTextContextDe: String? = null,
    val origin: ResourceOrigin = ResourceOrigin.CURATED,
    // Curriculum role of this source (e.g. visual primary entry, argumentation
    // reading) and how a session should use it. Sources are the learning
    // backbone with defined roles, not optional links.
    val roleDe: String? = null,
    val sessionUseDe: String? = null,
    val sourceTags: Set<String> = emptySet(),
    val practiceTier: String? = null,
    val preferOriginal: Boolean = false,
    val licenceUrl: String? = null,
    val companionUrl: String? = null,
    /** Live RSS feed id when this resource was produced from a feed; enables in-app playback. */
    val podcastFeedId: String? = null,
    // Topic image for visual-first cards (the owner's visual rule: real imagery,
    // not icon bands). Curated entries may pin a known-good image; feed items
    // fill it from og:image at fetch time. No licenceUrl/credit, no render.
    val imageUrl: String? = null,
    val imageCreditDe: String? = null,
    /** Domain key into the shared hero photography (DomainHeroes.kt); renders
     *  the full-bleed band on visual-first cards even without a network image. */
    val heroDomain: String? = null,
    /** Real length for card labels: media length in seconds (RSS itunes:duration / video metadata). Null when the source gave none. */
    val durationSeconds: Int? = null,
    /** Real word count of the full article text, for "N MIN LESEN". Null when the full text is not known. */
    val wordCount: Int? = null,
    /** Interest topics of the source feed (InterestTopics.ALL names), set from the feed definition. */
    val topics: Set<String> = emptySet(),
    /** §12.5 verification lifecycle state; derived from origin + reachability. */
    val verificationState: ResourceVerificationState = ResourceVerificationState.from(origin)
)

data class ResourceDiscoveryReport(
    val resources: List<GermanLearningResource>,
    val feedFailures: List<String>
)
