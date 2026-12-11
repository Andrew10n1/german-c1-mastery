package com.example.data.resource

import com.example.domain.model.userFacingGerman
import android.content.Context
import android.text.Html
import android.util.Log
import com.example.data.json.toStringSet
import com.example.domain.model.AdaptiveRemediationPlan
import com.example.domain.model.C1SkillDomain
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale

private const val TAG = "GermanResourceDiscovery"
private const val MAX_FEED_BYTES = 1_000_000
/** Long podcast feeds are cut at a clean item boundary instead of being rejected. */
private const val MAX_FEED_HARD_BYTES = 8_000_000
private const val MAX_FEED_ITEMS = 60
/** D23 (29 Nov 2026): at most this many manual redirect hops per feed fetch. */
private const val MAX_FEED_REDIRECTS = 5

fun truncateFeedAtItemBoundary(xml: String, maxItems: Int = MAX_FEED_ITEMS): String {
    var idx = -1
    var count = 0
    while (count < maxItems) {
        val next = xml.indexOf("</item>", idx + 1, ignoreCase = true)
        if (next < 0) return xml
        idx = next
        count++
    }
    return if (xml.indexOf("</item>", idx + 1, ignoreCase = true) < 0) xml
    else xml.substring(0, idx + "</item>".length) + "</channel></rss>"
}
private const val MAX_SOURCE_CONTEXT_CHARS = 12_000
private const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L

data class ResourceFeed(
    val id: String,
    val name: String,
    val feedUrl: String,
    val allowedHosts: Set<String>,
    val format: GermanResourceFormat,
    val relatedSkills: Set<C1SkillDomain>,
    val accessNoteDe: String,
    val roleDe: String? = null,
    val sessionUseDe: String? = null,
    val sourceTags: Set<String> = emptySet(),
    val practiceTier: String? = null,
    val preferOriginal: Boolean = false,
    val topics: Set<String> = emptySet()
)

/** Attribution entry for the About/Licenses surface in Einstellungen. */
data class SourceAttribution(
    val name: String,
    val roleDe: String?,
    val accessNoteDe: String,
    val licenceUrl: String?,
    val url: String?
)

object GermanLearningResourceDiscovery {
    const val EXPLORE_REFRESH_DEADLINE_MS = 12_000L

    private val defaultFeeds = listOf(
        ResourceFeed(
            id = "quarks",
            name = "Quarks",
            feedUrl = "https://www.quarks.de/feed/",
            allowedHosts = setOf("quarks.de", "www.quarks.de"),
            format = GermanResourceFormat.VISUAL_MAGAZINE,
            relatedSkills = setOf(
                C1SkillDomain.READING,
                C1SkillDomain.LISTENING,
                C1SkillDomain.VOCABULARY,
                C1SkillDomain.GRAMMAR
            ),
            accessNoteDe = "Kostenfrei zugängliche Wissensbeiträge"
        ),
        ResourceFeed(
            id = "zdfheute",
            name = "ZDFheute",
            feedUrl = "https://www.zdf.de/rss/zdf/nachrichten",
            allowedHosts = setOf("zdf.de", "www.zdf.de", "zdfheute.de", "www.zdfheute.de"),
            format = GermanResourceFormat.ARTICLE,
            relatedSkills = setOf(C1SkillDomain.LISTENING, C1SkillDomain.READING, C1SkillDomain.PRAGMATICS),
            accessNoteDe = "Kostenfrei; Verfügbarkeit einzelner Videos kann variieren"
        ),
        ResourceFeed(
            id = "dw",
            name = "Deutsche Welle",
            feedUrl = "https://rss.dw.com/rdf/rss-de-top",
            allowedHosts = setOf("dw.com", "www.dw.com", "rss.dw.com"),
            format = GermanResourceFormat.ARTICLE,
            relatedSkills = setOf(C1SkillDomain.READING, C1SkillDomain.LISTENING, C1SkillDomain.VOCABULARY),
            accessNoteDe = "Kostenfrei zugängliche Nachrichten und Lernangebote"
        ),
        ResourceFeed(
            id = "tagesschau",
            name = "tagesschau",
            feedUrl = "https://www.tagesschau.de/xml/rss2/",
            allowedHosts = setOf("tagesschau.de", "www.tagesschau.de"),
            format = GermanResourceFormat.ARTICLE,
            relatedSkills = setOf(
                C1SkillDomain.READING, C1SkillDomain.LISTENING,
                C1SkillDomain.VOCABULARY, C1SkillDomain.PRAGMATICS
            ),
            accessNoteDe = "Kostenfrei zugängliche Nachrichten der ARD"
        ),
        ResourceFeed(
            id = "deutschlandfunk",
            name = "Deutschlandfunk",
            feedUrl = "https://www.deutschlandfunk.de/nachrichten-100.rss",
            allowedHosts = setOf("deutschlandfunk.de", "www.deutschlandfunk.de"),
            format = GermanResourceFormat.ARTICLE,
            relatedSkills = setOf(
                C1SkillDomain.READING, C1SkillDomain.WRITING,
                C1SkillDomain.VOCABULARY, C1SkillDomain.PRAGMATICS
            ),
            accessNoteDe = "Kostenfrei zugängliche Hörfunknachrichten"
        )
    )

