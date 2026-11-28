package com.example.data.resource

import android.text.Html
import com.example.data.local.CachedArticleBodyEntity
import com.example.data.local.CachedArticleDao
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

/** A bounded, publicly served article body, never an AI replacement for an unavailable source. */
data class NativeArticle(
    val title: String, val text: String, val sourceUrl: String,
    val provenance: String = "PUBLIC_PAGE_EXTRACTED_TEXT",
    val noticeDe: String = "Aus dem öffentlich gelieferten Artikeltext extrahiert. Bilder, Tabellen oder interaktive Elemente können fehlen.",
    /** The publisher's own lead image, declared in the page's article metadata. Never an invented visual. */
    val imageUrl: String? = null
)

object NativeArticleRepository {
    suspend fun load(resource: GermanLearningResource): Result<NativeArticle> = try {
        require(!resource.preferOriginal) { "Diese Quelle enthält wichtige Grafiken, Interaktionen oder Rechtehinweise. Bitte vollständig beim Anbieter öffnen; keine textreduzierte Kopie." }
        require(resource.format in setOf(GermanResourceFormat.ARTICLE, GermanResourceFormat.VISUAL_MAGAZINE)) {
            "Diese Quelle ist kein Artikel"
        }
        Result.success(parse(PublicLearningSourceFetch.text(resource.url), resource.url, resource.title))
    } catch (cancelled: CancellationException) { throw cancelled }
    catch (error: Exception) { Result.failure(error) }

    /**
     * §37 offline: prefer a cached body; on a successful network fetch, persist it.
     * Returns a flag so the UI can honestly label offline vs freshly fetched content.
     */
    suspend fun loadWithCache(
        resource: GermanLearningResource,
        dao: CachedArticleDao
    ): Result<Pair<NativeArticle, Boolean>> {
        dao.get(resource.url)?.let { cached ->
            return Result.success(
                NativeArticle(cached.title, cached.body, cached.url, noticeDe = cached.noticeDe, imageUrl = cached.imageUrl) to true
            )
        }
        return load(resource).also { result ->
            result.getOrNull()?.let { article ->
                dao.save(CachedArticleBodyEntity(
                    url = article.sourceUrl,
                    title = article.title,
                    sourceName = resource.sourceName,
                    body = article.text,
                    noticeDe = article.noticeDe,
                    imageUrl = article.imageUrl,
                ))
            }
        }.map { it to false }
    }

