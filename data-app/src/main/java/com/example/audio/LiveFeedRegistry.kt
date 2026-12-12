package com.example.audio

import android.content.Context
import android.util.Log
import org.json.JSONObject

/**
 * One live podcast feed from `assets/podcasts/feed_registry.json` (12 Dec 2026, design:
 * docs/listening_living_catalogue_design.md, wiring note: docs/instinct/2026-12-12-live-feeds.md).
 *
 * The registry only holds feed metadata. Episodes, audio and transcripts come from the publisher's own
 * RSS feed at open time through [PodcastRssClient.fetchFeed]; nothing is copied into the app.
 * [transcriptInFeed] records what a check of the live feed found on [transcriptCheckedOn]: true = items carry
 * `<podcast:transcript>`, false = checked and none, null = not checked. The app still decides per episode
 * from the fetched feed, so a stale flag never shows a transcript that is not there.
 */
data class LiveFeed(
    val id: String,
    val title: String,
    val publisher: String,
    val feedUrl: String,
    val websiteUrl: String,
    val register: String,
    val topicsDe: List<String>,
    val priority: Int,
    val notesDe: String,
    val warningDe: String?,
    val transcriptInFeed: Boolean?,
    val transcriptCheckedOn: String?,
    /** Region the feed comes from (12 Dec 2026: "Baden-Württemberg" for Stuttgart and Swabian feeds), else null. */
    val regionDe: String? = null,
    /** Explore source tag; [SWABIAN_TAG] marks real Swabian dialect in the audio. */
    val sourceTag: String? = null
) {
    val isSwabian: Boolean get() = sourceTag == SWABIAN_TAG

    /** Spec for [PodcastRssClient.fetchFeed]. The `reg_` prefix keeps its cache file apart from catalogue feeds. */
    fun toFeedSpec(): PodcastFeedSpec = PodcastFeedSpec(
        id = "reg_$id",
        name = title,
        categoryDe = publisher,
        rssUrl = feedUrl,
        websiteUrl = websiteUrl
    )

    /** Learner-facing register label, e.g. "umgangssprachlich". */
    val registerDe: String get() = when (register) {
        "umgangssprachlich" -> "umgangssprachlich"
        "gemischt" -> "locker bis sachlich"
        "standardsprachlich" -> "Standardsprache"
        else -> register
    }
}

/** Same tag the Explore screen labels "Schwäbisch". */
const val SWABIAN_TAG = "REGIONAL_SWABIAN"

data class LiveFeedRegistry(val feeds: List<LiveFeed>, val skipped: List<String>) {
    companion object {
        val EMPTY = LiveFeedRegistry(emptyList(), emptyList())
    }
}

object LiveFeedRegistryLoader {
    private const val TAG = "LiveFeedRegistry"
    const val FILE = "podcasts/feed_registry.json"
    private val REGISTERS = setOf("umgangssprachlich", "gemischt", "standardsprachlich")
    private val SOURCE_TAGS = setOf(SWABIAN_TAG)

    /** Failure = file missing or not JSON. An empty list is a success. */
    fun load(context: Context?): Result<LiveFeedRegistry> {
        if (context == null) return Result.failure(IllegalStateException("no context"))
        return runCatching {
            val raw = context.assets.open(FILE).bufferedReader().use { it.readText() }
            parse(JSONObject(raw))
        }.onFailure { runCatching { Log.w(TAG, "$FILE unusable: ${it.message}") } }
    }

    /**
     * Active feeds only, ordered: feeds with a published transcript first, regional feeds first within each group, then by `priority` (1 = core),
     * then file order. A broken entry is skipped and listed in [LiveFeedRegistry.skipped]; it never
     * takes the other feeds down.
     */
    fun parse(root: JSONObject): LiveFeedRegistry {
        val skipped = mutableListOf<String>()
        val feeds = mutableListOf<LiveFeed>()
        val arr = root.optJSONArray("feeds")
        if (arr != null) for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (!o.optBoolean("active", false)) continue
            runCatching { parseFeed(o, feeds) }
                .onSuccess { feeds += it }
                .onFailure { skipped += "${o.optString("id", "?")}: ${it.message}" }
        }
        skipped.forEach { runCatching { Log.w(TAG, "skipped $it") } }
        val ordered = feeds.withIndex().sortedWith(
            compareBy<IndexedValue<LiveFeed>>(
                { if (it.value.transcriptInFeed == true) 0 else 1 },
                // 12 Dec 2026: the learner lives in Stuttgart, so regional feeds lead their group.
                { if (it.value.regionDe != null) 0 else 1 },
                { it.value.priority },
                { it.index }
            )
        ).map { it.value }
        return LiveFeedRegistry(ordered, skipped)
    }

    private fun JSONObject.optNonBlank(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).trim().takeIf { it.isNotEmpty() }

    private fun parseFeed(o: JSONObject, seen: List<LiveFeed>): LiveFeed {
        val id = requireNotNull(o.optNonBlank("id")) { "missing id" }
        require(id.matches(Regex("[a-z0-9_]+"))) { "id must be lower snake case" }
        require(seen.none { it.id == id }) { "duplicate id" }
        val feedUrl = requireNotNull(o.optNonBlank("feedUrl")) { "missing feedUrl" }
        require(feedUrl.startsWith("https://")) { "feedUrl must be https" }
        require(seen.none { it.feedUrl == feedUrl }) { "duplicate feedUrl" }
        val website = requireNotNull(o.optNonBlank("websiteUrl")) { "missing websiteUrl" }
        require(website.startsWith("https://")) { "websiteUrl must be https" }
        val register = o.optNonBlank("register") ?: "gemischt"
        require(register in REGISTERS) { "unknown register $register" }
        val priority = o.optInt("priority", 2)
        require(priority in 1..3) { "priority must be 1..3" }
        val topics = o.optJSONArray("topicsDe")?.let { t ->
            (0 until t.length()).mapNotNull { t.optString(it).trim().takeIf { s -> s.isNotEmpty() } }
        }.orEmpty()
        val transcriptInFeed = if (!o.has("transcriptInFeed") || o.isNull("transcriptInFeed")) null else o.getBoolean("transcriptInFeed")
        val checkedOn = o.optNonBlank("transcriptCheckedOn")
        require(transcriptInFeed == null || checkedOn != null) { "transcriptInFeed needs transcriptCheckedOn" }
        val sourceTag = o.optNonBlank("sourceTag")
        require(sourceTag == null || sourceTag in SOURCE_TAGS) { "unknown sourceTag $sourceTag" }
        return LiveFeed(
            id = id,
            title = requireNotNull(o.optNonBlank("title")) { "missing title" },
            publisher = requireNotNull(o.optNonBlank("publisher")) { "missing publisher" },
            feedUrl = feedUrl,
            websiteUrl = website,
            register = register,
            topicsDe = topics,
            priority = priority,
            notesDe = o.optNonBlank("notesDe").orEmpty(),
            warningDe = o.optNonBlank("warningDe"),
            transcriptInFeed = transcriptInFeed,
            transcriptCheckedOn = checkedOn,
            regionDe = o.optNonBlank("regionDe"),
            sourceTag = sourceTag
        )
    }
}