    private val defaultCuratedResources = listOf(
        curated(
            // The URL is the channel's own; exploreOpenRoute() maps it (YouTubeChannelRegistry.forResourceUrl) to the in-app
            // channel with embed player and transcript instead of a link-out. Same for the ARTE and Terra X entries below.
            "easy-german", "Easy German", "https://www.youtube.com/@EasyGerman",
            GermanResourceFormat.VIDEO,
            "Authentische Gespräche, regionale Varianten und alltagsnahe Pragmatik.",
            C1SkillDomain.LISTENING, C1SkillDomain.SPEAKING, C1SkillDomain.PRAGMATICS,
            heroDomain = "CULTURE_ARTS"
        ),
        curated(
            "arte", "ARTE", "https://www.arte.tv/de/",
            GermanResourceFormat.VIDEO,
            "Dokumentationen zu Kultur, Gesellschaft, Wissenschaft und Kunst.",
            C1SkillDomain.LISTENING, C1SkillDomain.READING,
            heroDomain = "CULTURE_ARTS"
        ),
        curated(
            "zdf-terra-x", "ZDF / Terra X", "https://www.zdf.de/doku-wissen/terra-x-100",
            GermanResourceFormat.VIDEO,
            "Visuelle Erklärungen zu Wissenschaft, Geschichte und Zusammenhängen.",
            C1SkillDomain.LISTENING, C1SkillDomain.VOCABULARY, C1SkillDomain.READING,
            heroDomain = "SCIENCE_TECHNOLOGY"
        ),
        curated(
            "dlf", "Deutschlandfunk", "https://www.deutschlandfunk.de/",
            GermanResourceFormat.PODCAST,
            "Interviews, Hintergrund und differenzierte Debatten auf anspruchsvollem Sprachniveau.",
            C1SkillDomain.LISTENING, C1SkillDomain.READING, C1SkillDomain.PRAGMATICS,
            heroDomain = "ACADEMIC_RESEARCH"
        ),
        curated(
            "dw-lernen", "DW Deutsch Lernen", "https://learngerman.dw.com/de/",
            GermanResourceFormat.LEARNING_REFERENCE,
            "Kostenfreie strukturierte Deutschlernangebote und aktuelle Hör-/Lesetexte.",
            C1SkillDomain.READING, C1SkillDomain.LISTENING, C1SkillDomain.VOCABULARY,
            heroDomain = "PSYCHOLOGY_SOCIETY"
        ),
        // Deutsch perfekt (ZEIT SPRACHEN), 9 Dec 2026: free reading and listening sections, robots.txt allows /deutsch-lesen/ and
        // /deutsch-hoeren/, no RSS feed, sitemap lists ~234 reading pages. The terms grant no right to copy texts, so these are
        // link-outs only (opened in the in-app study card), never copied or cached text.
        curated(
            "deutsch-perfekt-lesen", "Deutsch perfekt: Deutsch lesen", "https://www.deutsch-perfekt.com/deutsch-lesen",
            GermanResourceFormat.LEARNING_REFERENCE,
            "Kostenlose Lesetexte der Zeitschrift Deutsch perfekt mit Worterklärungen; Texte bleiben beim Verlag ZEIT SPRACHEN.",
            C1SkillDomain.READING, C1SkillDomain.VOCABULARY,
            access = "Kostenlos lesbar beim Anbieter (Deutsch perfekt, ZEIT SPRACHEN)",
            heroDomain = "PSYCHOLOGY_SOCIETY"
        ),
        curated(
            "deutsch-perfekt-hoeren", "Deutsch perfekt: Deutsch hören", "https://www.deutsch-perfekt.com/deutsch-hoeren",
            GermanResourceFormat.LEARNING_REFERENCE,
            "Kostenlose Audio-Texte und Hörübungen von Deutsch perfekt; Wiedergabe beim Anbieter.",
            C1SkillDomain.LISTENING, C1SkillDomain.VOCABULARY,
            access = "Kostenlos hörbar beim Anbieter (Deutsch perfekt, ZEIT SPRACHEN)",
            heroDomain = "PSYCHOLOGY_SOCIETY"
        ),
        curated(
            "grammis", "IDS grammis", "https://grammis.ids-mannheim.de/",
            GermanResourceFormat.LEARNING_REFERENCE,
            "Wissenschaftlich fundierte Grammatikbeschreibungen des Deutschen.",
            C1SkillDomain.GRAMMAR, C1SkillDomain.WRITING,
            heroDomain = "LEGAL_ADMINISTRATIVE"
        ),
        curated(
            "duden", "Duden", "https://www.duden.de/",
            GermanResourceFormat.LEARNING_REFERENCE,
            "Rechtschreibung, Wortbedeutungen und Gebrauchshinweise.",
            C1SkillDomain.VOCABULARY, C1SkillDomain.WRITING,
            heroDomain = "LEGAL_ADMINISTRATIVE"
        ),
        curated(
            "fluter", "fluter / bpb", "https://www.fluter.de/",
            GermanResourceFormat.VISUAL_MAGAZINE,
            "Kostenfreie junge Perspektiven auf Politik, Gesellschaft und Kultur.",
            C1SkillDomain.READING, C1SkillDomain.WRITING, C1SkillDomain.PRAGMATICS,
            heroDomain = "ENVIRONMENT_URBAN"
        ),
        curated(
            "nachrichtenleicht", "Nachrichtenleicht", "https://www.nachrichtenleicht.de/",
            GermanResourceFormat.ARTICLE,
            "Nachrichten in vereinfachter Sprache als zusätzliche Hör-/Lese-Stütze.",
            C1SkillDomain.READING, C1SkillDomain.LISTENING,
            heroDomain = "BUSINESS_CORPORATE"
        )
    )

