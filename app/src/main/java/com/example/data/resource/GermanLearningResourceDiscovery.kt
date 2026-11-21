package com.example.data.resource

import android.content.Context
import android.text.Html
import android.util.Log
import com.example.domain.model.AdaptiveRemediationPlan
import com.example.domain.model.C1SkillDomain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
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
private const val MAX_SOURCE_CONTEXT_CHARS = 12_000
private const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L

enum class GermanResourceFormat {
    ARTICLE,
    VISUAL_MAGAZINE,
    VIDEO,
    PODCAST,
    LEARNING_REFERENCE
}

enum class ResourceOrigin { CURATED, LIVE_FEED, CACHED_FEED, STALE_FEED }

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
    val origin: ResourceOrigin = ResourceOrigin.CURATED
)

data class ResourceDiscoveryReport(
    val resources: List<GermanLearningResource>,
    val feedFailures: List<String>
)

internal data class ResourceFeed(
    val id: String,
    val name: String,
    val feedUrl: String,
    val allowedHosts: Set<String>,
    val format: GermanResourceFormat,
    val relatedSkills: Set<C1SkillDomain>,
    val accessNoteDe: String
)

object GermanLearningResourceDiscovery {
    private val feeds = listOf(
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
            format = GermanResourceFormat.VIDEO,
            relatedSkills = setOf(C1SkillDomain.LISTENING, C1SkillDomain.READING, C1SkillDomain.PRAGMATICS),
            accessNoteDe = "Kostenfrei; Verfügbarkeit einzelner Videos kann variieren"
        ),
        ResourceFeed(
            id = "zeit",
            name = "DIE ZEIT",
            feedUrl = "https://newsfeed.zeit.de/index",
            allowedHosts = setOf("zeit.de", "www.zeit.de"),
            format = GermanResourceFormat.VISUAL_MAGAZINE,
            relatedSkills = setOf(C1SkillDomain.READING, C1SkillDomain.WRITING, C1SkillDomain.PRAGMATICS),
            accessNoteDe = "Ein Teil der Beiträge ist kostenpflichtig"
        ),
        ResourceFeed(
            id = "dw",
            name = "Deutsche Welle",
            feedUrl = "https://rss.dw.com/rdf/rss-de-top",
            allowedHosts = setOf("dw.com", "www.dw.com"),
            format = GermanResourceFormat.ARTICLE,
            relatedSkills = setOf(C1SkillDomain.READING, C1SkillDomain.LISTENING, C1SkillDomain.VOCABULARY),
            accessNoteDe = "Kostenfrei zugängliche Nachrichten und Lernangebote"
        )
    )

    private val curatedResources = listOf(
        curated(
            "easy-german", "Easy German", "https://www.youtube.com/@EasyGerman",
            GermanResourceFormat.VIDEO,
            "Authentische Gespräche, regionale Varianten und alltagsnahe Pragmatik.",
            C1SkillDomain.LISTENING, C1SkillDomain.SPEAKING, C1SkillDomain.PRAGMATICS
        ),
        curated(
            "arte", "ARTE", "https://www.arte.tv/de/",
            GermanResourceFormat.VIDEO,
            "Dokumentationen zu Kultur, Gesellschaft, Wissenschaft und Kunst.",
            C1SkillDomain.LISTENING, C1SkillDomain.READING
        ),
        curated(
            "zdf-terra-x", "ZDF / Terra X", "https://www.zdf.de/doku-wissen/terra-x-100",
            GermanResourceFormat.VIDEO,
            "Visuelle Erklärungen zu Wissenschaft, Geschichte und Zusammenhängen.",
            C1SkillDomain.LISTENING, C1SkillDomain.VOCABULARY, C1SkillDomain.READING
        ),
        curated(
            "zeit-magazin", "ZEITmagazin", "https://www.zeit.de/zeit-magazin/index",
            GermanResourceFormat.VISUAL_MAGAZINE,
            "Visueller Journalismus, Kultur und längere Lesestücke; teilweise kostenpflichtig.",
            C1SkillDomain.READING, C1SkillDomain.WRITING, C1SkillDomain.PRAGMATICS,
            access = "Ein Teil der Beiträge ist kostenpflichtig"
        ),
        curated(
            "dlf", "Deutschlandfunk", "https://www.deutschlandfunk.de/",
            GermanResourceFormat.PODCAST,
            "Interviews, Hintergrund und differenzierte Debatten auf anspruchsvollem Sprachniveau.",
            C1SkillDomain.LISTENING, C1SkillDomain.READING, C1SkillDomain.PRAGMATICS
        ),
        curated(
            "dw-lernen", "DW Deutsch Lernen", "https://learngerman.dw.com/de/",
            GermanResourceFormat.LEARNING_REFERENCE,
            "Kostenfreie strukturierte Deutschlernangebote und aktuelle Hör-/Lesetexte.",
            C1SkillDomain.READING, C1SkillDomain.LISTENING, C1SkillDomain.VOCABULARY
        ),
        curated(
            "grammis", "IDS grammis", "https://grammis.ids-mannheim.de/",
            GermanResourceFormat.LEARNING_REFERENCE,
            "Wissenschaftlich fundierte Grammatikbeschreibungen des Deutschen.",
            C1SkillDomain.GRAMMAR, C1SkillDomain.WRITING
        ),
        curated(
            "duden", "Duden", "https://www.duden.de/",
            GermanResourceFormat.LEARNING_REFERENCE,
            "Rechtschreibung, Wortbedeutungen und Gebrauchshinweise.",
            C1SkillDomain.VOCABULARY, C1SkillDomain.WRITING
        ),
        curated(
            "fluter", "fluter / bpb", "https://www.fluter.de/",
            GermanResourceFormat.VISUAL_MAGAZINE,
            "Kostenfreie junge Perspektiven auf Politik, Gesellschaft und Kultur.",
            C1SkillDomain.READING, C1SkillDomain.WRITING, C1SkillDomain.PRAGMATICS
        ),
        curated(
            "nachrichtenleicht", "Nachrichtenleicht", "https://www.nachrichtenleicht.de/",
            GermanResourceFormat.ARTICLE,
            "Nachrichten in vereinfachter Sprache als zusätzliche Hör-/Lese-Stütze.",
            C1SkillDomain.READING, C1SkillDomain.LISTENING
        )
    )

    fun curatedForExplore(): List<GermanLearningResource> = curatedResources

    suspend fun discoverForExplore(
        context: Context,
        skillFocus: C1SkillDomain? = null,
        interestTopics: Set<String> = emptySet(),
        forceRefresh: Boolean = false
    ): Result<ResourceDiscoveryReport> = withContext(Dispatchers.IO) {
        val results = coroutineScope {
            feeds.map { feed ->
                async { feed to fetchFeed(context, feed, forceRefresh) }
            }.awaitAll()
        }
        val failures = results.mapNotNull { (feed, result) ->
            result.exceptionOrNull()?.let { "${feed.name}: ${it.localizedMessage ?: "Feed nicht verfügbar"}" }
                ?: result.getOrNull()?.takeIf { entries -> entries.any { it.origin == ResourceOrigin.STALE_FEED } }
                    ?.let { "${feed.name}: Netzwerk nicht verfügbar; älterer Cache wird angezeigt." }
        }
        val liveResources = results.flatMap { (_, result) -> result.getOrDefault(emptyList()) }
        val catalog = (liveResources + curatedResources)
            .distinctBy { it.url }
            .sortedByDescending { resource ->
                val skillScore = if (skillFocus != null && skillFocus in resource.relatedSkills) 2 else 0
                skillScore + interestScore(resource, interestTopics)
            }
            .take(30)
        if (catalog.isEmpty()) {
            Result.failure(IllegalStateException("Keine geeigneten Ressourcen verfügbar."))
        } else {
            Result.success(ResourceDiscoveryReport(catalog, failures))
        }
    }

    suspend fun discover(
        context: Context,
        plan: AdaptiveRemediationPlan,
        interestTopics: Set<String> = emptySet()
    ): Result<ResourceDiscoveryReport> = withContext(Dispatchers.IO) {
        val results = coroutineScope {
            feeds.map { feed ->
                async { feed to fetchFeed(context, feed) }
            }.awaitAll()
        }
        buildPlanReport(results, plan, interestTopics)
    }

    internal fun discoverFromMockFeedResponses(
        plan: AdaptiveRemediationPlan,
        feedXmlById: Map<String, String>,
        interestTopics: Set<String> = emptySet()
    ): Result<ResourceDiscoveryReport> {
        val results = feeds.filter { it.id in feedXmlById }.map { feed ->
            feed to runCatching {
                val xml = requireNotNull(feedXmlById[feed.id])
                parseFeed(xml, feed).also {
                    if (it.isEmpty()) error("Mock feed contains no allowlisted resources.")
                }
            }
        }
        return buildPlanReport(results, plan, interestTopics)
    }

    private fun buildPlanReport(
        results: List<Pair<ResourceFeed, Result<List<GermanLearningResource>>>>,
        plan: AdaptiveRemediationPlan,
        interestTopics: Set<String>
    ): Result<ResourceDiscoveryReport> {
        val failures = results.mapNotNull { (feed, result) ->
            result.exceptionOrNull()?.let { "${feed.name}: ${it.localizedMessage ?: "Feed nicht verfügbar"}" }
                ?: result.getOrNull()?.takeIf { entries -> entries.any { it.origin == ResourceOrigin.STALE_FEED } }
                    ?.let { "${feed.name}: Netzwerk nicht verfügbar; älterer Cache wird angezeigt." }
        }
        val articles = results.flatMap { (_, result) -> result.getOrDefault(emptyList()) }
        if (articles.isEmpty()) {
            val reason = failures.joinToString("; ").ifBlank { "Keine passenden Artikel in den RSS-Feeds." }
            Log.w(TAG, "No live resource results: $reason")
            return Result.failure(IllegalStateException(reason))
        }

        val selected = (articles + curatedResources)
            .distinctBy { it.url }
            .sortedByDescending { relevanceScore(it, plan) + interestScore(it, interestTopics) }
            .take(8)
        return Result.success(ResourceDiscoveryReport(selected, failures))
    }

    fun curatedFor(plan: AdaptiveRemediationPlan): List<GermanLearningResource> =
        curatedResources
            .filter { plan.skill in it.relatedSkills }
            .sortedByDescending { relevanceScore(it, plan) }
            .take(5)

    internal fun parseFeed(xml: String, feed: ResourceFeed): List<GermanLearningResource> {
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
                                sourceTextContextDe = decodeText(sourceText.toString())
                                    .take(MAX_SOURCE_CONTEXT_CHARS)
                                    .takeIf { it.isNotBlank() }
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

    private suspend fun fetchFeed(
        context: Context,
        feed: ResourceFeed,
        forceRefresh: Boolean = false
    ): Result<List<GermanLearningResource>> = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "learning_resource_feeds").apply { mkdirs() }
        val cache = File(directory, "${feed.id}.xml")
        if (!forceRefresh && cache.exists() && System.currentTimeMillis() - cache.lastModified() < CACHE_TTL_MS) {
            runCatching { parseFeed(cache.readText(), feed) }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?.let { return@withContext Result.success(it.map { resource -> resource.copy(origin = ResourceOrigin.CACHED_FEED) }) }
        }

        val networkResult = runCatching {
            val connection = (URL(feed.feedUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "GermanC1LearningController/1.0")
                setRequestProperty("Accept", "application/rss+xml, application/rdf+xml, application/xml, text/xml")
            }
            try {
                if (connection.responseCode !in 200..299) {
                    error("HTTP ${connection.responseCode} beim Laden von ${feed.name}.")
                }
                val body = connection.inputStream.use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8_192)
                    var total = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_FEED_BYTES) error("RSS-Feed überschreitet das Größenlimit.")
                        output.write(buffer, 0, count)
                    }
                    output.toString(Charsets.UTF_8.name())
                }
                val parsed = parseFeed(body, feed)
                if (parsed.isEmpty()) error("RSS-Feed von ${feed.name} enthält keine nutzbaren Einträge.")
                cache.writeText(body)
                parsed.map { it.copy(origin = ResourceOrigin.LIVE_FEED) }
            } finally {
                connection.disconnect()
            }
        }
        if (networkResult.isSuccess) return@withContext networkResult

        if (cache.exists()) {
            val stale = runCatching { parseFeed(cache.readText(), feed) }.getOrNull()
            if (!stale.isNullOrEmpty()) return@withContext Result.success(stale.map { it.copy(origin = ResourceOrigin.STALE_FEED) })
        }
        Result.failure(networkResult.exceptionOrNull() ?: IllegalStateException("Ressourcenfeed nicht verfügbar."))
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

    private fun interestScore(resource: GermanLearningResource, interestTopics: Set<String>): Int {
        val content = terms("${resource.title} ${resource.summaryDe} ${resource.sourceName}")
        return interestTopics.sumOf { topic ->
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
        access: String = "Kostenfreie Ressourcen verfügbar"
    ) = GermanLearningResource(
        id = id,
        title = source,
        sourceName = source,
        url = url,
        format = format,
        summaryDe = summary,
        publishedAt = null,
        relatedSkills = skills.toSet(),
        accessNoteDe = access
    )

    private val stopWords = setOf(
        "aber", "auch", "dass", "eine", "einer", "einem", "einen", "eines", "für", "ihre",
        "ihren", "kann", "nicht", "oder", "sich", "sind", "über", "unter", "wird", "wurde",
        "nach", "beim", "durch", "damit", "dieser", "dieses", "diese", "neuen", "einen"
    )
}