    fun parse(html: String, sourceUrl: String, fallbackTitle: String): NativeArticle {
        require(html.length <= 1_500_000)
        val structured = Regex("<script[^>]*type\\s*=\\s*[\"']application/ld\\+json[\"'][^>]*>(.*?)</script>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).findAll(html).mapNotNull {
            runCatching { org.json.JSONTokener(it.groupValues[1]).nextValue() }.getOrNull()
        }.flatMap { articleObjects(it).asSequence() }.toList()
        require(structured.none { it.opt("isAccessibleForFree") == false || it.optString("isAccessibleForFree").equals("false", true) }) {
            "Der Anbieter kennzeichnet diesen Artikel als zugangsbeschränkt. Bitte beim Anbieter öffnen."
        }
        val structuredBody = structured.firstOrNull { it.optString("articleBody").length >= 200 }
        if (structuredBody != null) return NativeArticle(
            structuredBody.optString("headline").ifBlank { fallbackTitle }.take(250),
            cleanText(structuredBody.getString("articleBody")).take(80_000), sourceUrl,
            imageUrl = structuredImageUrl(structuredBody) ?: metaImageUrl(html))
        val article = Regex("<article\\b[^>]*>(.*?)</article>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.get(1)
            ?: error("Kein vollständig lesbarer Artikeltext erkannt. Bitte die Originalseite öffnen.")
        val safe = article.replace(Regex("<(script|style|nav|aside|header|footer|form)\\b[^>]*>.*?</\\1>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
        // h2/h3 survive extraction as "## "-marked paragraphs: the only
        // heading signal the flat NativeArticle.text carries. h1 stays a
        // plain block (it is the title, rendered as the lede); li stays a
        // plain block. The ld+json articleBody path has no heading markup,
        // so those texts rely on the reader-side heuristic instead.
        val blocks = Regex("<(p|h[1-3]|li)\\b[^>]*>(.*?)</\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .findAll(safe).map {
                val clean = cleanText(it.groupValues[2])
                if (it.groupValues[1].lowercase() in setOf("h2", "h3") && clean.isNotBlank()) "## $clean" else clean
            }.filter { it.isNotBlank() }.toList()
        val text = blocks.joinToString("\n\n")
        require(text.length >= 300) { "Zu wenig öffentlich lesbarer Artikeltext. Bitte die Originalseite öffnen." }
        require(!text.contains(Regex("(jetzt abonnieren|zum weiterlesen.*anmelden|nur für abonnenten)", RegexOption.IGNORE_CASE))) {
            "Zugangshinweis erkannt. Bitte den Artikel beim Anbieter öffnen."
        }
        val title = Regex("<h1\\b[^>]*>(.*?)</h1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(safe)?.groupValues?.get(1)?.let(::cleanText)?.takeIf { it.isNotBlank() } ?: fallbackTitle
        return NativeArticle(title.take(250), text.take(80_000), sourceUrl, imageUrl = metaImageUrl(html))
    }

    /**
     * Lead image only: independent of whether the article body parses. A page
     * that is paywalled, too short or odd still declares its own og:image, and
     * topic imagery must not depend on full-text extraction succeeding.
     */
    suspend fun leadImage(resource: GermanLearningResource): String? = try {
        if (resource.preferOriginal) null
        else leadImageFromHtml(PublicLearningSourceFetch.text(resource.url))
    } catch (cancelled: CancellationException) { throw cancelled }
    catch (error: Exception) { null }

    internal fun leadImageFromHtml(html: String): String? {
        val structured = Regex("<script[^>]*type\\s*=\\s*[\"']application/ld\\+json[\"'][^>]*>(.*?)</script>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).findAll(html).mapNotNull {
            runCatching { org.json.JSONTokener(it.groupValues[1]).nextValue() }.getOrNull()
        }.flatMap { articleObjects(it).asSequence() }.toList()
        return structured.firstNotNullOfOrNull { structuredImageUrl(it) } ?: metaImageUrl(html)
    }

    /** ld+json image: string, object with url, or array of either. Absolute https only, bounded. */
    internal fun structuredImageUrl(article: JSONObject): String? {
        val image = article.opt("image") ?: return null
        val candidates = when (image) {
            is JSONArray -> (0 until image.length()).map { image.opt(it) }
            else -> listOf(image)
        }
        return candidates.mapNotNull {
            when (it) {
                is String -> it
                is JSONObject -> it.optString("url", null)
                else -> null
            }
        }.firstOrNull { validImageUrl(it) != null }?.let { validImageUrl(it) }
    }

    /** og:image / twitter:image meta tag from the raw page. Absolute https only, bounded. */
    internal fun metaImageUrl(html: String): String? {
        val meta = Regex("<meta\\b[^>]*(?:property|name)\\s*=\\s*[\"'](?:og:image|twitter:image)[\"'][^>]*>",
            RegexOption.IGNORE_CASE).find(html)?.value ?: return null
        val content = Regex("content\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
            .find(meta)?.groupValues?.get(1) ?: return null
        return validImageUrl(content.trim())
    }

    private fun validImageUrl(raw: String?): String? {
        val url = raw?.takeIf { it.length <= 1000 } ?: return null
        if (!url.startsWith("https://", ignoreCase = true)) return null
        val host = Regex("^https://([^/]+)").find(url)?.groupValues?.get(1)?.lowercase() ?: return null
        if (host.isBlank() || host == "localhost" || host.endsWith(".local")) return null
        return url
    }
    private fun articleObjects(value: Any?): List<JSONObject> = when (value) {
        is JSONArray -> (0 until value.length()).flatMap { articleObjects(value.opt(it)) }
        is JSONObject -> {
            val type = value.opt("@type")?.toString().orEmpty()
            (if (type.contains("Article", true) || type.contains("NewsArticle", true)) listOf(value) else emptyList()) +
                articleObjects(value.opt("@graph"))
        }
        else -> emptyList()
    }
    private fun cleanText(html: String): String = Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY).toString()
        .replace('\u00a0', ' ').replace(Regex("[ \\t]+"), " ").replace(Regex("\n{3,}"), "\n\n").trim()
}