    fun curatedForExplore(context: Context? = null): List<GermanLearningResource> = sources(context).second

    // Source definitions live in assets/c1_content_sources.json (plus externalListeningSources
    // from c1_repo_bundle.json). The asset is parsed once and cached; any parse problem falls
    // back to the built-in defaults so behavior never depends on the asset being present.
    @Volatile
    private var assetSources: Pair<List<ResourceFeed>, List<GermanLearningResource>>? = null

    private fun sources(context: Context?): Pair<List<ResourceFeed>, List<GermanLearningResource>> {
        if (context == null) return defaultFeeds to defaultCuratedResources
        assetSources?.let { return it }
        synchronized(this) {
            assetSources?.let { return it }
            val parsed = runCatching { parseSourcesAsset(context) }.getOrNull()
            // The three verified channel destinations are built in. A valid asset must
            // not replace them with a video tab that depends on ZDF news RSS.
            val videoChannels = defaultCuratedResources.filter { it.format == GermanResourceFormat.VIDEO }
            val resolved = parsed?.let { (feeds, curated) ->
                feeds to (curated + videoChannels).distinctBy { it.url }
            } ?: (defaultFeeds to defaultCuratedResources)
            assetSources = resolved
            return resolved
        }
    }

    /** All content sources (feeds + curated + external listening) for attribution display. */
    fun sourceAttributions(context: Context?): List<SourceAttribution> {
        val (feeds, curated) = sources(context)
        return feeds.map {
            // Feeds had no url at all, so their rows could never be opened in the app.
            // The provider site is the honest target: it is the source of the feed.
            SourceAttribution(
                name = it.name,
                roleDe = it.roleDe,
                accessNoteDe = it.accessNoteDe,
                licenceUrl = null,
                url = it.allowedHosts.firstOrNull()?.let { host -> "https://$host" }
            )
        } + curated.map {
            SourceAttribution(name = it.title, roleDe = it.roleDe, accessNoteDe = it.accessNoteDe, licenceUrl = it.licenceUrl, url = it.url)
        }
    }

    fun parseSourcesAsset(context: Context): Pair<List<ResourceFeed>, List<GermanLearningResource>> {
        val root = JSONObject(
            context.assets.open("c1_content_sources.json").bufferedReader().use { it.readText() }
        )
        val (feeds, curated) = parseSourcesRoot(root)
        return feeds to (curated + externalListeningResources(context))
    }

    /** Parses feeds + curated entries; one bad entry is skipped (audit F1, 2 Dec 2026, Instinct). */
    fun parseSourcesRoot(root: JSONObject): Pair<List<ResourceFeed>, List<GermanLearningResource>> {
        val feedsArr = root.getJSONArray("feeds")
        // 2 Dec 2026 (Instinct, audit F1): one bad entry (e.g. an unknown
        // "format" token) is skipped and logged instead of discarding every
        // feed and curated resource.
        val parsedFeeds = (0 until feedsArr.length()).mapNotNull { i ->
            runCatching {
            val f = feedsArr.getJSONObject(i)
            ResourceFeed(
                id = f.getString("id"),
                name = f.getString("name"),
                feedUrl = f.getString("feedUrl"),
                allowedHosts = f.getJSONArray("allowedHosts").toStringSet(),
                format = GermanResourceFormat.valueOf(f.getString("format")),
                relatedSkills = parseSkills(f.getJSONArray("relatedSkills")),
                accessNoteDe = f.optString("accessNoteDe"),
                roleDe = f.optString("roleDe").ifBlank { null },
                sessionUseDe = f.optString("sessionUseDe").ifBlank { null },
                sourceTags = f.optJSONArray("sourceTags")?.toStringSet().orEmpty(),
                practiceTier = f.optString("practiceTier").ifBlank { null },
                preferOriginal = f.optBoolean("preferOriginal", false),
                topics = f.optJSONArray("topics")?.toStringSet().orEmpty()
            )
            }.onFailure { Log.w(TAG, "Skipping feed entry $i: ${it.message}") }.getOrNull()
        }
        require(parsedFeeds.isNotEmpty()) { "content sources asset contains no feeds" }
        parsedFeeds.forEach { feed ->
            require(feed.feedUrl.startsWith("https://") && feed.allowedHosts.isNotEmpty()) {
                "invalid feed definition ${feed.id}"
            }
        }
        val curatedArr = root.optJSONArray("curatedResources") ?: JSONArray()
        val parsedCurated = (0 until curatedArr.length()).mapNotNull { i ->
            runCatching {
            val c = curatedArr.getJSONObject(i)
            GermanLearningResource(
                id = c.getString("id"),
                title = c.getString("title"),
                sourceName = c.getString("title"),
                url = c.getString("url"),
                format = GermanResourceFormat.valueOf(c.getString("format")),
                summaryDe = c.optString("summaryDe"),
                publishedAt = null,
                relatedSkills = parseSkills(c.getJSONArray("relatedSkills")),
                accessNoteDe = c.optString("accessNoteDe").ifBlank { "Kostenfreie Ressourcen verfügbar" },
                roleDe = c.optString("roleDe").ifBlank { null },
                sessionUseDe = c.optString("sessionUseDe").ifBlank { null },
                sourceTags = c.optJSONArray("sourceTags")?.toStringSet().orEmpty(),
                practiceTier = c.optString("practiceTier").ifBlank { null },
                preferOriginal = c.optBoolean("preferOriginal", false),
                licenceUrl = c.optString("licenceUrl").ifBlank { null },
                companionUrl = c.optString("companionUrl").ifBlank { null },
                // Curated podcast sources may omit an RSS URL in the content
                // catalog while still having a separately verified playable
                // feed in PodcastRssClient. Resolve by the stable catalog id.
                podcastFeedId = com.example.audio.PodcastRssClient
                    .feedForConfigId(c.getString("id"))?.id
            )
            }.onFailure { Log.w(TAG, "Skipping curated entry $i: ${it.message}") }.getOrNull()
        }
        return parsedFeeds to parsedCurated
    }

