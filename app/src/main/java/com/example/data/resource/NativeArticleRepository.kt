package com.example.data.resource

import android.text.Html
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

/** A bounded, publicly served article body, never an AI replacement for an unavailable source. */
data class NativeArticle(
    val title: String, val text: String, val sourceUrl: String,
    val provenance: String = "PUBLIC_PAGE_EXTRACTED_TEXT",
    val noticeDe: String = "Aus dem öffentlich gelieferten Artikeltext extrahiert. Bilder, Tabellen oder interaktive Elemente können fehlen."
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
            cleanText(structuredBody.getString("articleBody")).take(80_000), sourceUrl)
        val article = Regex("<article\\b[^>]*>(.*?)</article>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.get(1)
            ?: error("Kein vollständig lesbarer Artikeltext erkannt. Bitte die Originalseite öffnen.")
        val safe = article.replace(Regex("<(script|style|nav|aside|header|footer|form)\\b[^>]*>.*?</\\1>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
        val blocks = Regex("<(p|h[1-3]|li)\\b[^>]*>(.*?)</\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .findAll(safe).map { cleanText(it.groupValues[2]) }.filter { it.isNotBlank() }.toList()
        val text = blocks.joinToString("\n\n")
        require(text.length >= 300) { "Zu wenig öffentlich lesbarer Artikeltext. Bitte die Originalseite öffnen." }
        require(!text.contains(Regex("(jetzt abonnieren|zum weiterlesen.*anmelden|nur für abonnenten)", RegexOption.IGNORE_CASE))) {
            "Zugangshinweis erkannt. Bitte den Artikel beim Anbieter öffnen."
        }
        val title = Regex("<h1\\b[^>]*>(.*?)</h1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(safe)?.groupValues?.get(1)?.let(::cleanText)?.takeIf { it.isNotBlank() } ?: fallbackTitle
        return NativeArticle(title.take(250), text.take(80_000), sourceUrl)
    }
    private fun articleObjects(value: Any?): List<JSONObject> = when (value) {
        is JSONArray -> (0 until value.length()).flatMap { articleObjects(value.opt(it)) }
        is JSONObject -> {
            val type = value.opt("@type").toString()
            (if (type.contains("Article", true) || type.contains("NewsArticle", true)) listOf(value) else emptyList()) +
                articleObjects(value.opt("@graph"))
        }
        else -> emptyList()
    }
    private fun cleanText(html: String): String = Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY).toString()
        .replace('\u00a0', ' ').replace(Regex("[ \\t]+"), " ").replace(Regex("\n{3,}"), "\n\n").trim()
}
