package com.example.ui.screens

import com.example.data.resource.NativeArticleRepository
import com.example.data.resource.PublicLearningSourceFetch
import com.example.domain.engine.MySourceText
import kotlinx.coroutines.CancellationException
import java.io.IOException

/**
 * "Meine Quellen" intake (8 Dec 2026): turns what the learner typed into a checked, cleaned text, or into an honest German
 * reason why not. A link is fetched with [PublicLearningSourceFetch] (https only, no private addresses, size cap, no cookies)
 * and read with the existing [NativeArticleRepository.parse]; pasted text is used directly. Nothing leaves the device except
 * the GET of the learner's own address.
 */
internal object MySourceImporter {
    sealed interface Prepared {
        data class Ready(
            val title: String,
            /** Null for pasted text. */
            val url: String?,
            /** Host without "www." or [PASTED_ORIGIN]. */
            val origin: String,
            val text: String,
            val truncated: Boolean
        ) : Prepared

        data class Rejected(val messageDe: String) : Prepared
    }

    const val PASTED_ORIGIN = "eingefügter Text"

    /** A single link line is fetched, anything else is taken as the text itself. */
    suspend fun fromInput(raw: String): Prepared =
        if (MySourceText.looksLikeUrl(raw)) fromUrl(raw) else fromPasted(raw)

    fun fromPasted(raw: String): Prepared {
        if (raw.isBlank()) return Prepared.Rejected("Bitte einen Link oder deutschen Text einfügen.")
        val cleaned = MySourceText.prepare(raw)
        MySourceText.rejectionMessageDe(MySourceText.assess(cleaned.text))?.let { return Prepared.Rejected(it) }
        return Prepared.Ready(MySourceText.titleFrom(cleaned.text), null, PASTED_ORIGIN, cleaned.text, cleaned.truncated)
    }

    suspend fun fromUrl(raw: String): Prepared {
        val checked = when (val c = MySourceText.checkUrl(raw)) {
            is MySourceText.UrlCheck.Bad -> return Prepared.Rejected(c.messageDe)
            is MySourceText.UrlCheck.Ok -> c
        }
        val html = try {
            PublicLearningSourceFetch.text(checked.url)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            return Prepared.Rejected(fetchFailureDe(e))
        }
        return fromHtml(html, checked.url, checked.host)
    }

    /** Pure given [html]: extraction by the existing article reader code, then the same checks as pasted text. */
    fun fromHtml(html: String, url: String, host: String): Prepared {
        val article = try {
            NativeArticleRepository.parse(html, url, host)
        } catch (e: Exception) {
            return Prepared.Rejected(e.message?.takeIf { it.isNotBlank() } ?: "Aus dieser Seite konnte kein Artikeltext gelesen werden.")
        }
        val cleaned = MySourceText.prepare(article.text)
        MySourceText.rejectionMessageDe(MySourceText.assess(cleaned.text))?.let { return Prepared.Rejected(it) }
        val title = article.title.trim().ifBlank { MySourceText.titleFrom(cleaned.text) }
        return Prepared.Ready(title.take(200), url, host, cleaned.text, cleaned.truncated)
    }

    private fun fetchFailureDe(e: Exception): String {
        val m = e.message.orEmpty()
        return when {
            m.contains("Private network") || m.contains("public HTTPS") -> "Dieser Link ist nicht erlaubt. Es werden nur öffentliche https-Seiten geladen."
            m.contains("too large") -> "Die Seite ist zu groß."
            Regex("HTTP (\\d{3})").find(m) != null ->
                "Die Seite hat nicht geantwortet (HTTP ${Regex("HTTP (\\d{3})").find(m)!!.groupValues[1]}). Bitte den Link prüfen oder den Text direkt einfügen."
            m.contains("redirect", true) -> "Der Link leitet zu oft weiter."
            e is IOException -> "Die Seite ist nicht erreichbar. Bitte die Verbindung prüfen oder den Text direkt einfügen."
            else -> "Die Seite konnte nicht geladen werden. Du kannst den Text auch direkt einfügen."
        }
    }
}