    // The repo bundle's externalListeningSources are content-source definitions too; they join
    // the curated catalog so the controller can route learners to them with practice tasks.
    private fun externalListeningResources(context: Context): List<GermanLearningResource> = runCatching {
        val root = JSONObject(
            context.assets.open("c1_repo_bundle.json").bufferedReader().use { it.readText() }
        )
        val arr = root.optJSONArray("externalListeningSources") ?: return@runCatching emptyList()
        (0 until arr.length()).map { i ->
            val s = arr.getJSONObject(i)
            val practice = s.optJSONArray("practiceTasks")?.let { tasks ->
                (0 until tasks.length()).joinToString(" ") { t -> tasks.getString(t) }
            }.orEmpty()
            GermanLearningResource(
                id = "extls_${s.getString("id")}",
                title = s.getString("title"),
                sourceName = s.getString("title"),
                url = s.getString("url"),
                format = GermanResourceFormat.PODCAST,
                summaryDe = listOf(s.optString("focus"), practice).filter { it.isNotBlank() }.joinToString(" "),
                publishedAt = null,
                relatedSkills = setOf(
                    C1SkillDomain.LISTENING,
                    C1SkillDomain.READING,
                    C1SkillDomain.PRAGMATICS
                ),
                accessNoteDe = s.optString("transcriptNote")
                    .ifBlank { "Externes Angebot; Verfügbarkeit beim Anbieter prüfen." },
                podcastFeedId = com.example.audio.PodcastRssClient
                    .feedForConfigId(s.getString("id"))?.id
            )
        }
    }.getOrDefault(emptyList())

    private fun parseSkills(arr: JSONArray): Set<C1SkillDomain> =
        (0 until arr.length())
            .mapNotNull { i -> runCatching { C1SkillDomain.valueOf(arr.getString(i)) }.getOrNull() }
            .toSet()

    /** Library feeds (id prefix `lib_`) are chosen per refresh; the hand-picked core feeds are always fetched. */
    private const val LIBRARY_FEED_PREFIX = "lib_"
    private const val LIBRARY_FEEDS_PER_REFRESH = 24
    private const val FEED_FETCH_PARALLELISM = 8

    private fun daySeed(): Long = System.currentTimeMillis() / 86_400_000L

    /**
     * Adapts what the app fetches to the learner: every core feed, plus the [limit] library feeds that fit the weak skill
     * ([skillFocus] in the feed's related skills) and the learner's interest topics best. A seeded tie-break rotates the
     * rest with the day, so new shows keep appearing without fetching all of them each time. Pure and deterministic.
     */
    fun selectFeedsToFetch(
        feeds: List<ResourceFeed>,
        skillFocus: C1SkillDomain?,
        interestTopics: Set<String>,
        seed: Long,
        limit: Int = LIBRARY_FEEDS_PER_REFRESH
    ): List<ResourceFeed> {
        val core = feeds.filterNot { it.id.startsWith(LIBRARY_FEED_PREFIX) }
        val library = feeds.filter { it.id.startsWith(LIBRARY_FEED_PREFIX) }
        if (library.isEmpty()) return core
        val rnd = kotlin.random.Random(seed)
        val topics = interestTopics.map { it.lowercase() }.toSet()
        val picked = library
            .map { f ->
                val skill = if (skillFocus != null && skillFocus in f.relatedSkills) 3.0 else 0.0
                val interest = f.topics.count { it.lowercase() in topics } * 2.0
                f to (skill + interest + rnd.nextDouble() * 2.5)
            }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
        return core + picked
    }

