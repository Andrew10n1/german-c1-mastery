package com.example.audio

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL



object PodcastRssClient {
    private const val ITEM_END_TAG = "</item>"
    private val ITEM_END = Regex(ITEM_END_TAG, RegexOption.IGNORE_CASE)


    /** Published transcript formats the app reads, best first (see [PodcastTranscriptRepository.parse]). */
    private val TRANSCRIPT_PREFERENCE = listOf("text/vtt", "application/srt", "application/x-subrip", "application/json", "text/plain")

    /** Only allow secure public-looking media/transcript links from podcast feeds. */
    fun validHttpsUrl(raw: String): String? {
        val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return null
        val host = uri.host?.takeIf { it.isNotBlank() } ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true) || uri.userInfo != null || uri.port !in listOf(-1, 443)) return null
        if (host.equals("localhost", true) || host.endsWith(".local", true)) return null
        if (!isPublicLiteralAddress(host)) return null
        return uri.toString()
    }

    /**
     * DNS lookup used for hostname checks. Production uses the system resolver;
     * unit tests replace it so fake feed hosts resolve deterministically offline.
     */
    @Volatile
    var hostResolver: (String) -> Array<InetAddress> = { InetAddress.getAllByName(it) }

    private fun isPublicLiteralAddress(host: String): Boolean {
        val literal = host.removePrefix("[").removeSuffix("]")
        val isIpv4Literal = literal.matches(Regex("\\d{1,3}(\\.\\d{1,3}){3}"))
        if (!isIpv4Literal && !literal.contains(':')) {
            // D-39 (29 Nov 2026): a hostname is not a literal — the old code
            // returned true for it without any check, so an internal hostname
            // (e.g. metadata.google.internal) passed as "public". Resolve it
            // and require EVERY resolved address to be public; fail closed
            // when resolution fails.
            val addresses = runCatching { hostResolver(host) }.getOrNull()
                ?: return false
            if (addresses.isEmpty()) return false
            return addresses.all { isPublicAddress(it) }
        }
        val address = runCatching { InetAddress.getByName(literal) }.getOrNull() ?: return false
        return isPublicAddress(address)
    }

    /** True only for a public (non-private, non-loopback, non-link-local, non-multicast, non-ULA) address. */
    private fun isPublicAddress(address: InetAddress): Boolean =
        !address.isAnyLocalAddress && !address.isLoopbackAddress &&
            !address.isLinkLocalAddress && !address.isSiteLocalAddress &&
            !address.isMulticastAddress &&
            !(address.address.size == 16 && (address.address[0].toInt() and 0xfe) == 0xfc)





    val feeds: List<PodcastFeedSpec> get() = PodcastFeedCatalog.feeds

    fun feedForConfigId(configId: String): PodcastFeedSpec? = PodcastFeedCatalog.feedForConfigId(configId)

    fun feedForId(feedId: String): PodcastFeedSpec? = PodcastFeedCatalog.feedForId(feedId)

    fun requireFeedForId(feedId: String): PodcastFeedSpec = PodcastFeedCatalog.requireFeedForId(feedId)

    suspend fun fetchEpisodes(
        context: Context,
        feedId: String,
        forceRefresh: Boolean = false
    ): Result<List<PodcastEpisodeItem>> {
        val feed = feedForId(feedId) ?: return Result.failure(IllegalArgumentException("Unbekannte Podcastquelle: $feedId. Es wird keine andere Sendung ersatzweise abgespielt."))
        return fetchFeed(context, feed, forceRefresh)
    }

    /** Fetch a feed that is not in [PodcastFeedCatalog], e.g. a [VideoFeedLibrary] video feed. Same limits and cache as [fetchEpisodes]. */
    suspend fun fetchFeed(
        context: Context,
        feed: PodcastFeedSpec,
        forceRefresh: Boolean = false
    ): Result<List<PodcastEpisodeItem>> = withContext(Dispatchers.IO) {
        val cacheDir = File(context.cacheDir, "rss_feeds").apply { mkdirs() }
        val cacheFile = File(cacheDir, "${feed.id}.xml")
        val maxAgeMs = 6L * 3_600_000L

        if (!feed.allowFeedDiskCache) cacheFile.delete()
        if (feed.allowFeedDiskCache && !forceRefresh && cacheFile.exists() && (System.currentTimeMillis() - cacheFile.lastModified()) < maxAgeMs) {
            val cachedParsed = runCatching { parseRssXml(cacheFile.readText(), feed) }.getOrNull()
            if (!cachedParsed.isNullOrEmpty()) {
                return@withContext Result.success(cachedParsed)
            }
        }

        val networkResult = runCatching {
            val conn = (URL(feed.rssUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 12_000
                instanceFollowRedirects = true
                // (Entdecken sources, 29 Nov 2026.) The app's own UA
                // ("GermanC1MasteryApp/2.0 (Personal)") is the most likely
                // publisher-side block for podcast RSS: several hosts sit
                // behind bot protection that rejects non-browser clients,
                // so podcast episodes never loaded. Same stock
                // Chrome-on-Android UA as the feed fetcher.
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36")
                setRequestProperty("Accept", "application/rss+xml, application/xml, text/xml")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("HTTP $code beim Laden des RSS-Feeds (${feed.name})")
                }
                if (!feed.allowFeedDiskCache) {
                    return@runCatching conn.inputStream.bufferedReader().use { reader ->
                        parseRssReader(object : java.io.FilterReader(reader) {
                            var count = 0
                            override fun read(buffer: CharArray, offset: Int, length: Int): Int {
                                val n = super.read(buffer, offset, length)
                                if (n > 0) count += n
                                require(count <= 1_000_000) { "Podcast feed excerpt exceeds limit" }
                                return n
                            }
                        }, feed)
                    }
                }
                // Stop after eight playable items, not after downloading a multi-megabyte archive.
                // A bounded reader rejects oversized/malformed prefixes without unbounded allocation.
                val xml = conn.inputStream.bufferedReader().use { reader ->
                    val result = StringBuilder()
                    val buffer = CharArray(8192)
                    var itemCount = 0
                    while (itemCount < 8) {
                        // Cancellation is cooperative: a blocking read cannot
                        // be interrupted, but check between chunks so leaving
                        // the screen aborts the fetch instead of draining it.
                        ensureActive()
                        val n = reader.read(buffer)
                        if (n < 0) break
                        // Bug sweep 12 Dec 2026 (BA-20): count only in the new chunk (plus 6 chars of overlap for a tag
                        // split across reads); re-scanning the whole buffer after every chunk was quadratic on big feeds.
                        val scanFrom = (result.length - (ITEM_END_TAG.length - 1)).coerceAtLeast(0)
                        result.append(buffer, 0, n)
                        require(result.length <= 2_000_000) { "Podcast-Feed überschreitet das Größenlimit" }
                        itemCount += ITEM_END.findAll(result, scanFrom).count()
                    }
                    // parseRssReader stops at item eight; closing channel tags are not required.
                    result.toString()
                }
                val episodes = parseRssXml(xml, feed)
                if (episodes.isNotEmpty()) {
                    // Bug sweep 8 Dec 2026: a failed cache write (disk full) must not turn a
                    // successfully parsed feed into an error; temp+rename keeps a crash from
                    // leaving a truncated cache file behind.
                    runCatching {
                        val tmp = File(cacheFile.parentFile, cacheFile.name + ".tmp")
                        tmp.writeText(xml)
                        if (!tmp.renameTo(cacheFile)) tmp.delete()
                    }
                }
                episodes
            } finally {
                conn.disconnect()
            }
        }

        if (networkResult.isSuccess && networkResult.getOrNull()?.isNotEmpty() == true) {
            return@withContext networkResult
        }

        if (feed.allowFeedDiskCache && cacheFile.exists()) {
            val stale = runCatching { parseRssXml(cacheFile.readText(), feed) }.getOrNull()
            if (!stale.isNullOrEmpty()) {
                return@withContext Result.success(stale)
            }
        }

        val err = networkResult.exceptionOrNull()
        Result.failure(err ?: IllegalStateException("Keine Audio-Episoden im Feed gefunden."))
    }

    fun parseRssXml(xml: String, feed: PodcastFeedSpec): List<PodcastEpisodeItem> = parseRssReader(StringReader(xml), feed)

    private fun parseRssReader(reader: java.io.Reader, feed: PodcastFeedSpec): List<PodcastEpisodeItem> {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(reader)

        val items = mutableListOf<PodcastEpisodeItem>()
        var insideItem = false
        var title = ""
        var audioUrl = ""
        var pubDate = ""
        var duration = ""
        var description = ""
        var currentTag = ""
        var sourceUrl = ""
        var transcriptUrl: String? = null
        var transcriptMimeType: String? = null
        var feedArtworkUrl: String? = null
        var episodeArtworkUrl: String? = null
        var videoUrl: String? = null
        var insideChannelImage = false

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT && items.size < 8) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.lowercase()
                    currentTag = tag
                    if (tag == "item") {
                        insideItem = true
                        title = ""
                        audioUrl = ""
                        pubDate = ""
                        duration = ""
                        description = ""
                        sourceUrl = ""
                        transcriptUrl = null
                        transcriptMimeType = null
                        episodeArtworkUrl = null
                        videoUrl = null
                    } else if (tag == "itunes:image" || tag == "podcast:image") {
                        val image = validHttpsUrl(parser.getAttributeValue(null, "href").orEmpty())
                        if (insideItem) episodeArtworkUrl = image else feedArtworkUrl = image
                    } else if (!insideItem && tag == "image") {
                        insideChannelImage = true
                    } else if (!insideItem && insideChannelImage && tag == "url") {
                        currentTag = "channel_image_url"
                    } else if (insideItem && (tag == "podcast:transcript" || tag == "transcript")) {
                        val url = parser.getAttributeValue(null, "url").orEmpty()
                        val type = parser.getAttributeValue(null, "type").orEmpty().substringBefore(';').lowercase()
                        // 12 Dec 2026: Podlove feeds (Forschergeist, CRE, LNP) list one item's transcript twice, as
                        // WebVTT and as Podcast Index JSON. Keep the best format instead of the last tag: VTT is the
                        // smallest of the timed formats, so a three-hour talk stays under the transcript size limit.
                        val rank = TRANSCRIPT_PREFERENCE.indexOf(type)
                        val currentRank = transcriptMimeType?.let { TRANSCRIPT_PREFERENCE.indexOf(it) } ?: Int.MAX_VALUE
                        if (rank in 0 until currentRank) {
                            validHttpsUrl(url)?.let {
                                transcriptUrl = it
                                transcriptMimeType = type
                            }
                        }
                    } else if (insideItem && tag == "enclosure") {
                        val encUrl = parser.getAttributeValue(null, "url").orEmpty()
                        val encType = parser.getAttributeValue(null, "type").orEmpty()
                        // D-40 (29 Nov 2026): the media check looks at the URL
                        // PATH extension, not a substring of the whole URL (a
                        // ".mp3" in a query string or a path segment is not a
                        // media file), and a blank enclosure type no longer
                        // counts as audio. A declared audio MIME type is still
                        // authoritative (podigee serves extension-less mp3s).
                        val encPath = runCatching { URI(encUrl.trim()) }.getOrNull()?.path
                            .orEmpty().lowercase()
                        val isAudioPath = encPath.endsWith(".mp3") || encPath.endsWith(".m4a")
                        if (validHttpsUrl(encUrl) != null && (encType.contains("audio", true) || isAudioPath)) {
                            audioUrl = validHttpsUrl(encUrl).orEmpty()
                        }
                        // Video feeds (8 Dec 2026): a video enclosure on a permitted media host is kept as the episode's video.
                        val isVideoPath = encPath.endsWith(".mp4") || encPath.endsWith(".m4v")
                        if (feed.video && videoUrl == null && (encType.startsWith("video/", true) || isVideoPath) &&
                            com.example.domain.engine.VideoSourcePolicy.isPermittedDirectMedia(encUrl.trim()) && validHttpsUrl(encUrl) != null
                        ) {
                            videoUrl = validHttpsUrl(encUrl)
                        }
                    }
                }
                XmlPullParser.TEXT, XmlPullParser.CDSECT -> {
                    if (insideItem) {
                        val text = parser.text?.trim().orEmpty()
                        if (text.isNotEmpty()) {
                            when (currentTag) {
                                "title" -> title += text
                                "link" -> sourceUrl += text
                                "pubdate" -> pubDate += text
                                "itunes:duration", "duration" -> duration += text
                                "description", "itunes:summary" -> if (description.length < 280) description += text
                            }
                        }
                    } else if (currentTag == "channel_image_url") {
                        feedArtworkUrl = validHttpsUrl(parser.text?.trim().orEmpty())
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.lowercase()
                    if (tag == "item" && insideItem) {
                        insideItem = false
                        if (title.isNotBlank() && (audioUrl.isNotBlank() || (feed.video && videoUrl != null))) {
                            val cleanDesc = description
                                .replace(Regex("<[^>]*>"), " ")
                                .replace(Regex("\\s+"), " ")
                                .trim()
                                .take(200)
                            items += PodcastEpisodeItem(
                                feedId = feed.id,
                                sourceName = feed.name,
                                title = title.trim(),
                                audioUrl = audioUrl.trim(),
                                pubDate = pubDate.take(16).trim(),
                                // D-41 (29 Nov 2026): a missing duration is not a
                                // live stream — the old "Live-MP3" label claimed one.
                                durationLabel = duration.ifBlank { "—" },
                                summaryDe = cleanDesc,
                                sourceUrl = validHttpsUrl(sourceUrl),
                                transcriptUrl = transcriptUrl,
                                transcriptMimeType = transcriptMimeType,
                                artworkUrl = episodeArtworkUrl ?: feedArtworkUrl,
                                videoUrl = videoUrl
                            )
                        }
                    } else if (tag == "image") {
                        insideChannelImage = false
                    }
                    currentTag = ""
                }
            }
            if (items.size >= 8) break
            eventType = parser.next()
        }
        return items.take(8)
    }
}
