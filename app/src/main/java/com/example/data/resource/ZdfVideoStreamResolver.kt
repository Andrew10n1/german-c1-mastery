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
            return contentUrl
                .replace("\\u002F", "/")
                .replace("\\/", "/")
                .takeIf { VideoSourcePolicy.isPermittedDirectMedia(it) }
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
                .header("User-Agent", "GermanC1Mastery/1.0 (in-app learning)")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Quelle nicht erreichbar (${response.code}).")
                // Validate the FINAL URL after redirects too, so an approved page
                // cannot redirect us to an arbitrary host.
                if (!VideoSourcePolicy.isApprovedPublisherPage(response.request.url.toString())) {
                    throw IOException("Unerlaubte Weiterleitung.")
                }
                val html = response.body?.string().orEmpty()
                extractContentUrl(html)
                    ?: throw IOException("Kein freigegebener Stream in der Quelle gefunden.")
            }
        }
    }
}