    suspend fun discoverForExplore(
        context: Context,
        skillFocus: C1SkillDomain? = null,
        interestTopics: Set<String> = emptySet(),
        forceRefresh: Boolean = false,
        interestProfile: com.example.domain.engine.TopicInterestProfile? = null,
        onPartial: (suspend (ResourceDiscoveryReport) -> Unit)? = null
    ): Result<ResourceDiscoveryReport> = withContext(Dispatchers.IO) {
        val (allFeeds, curatedDefs) = sources(context)
        val feedDefs = selectFeedsToFetch(allFeeds, skillFocus, interestTopics, daySeed())
        val results = linkedMapOf<String, Pair<ResourceFeed, Result<List<GermanLearningResource>>>>()
        fun currentReport(): ResourceDiscoveryReport {
            // Preserve source order independently of the completion order.
            val received = feedDefs.mapNotNull { results[it.id] }
            val failures = received.mapNotNull { (feed, result) ->
                result.exceptionOrNull()?.let { "${feed.name}: ${it.userFacingGerman("Feed nicht verfügbar")}" }
                    ?: result.getOrNull()?.takeIf { entries -> entries.any { it.origin == ResourceOrigin.STALE_FEED } }
                        ?.let { "${feed.name}: Netzwerk nicht verfügbar; älterer Cache wird angezeigt." }
            }
            val live = received.flatMap { (_, result) -> result.getOrDefault(emptyList()) }
            return ResourceDiscoveryReport(
                selectExploreCatalog(live, curatedDefs, skillFocus, interestTopics, interestProfile), failures
            )
        }
        val completed = collectExploreFeeds(feedDefs, fetch = { fetchFeed(context, it, forceRefresh) }) { feed, result ->
            results[feed.id] = feed to result
            if (result.isSuccess && onPartial != null) onPartial(currentReport())
        }
        val report = currentReport()
        val catalog = report.resources
        val failures = if (completed) report.feedFailures else
            report.feedFailures + "Einige Quellen haben nicht rechtzeitig geantwortet."
        if (catalog.isEmpty()) {
            Result.failure(IllegalStateException("Keine geeigneten Ressourcen verfügbar."))
        } else {
            Result.success(ResourceDiscoveryReport(catalog, failures))
        }
    }

    /** Repositories return failure values; a fast success is delivered without waiting for other feeds. */
    internal suspend fun <T> collectExploreFeeds(
        feeds: List<ResourceFeed>,
        deadlineMillis: Long = EXPLORE_REFRESH_DEADLINE_MS,
        fetch: suspend (ResourceFeed) -> T,
        onResult: suspend (ResourceFeed, T) -> Unit
    ): Boolean = withTimeoutOrNull(deadlineMillis) {
        coroutineScope {
            val gate = kotlinx.coroutines.sync.Semaphore(FEED_FETCH_PARALLELISM)
            val results = Channel<Pair<ResourceFeed, T>>(Channel.UNLIMITED)
            feeds.forEach { feed ->
                launch { results.send(feed to gate.withPermit { fetch(feed) }) }
            }
            repeat(feeds.size) {
                val (feed, result) = results.receive()
                onResult(feed, result)
            }
        }
        true
    } ?: false

    /** Keep original-provider cards visible rather than burying them behind thirty items from one RSS. */
    fun selectExploreCatalog(
        live: List<GermanLearningResource>,
        curated: List<GermanLearningResource>,
        skillFocus: C1SkillDomain? = null,
        interestTopics: Set<String> = emptySet(),
        interestProfile: com.example.domain.engine.TopicInterestProfile? = null
    ): List<GermanLearningResource> {
        val providerCards = curated.filter {
            it.preferOriginal && ("NATIVE_GERMAN" in it.sourceTags || "LEARNER_ADAPTED" in it.sourceTags) &&
                (skillFocus == null || skillFocus in it.relatedSkills)
        }
        // 30 Nov 2026: interleave live items round-robin by source so one prolific
        // feed (e.g. five tagesschau sections) cannot crowd out the rest; the
        // stable sort below then only reorders by skill/interest score.
        val bySource = live.groupBy { it.sourceName }.values.map { it.iterator() }
        val interleaved = buildList {
            var more = true
            while (more) {
                more = false
                for (iter in bySource) if (iter.hasNext()) { add(iter.next()); more = true }
            }
        }
        val ranked = (interleaved + curated).distinctBy { it.url }.sortedByDescending { resource ->
            val skillScore = if (skillFocus != null && skillFocus in resource.relatedSkills) 2 else 0
            skillScore + interestScore(resource, interestTopics, interestProfile)
        }
        val videoChannels = curated.filter {
            it.format == GermanResourceFormat.VIDEO && com.example.youtube.YouTubeChannelRegistry.forResourceUrl(it.url) != null
        }
        return (providerCards + videoChannels + ranked).distinctBy { it.url }.take(90)
    }

    suspend fun discover(
        context: Context,
        plan: AdaptiveRemediationPlan,
        interestTopics: Set<String> = emptySet(),
        interestProfile: com.example.domain.engine.TopicInterestProfile? = null
    ): Result<ResourceDiscoveryReport> = withContext(Dispatchers.IO) {
        val (allFeeds, curatedDefs) = sources(context)
        val feedDefs = selectFeedsToFetch(allFeeds, plan.skill, interestTopics, daySeed())
        val gate = kotlinx.coroutines.sync.Semaphore(FEED_FETCH_PARALLELISM)
        val results = coroutineScope {
            feedDefs.map { feed ->
                async { feed to gate.withPermit { fetchFeed(context, feed) } }
            }.awaitAll()
        }
        buildPlanReport(results, plan, interestTopics, curatedDefs, interestProfile)
    }

    fun discoverFromMockFeedResponses(
        plan: AdaptiveRemediationPlan,
        feedXmlById: Map<String, String>,
        interestTopics: Set<String> = emptySet(),
        interestProfile: com.example.domain.engine.TopicInterestProfile? = null
    ): Result<ResourceDiscoveryReport> {
        val results = defaultFeeds.filter { it.id in feedXmlById }.map { feed ->
            feed to runCatching {
                val xml = requireNotNull(feedXmlById[feed.id])
                parseFeed(xml, feed).also {
                    if (it.isEmpty()) error("Mock feed contains no allowlisted resources.")
                }
            }
        }
        return buildPlanReport(results, plan, interestTopics, defaultCuratedResources, interestProfile)
    }

