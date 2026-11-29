package com.example.data.resource

import com.example.domain.engine.VideoSourcePolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Resolves a real, publisher-declared stream URL from an approved ZDF video page.
 *
 * No media URL is invented: the ZDF page publishes a schema.org VideoObject with
 * a `contentUrl`. We read that value, re-validate it against [VideoSourcePolicy]
 * and hand it to the native player. Anything else keeps the honest WebView /
 * external fallback. Only approved publisher pages are fetched.
 */
object ZdfVideoStreamResolver {

    /** Page-read cap, matching the RSS client's 2,000,000-char feed cap (D-58). */
    private const val MAX_PAGE_BYTES = 2_000_000L

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    /** Pure extraction from page HTML, unit-testable without network. */
    fun extractContentUrl(html: String): String? {
        val scriptRegex = Regex(
            """<script[^>]*type\s*=\s*["']application/ld\+json["'][^>]*>(.*?)</script>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        for (match in scriptRegex.findAll(html)) {
            val body = match.groupValues[1]
            if (!body.contains("\"VideoObject\"", ignoreCase = true)) continue
            val contentUrl = Regex(""""contentUrl"\s*:\s*"([^"]+)"""")
                .find(body)?.groupValues?.get(1) ?: continue
            // D-11 (29 Nov 2026): a rejected first VideoObject must not end the
            // search — only return when a contentUrl passes the policy, and
            // otherwise keep looking at the next script block.
            val url = contentUrl
                .replace("\\u002F", "/")
                .replace("\\/", "/")
                .takeIf { VideoSourcePolicy.isPermittedDirectMedia(it) }
            if (url != null) return url
        }
        return null
    }

    /**
     * Resolves the stream from an approved publisher page. Never returns an
     * unvalidated URL; a failure keeps the caller's non-native fallback.
     */
    suspend fun resolve(pageUrl: String): Result<String> = withContext(Dispatchers.IO) {
        if (!VideoSourcePolicy.isApprovedPublisherPage(pageUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Kein freigegebener Anbieter-Link."))
        }
        runCatching {
            val request = Request.Builder()
                .url(pageUrl)
                // (Entdecken resources, 29 Nov 2026.) Same UA change as the
                // RSS client: publishers' bot protection rejects non-browser
                // clients, so the page fetch uses a stock Chrome-on-Android
                // UA instead of the app's own.
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Quelle nicht erreichbar (${response.code}).")
                // Validate the FINAL URL after redirects too, so an approved page
                // cannot redirect us to an arbitrary host.
                if (!VideoSourcePolicy.isApprovedPublisherPage(response.request.url.toString())) {
                    throw IOException("Unerlaubte Weiterleitung.")
                }
                // D-58 (29 Nov 2026): body.string() reads the whole response
                // into memory with no limit. Cap the page read at 2 MB, like
                // the RSS client: reject a lying Content-Length up front, then
                // refuse to read past the cap + 1 byte.
                val body = response.body ?: throw IOException("Leere Antwort.")
                if (body.contentLength() > MAX_PAGE_BYTES) {
                    throw IOException("Quelle zu gross (über 2 MB).")
                }
                val source = body.source()
                if (source.request(MAX_PAGE_BYTES + 1)) {
                    throw IOException("Quelle zu gross (über 2 MB).")
                }
                val html = source.buffer.readUtf8()
                extractContentUrl(html)
                    ?: throw IOException("Kein freigegebener Stream in der Quelle gefunden.")
            }
        }
    }
}