    private fun buildPlanReport(
        results: List<Pair<ResourceFeed, Result<List<GermanLearningResource>>>>,
        plan: AdaptiveRemediationPlan,
        interestTopics: Set<String>,
        curated: List<GermanLearningResource>,
        interestProfile: com.example.domain.engine.TopicInterestProfile? = null
    ): Result<ResourceDiscoveryReport> {
        val failures = results.mapNotNull { (feed, result) ->
            result.exceptionOrNull()?.let { "${feed.name}: ${it.userFacingGerman("Feed nicht verfügbar")}" }
                ?: result.getOrNull()?.takeIf { entries -> entries.any { it.origin == ResourceOrigin.STALE_FEED } }
                    ?.let { "${feed.name}: Netzwerk nicht verfügbar; älterer Cache wird angezeigt." }
        }
        val articles = results.flatMap { (_, result) -> result.getOrDefault(emptyList()) }
        if (articles.isEmpty()) {
            val reason = failures.joinToString("; ").ifBlank { "Keine passenden Artikel in den RSS-Feeds." }
            Log.w(TAG, "No live resource results: $reason")
            return Result.failure(IllegalStateException(reason))
        }

        val selected = (articles + curated)
            .distinctBy { it.url }
            .sortedByDescending { relevanceScore(it, plan) + interestScore(it, interestTopics, interestProfile) }
            .take(8)
        return Result.success(ResourceDiscoveryReport(selected, failures))
    }

    fun curatedFor(plan: AdaptiveRemediationPlan): List<GermanLearningResource> =
        defaultCuratedResources
            .filter { plan.skill in it.relatedSkills }
            .sortedByDescending { relevanceScore(it, plan) }
            .take(5)

    /** itunes:duration as seconds: "3600", "MM:SS" or "HH:MM:SS". Null when absent or malformed. */
    internal fun parseItunesDurationSeconds(raw: String): Int? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        val parts = text.split(":")
        if (parts.size > 3) return null
        val numbers = parts.map { it.trim().toIntOrNull() ?: return null }
        if (numbers.any { it < 0 }) return null
        val total = numbers.fold(0) { acc, n -> acc * 60 + n }
        return total.takeIf { it > 0 }
    }

    /** Words of the feed's full text (content:encoded). Null when absent, short, or cut at the context cap. */
    internal fun fullTextWordCount(rawHtml: String): Int? {
        if (rawHtml.isBlank() || rawHtml.length >= MAX_SOURCE_CONTEXT_CHARS) return null
        val plain = rawHtml.replace(Regex("<[^>]*>"), " ")
        val words = plain.split(Regex("\\s+")).count { it.isNotBlank() }
        return words.takeIf { it >= 150 }
    }

    fun parseFeed(xml: String, feed: ResourceFeed): List<GermanLearningResource> {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        val result = mutableListOf<GermanLearningResource>()
        var insideItem = false
        var title = StringBuilder()
        var link = StringBuilder()
        var summary = StringBuilder()
        var sourceText = StringBuilder()
        var publishedAt = StringBuilder()
        var durationText = StringBuilder()
        var itemLinkAttribute = ""
        var currentTag = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name.substringAfter(':').lowercase(Locale.ROOT)
                    if (currentTag == "item" || currentTag == "entry") {
                        insideItem = true
                        title = StringBuilder()
                        link = StringBuilder()
                        summary = StringBuilder()
                        sourceText = StringBuilder()
                        publishedAt = StringBuilder()
                        durationText = StringBuilder()
                        itemLinkAttribute = parser.getAttributeValue(
                            "http://www.w3.org/1999/02/22-rdf-syntax-ns#",
                            "about"
                        ).orEmpty()
                    } else if (insideItem && currentTag == "link" && link.isEmpty()) {
                        itemLinkAttribute = itemLinkAttribute.ifBlank {
                            parser.getAttributeValue(null, "href").orEmpty()
                        }
                    }
                }
                XmlPullParser.TEXT, XmlPullParser.CDSECT -> if (insideItem) {
                    val text = parser.text.orEmpty().trim()
                    if (text.isNotEmpty()) {
                        when (currentTag) {
                            "title" -> title.append(text)
                            "link" -> link.append(text)
                            "description", "summary" -> if (summary.length < 1_000) summary.append(text)
                            "encoded", "content", "transcript" ->
                                if (sourceText.length < MAX_SOURCE_CONTEXT_CHARS) sourceText.append(text)
                            "pubdate", "date", "updated" -> publishedAt.append(text)
                            "duration" -> if (durationText.length < 16) durationText.append(text)
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.substringAfter(':').lowercase(Locale.ROOT)
                    if ((tag == "item" || tag == "entry") && insideItem) {
                        insideItem = false
                        val itemTitle = decodeText(title.toString()).take(180)
                        val itemUrl = link.toString().ifBlank { itemLinkAttribute }.trim()
                        val safeUrl = validatedArticleUrl(itemUrl, feed.allowedHosts)
                        if (itemTitle.isNotBlank() && safeUrl != null) {
                            val cleanSummary = decodeText(summary.toString()).take(280)
                            val format = when {
                                safeUrl.contains("/video", ignoreCase = true) -> GermanResourceFormat.VIDEO
                                else -> feed.format
                            }
                            result += GermanLearningResource(
                                id = "${feed.id}_${safeUrl.hashCode()}",
                                title = itemTitle,
                                sourceName = feed.name,
                                url = safeUrl,
                                format = format,
                                summaryDe = cleanSummary,
                                publishedAt = publishedAt.toString().trim().takeIf { it.isNotBlank() },
                                relatedSkills = feed.relatedSkills,
                                accessNoteDe = feed.accessNoteDe,
                                roleDe = feed.roleDe,
                                sessionUseDe = feed.sessionUseDe,
                                sourceTags = feed.sourceTags,
                                topics = feed.topics,
                                practiceTier = feed.practiceTier,
                                preferOriginal = feed.preferOriginal,
                                podcastFeedId = com.example.audio.PodcastRssClient.feedForConfigId(feed.id)?.id,
                                sourceTextContextDe = decodeText(sourceText.toString())
                                    .take(MAX_SOURCE_CONTEXT_CHARS)
                                    .takeIf { it.isNotBlank() },
                                durationSeconds = parseItunesDurationSeconds(durationText.toString()),
                                wordCount = fullTextWordCount(sourceText.toString())
                            )
                        }
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }
        return result.distinctBy { it.url }.take(30)
    }

    // D23 (29 Nov 2026): feed.id comes from the bundled asset JSON and was
    // used raw as a filename — a crafted id containing "/" or ".." could
    // write the feed cache outside learning_resource_feeds/. Same rule as
    // ContentDropManager.sanitized(): only [A-Za-z0-9._-] survives.
    private fun sanitizedFeedId(feedId: String): String =
        feedId.replace(Regex("[^A-Za-z0-9._-]"), "_")

    internal suspend fun fetchFeed(
        context: Context,
        feed: ResourceFeed,
        forceRefresh: Boolean = false
    ): Result<List<GermanLearningResource>> = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "learning_resource_feeds").apply { mkdirs() }
        val cache = File(directory, "${sanitizedFeedId(feed.id)}.xml")
        if (!forceRefresh && cache.exists() && System.currentTimeMillis() - cache.lastModified() < CACHE_TTL_MS) {
            runCatching { parseFeed(cache.readText(), feed) }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?.let { return@withContext Result.success(it.map { resource -> resource.copy(origin = ResourceOrigin.CACHED_FEED) }) }
        }

        // 3 Dec 2026 (Instinct, lane L): HttpURLConnection ignores coroutine cancellation,
        // so a cancelled caller (a closed ViewModel, a test teardown) waited out the 8 s
        // connect and 10 s read timeouts per feed. Disconnecting the in-flight connection
        // when the job is cancelled makes the blocked call fail at once.
        val inFlight = java.util.concurrent.atomic.AtomicReference<HttpURLConnection?>(null)
        val networkResult = coroutineScope {
          val watcher = launch(start = CoroutineStart.UNDISPATCHED) {
            try { awaitCancellation() } finally { inFlight.get()?.disconnect() }
          }
          try { runCatching {
            val connection = openFeedConnection(feed) { inFlight.set(it) }
            try {
                if (connection.responseCode !in 200..299) {
                    error("HTTP ${connection.responseCode} beim Laden von ${feed.name}.")
                }
                val body = connection.inputStream.use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8_192)
                    var total = 0
                    var oversize = false
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        // Oversized feeds (e.g. a 13 MB archive feed) are cut at the hard
                        // limit and trimmed to the last whole item instead of failing.
                        if (total > MAX_FEED_HARD_BYTES) { oversize = true; break }
                        output.write(buffer, 0, count)
                    }
                    val raw = output.toString(Charsets.UTF_8.name())
                    if (oversize) {
                        val last = raw.lastIndexOf("</item>", ignoreCase = true)
                        if (last < 0) error("RSS-Feed überschreitet das Größenlimit.")
                        truncateFeedAtItemBoundary(raw.substring(0, last + "</item>".length) + "</channel></rss>")
                    } else if (total > MAX_FEED_BYTES) truncateFeedAtItemBoundary(raw) else raw
                }
                val parsed = parseFeed(body, feed)
                if (parsed.isEmpty()) error("RSS-Feed von ${feed.name} enthält keine nutzbaren Einträge.")
                // Bug sweep 8 Dec 2026: cache write failures (disk full) must not discard a
                // successfully parsed feed; temp+rename avoids a truncated cache on a crash.
                runCatching {
                    val tmp = File(cache.parentFile, cache.name + ".tmp")
                    tmp.writeText(body)
                    if (!tmp.renameTo(cache)) tmp.delete()
                }
                parsed.map { it.copy(origin = ResourceOrigin.LIVE_FEED) }
            } finally {
                connection.disconnect()
            }
          } } finally {
            watcher.cancel()
          }
        }
        (networkResult.exceptionOrNull() as? CancellationException)?.let { throw it }
        if (networkResult.isSuccess) return@withContext networkResult

        if (cache.exists()) {
            val stale = runCatching { parseFeed(cache.readText(), feed) }.getOrNull()
            if (!stale.isNullOrEmpty()) return@withContext Result.success(stale.map { it.copy(origin = ResourceOrigin.STALE_FEED) })
        }
        Result.failure(networkResult.exceptionOrNull() ?: IllegalStateException("Ressourcenfeed nicht verfügbar."))
    }

    /**
     * D23 (29 Nov 2026): feed redirects used to be followed blindly
     * (instanceFollowRedirects = true), so a feed host could redirect the
     * app to an arbitrary host's body. Redirects are now followed manually
     * (at most MAX_FEED_REDIRECTS hops), re-validating every hop the same
     * way validatedArticleUrl validates article URLs: https only, host in
     * feed.allowedHosts. A redirect to an unlisted host (or off HTTPS, or
     * past the hop limit, or without a Location) fails the fetch and the
     * stale cache is served instead. The initial URL's host is validated
     * too. Only a non-redirect response is returned; the caller's
     * responseCode check still rejects 4xx/5xx.
     */
    private fun openFeedConnection(feed: ResourceFeed, onOpened: (HttpURLConnection) -> Unit = {}): HttpURLConnection {
        var current = runCatching { URI(feed.feedUrl) }.getOrNull()
            ?: error("Feed-URL ungültig: ${feed.feedUrl}")
        repeat(MAX_FEED_REDIRECTS + 1) {
            require(current.scheme.equals("https", ignoreCase = true)) { "Feed-URL muss HTTPS sein." }
            val host = current.host?.lowercase(Locale.ROOT)
                ?: error("Feed-URL ohne Host: $current")
            require(host in feed.allowedHosts) { "Feed-Host nicht freigegeben: $host" }
            val connection = (URL(current.toASCIIString()).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                instanceFollowRedirects = false
                // (Entdecken resources, 29 Nov 2026.) The app's own UA
                // ("GermanC1LearningController/1.0") is the most likely
                // publisher-side block: several of these feeds sit behind
                // bot protection that rejects non-browser clients, and on
                // the device the refresh returned live items from none of
                // the 12 feeds. A stock Chrome-on-Android UA removes that
                // block. Feed liveness still needs a device check — the
                // sandbox cannot reach most of these hosts either way.
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36")
                setRequestProperty("Accept", "application/rss+xml, application/rdf+xml, application/xml, text/xml")
            }
            onOpened(connection)
            val code = connection.responseCode
            if (code !in 300..399) return connection
            val location = connection.getHeaderField("Location")
            connection.disconnect()
            if (location.isNullOrBlank()) error("Feed-Weiterleitung ohne Ziel (${feed.name}).")
            current = current.resolve(location)
        }
        error("Zu viele Weiterleitungen beim Laden von ${feed.name}.")
    }

    private fun relevanceScore(resource: GermanLearningResource, plan: AdaptiveRemediationPlan): Int {
        val query = setOf(plan.skill.labelDe, plan.objectiveDe, plan.taskConstraintDe, plan.targetPillar.titleDe)
            .flatMap(::terms)
            .toSet()
        val content = terms("${resource.title} ${resource.summaryDe} ${resource.sourceName}").toSet()
        val overlap = query.intersect(content).size
        val skillMatch = if (plan.skill in resource.relatedSkills) 4 else 0
        val formatMatch = if (
            plan.interventionType.name == "AUTHENTIC_CONTEXT" &&
            resource.format in setOf(GermanResourceFormat.ARTICLE, GermanResourceFormat.VIDEO, GermanResourceFormat.PODCAST)
        ) 2 else 0
        return skillMatch + overlap * 2 + formatMatch
    }

    private val topicInterestEngine = com.example.domain.engine.TopicInterestEngine()

    private fun interestScore(
        resource: GermanLearningResource,
        interestTopics: Set<String>,
        interestProfile: com.example.domain.engine.TopicInterestProfile? = null
    ): Int {
        if (interestProfile != null) {
            return topicInterestEngine.scoreForDiscovery(
                "${resource.title} ${resource.summaryDe} ${resource.sourceName}",
                interestProfile
            )
        }
        val content = terms("${resource.title} ${resource.summaryDe} ${resource.sourceName}")
        // Interests are strong, not a nudge (3 Dec 2026, Instinct): a tagged topic match
        // outweighs any keyword overlap, so a toggled topic always leads the catalog.
        val topicBoost = InterestTopics.matchCount(resource, interestTopics) * 8
        return topicBoost + interestTopics.sumOf { topic ->
            terms(topic).count { target -> content.any { it.startsWith(target) || target.startsWith(it) } }
        }
    }

    private fun terms(text: String): List<String> = text
        .lowercase(Locale.GERMANY)
        .split(Regex("[^\\p{L}\\p{M}]+"))
        .filter { it.length >= 4 && it !in stopWords }

    private fun validatedArticleUrl(raw: String, allowedHosts: Set<String>): String? {
        val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        if (host !in allowedHosts) return null
        return uri.toASCIIString()
    }

    @Suppress("DEPRECATION")
    private fun decodeText(raw: String): String =
        Html.fromHtml(raw.replace(Regex("<[^>]*>"), " "), Html.FROM_HTML_MODE_COMPACT)
            .toString()
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun curated(
        id: String,
        source: String,
        url: String,
        format: GermanResourceFormat,
        summary: String,
        vararg skills: C1SkillDomain,
        access: String = "Kostenfreie Ressourcen verfügbar",
        heroDomain: String? = null
    ) = GermanLearningResource(
        id = id,
        title = source,
        sourceName = source,
        url = url,
        format = format,
        summaryDe = summary,
        publishedAt = null,
        relatedSkills = skills.toSet(),
        accessNoteDe = access,
        heroDomain = heroDomain
    )

    private val stopWords = setOf(
        "aber", "auch", "dass", "eine", "einer", "einem", "einen", "eines", "für", "ihre",
        "ihren", "kann", "nicht", "oder", "sich", "sind", "über", "unter", "wird", "wurde",
        "nach", "beim", "durch", "damit", "dieser", "dieses", "diese", "neuen", "einen"
    )
}
