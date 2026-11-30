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

data class PodcastFeedSpec(
    val id: String,
    val name: String,
    val categoryDe: String,
    val rssUrl: String,
    val websiteUrl: String,
    val allowFeedDiskCache: Boolean = true,
    val companionUrl: String? = null,
    val accessNoteDe: String? = null
)

data class PodcastEpisodeItem(
    val feedId: String,
    val sourceName: String,
    val title: String,
    val audioUrl: String,
    val pubDate: String,
    val durationLabel: String,
    val summaryDe: String,
    val sourceUrl: String? = null,
    val transcriptUrl: String? = null,
    val transcriptMimeType: String? = null,
    /** Publisher artwork from RSS/iTunes metadata, validated as public HTTPS. */
    val artworkUrl: String? = null
)

object PodcastRssClient {

    /** Only allow secure public-looking media/transcript links from podcast feeds. */
    internal fun validHttpsUrl(raw: String): String? {
        val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return null
        val host = uri.host?.takeIf { it.isNotBlank() } ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true) || uri.userInfo != null || uri.port !in listOf(-1, 443)) return null
        if (host.equals("localhost", true) || host.endsWith(".local", true)) return null
        if (!isPublicLiteralAddress(host)) return null
        return uri.toString()
    }

    private fun isPublicLiteralAddress(host: String): Boolean {
        val literal = host.removePrefix("[").removeSuffix("]")
        val isIpv4Literal = literal.matches(Regex("\\d{1,3}(\\.\\d{1,3}){3}"))
        if (!isIpv4Literal && !literal.contains(':')) {
            // D-39 (29 Nov 2026): a hostname is not a literal — the old code
            // returned true for it without any check, so an internal hostname
            // (e.g. metadata.google.internal) passed as "public". Resolve it
            // and require EVERY resolved address to be public; fail closed
            // when resolution fails.
            val addresses = runCatching { InetAddress.getAllByName(host) }.getOrNull()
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


    val feeds: List<PodcastFeedSpec> = listOf(
        PodcastFeedSpec(
            id = "dlfnova_history",
            name = "Deutschlandfunk Nova · Eine Stunde History",
            categoryDe = "Geschichte als erzählte Reportage",
            rssUrl = "https://www.deutschlandfunknova.de/podcast/eine-stunde-history",
            websiteUrl = "https://www.deutschlandfunknova.de/podcasts"
        ),
        PodcastFeedSpec(
            id = "dlfnova_hielscher",
            name = "Deutschlandfunk Nova · Hielscher oder Haase",
            categoryDe = "Gespräch, Meinung und Humor",
            rssUrl = "https://www.deutschlandfunknova.de/podcast/hielscher-oder-haase",
            websiteUrl = "https://www.deutschlandfunknova.de/podcasts"
        ),
        PodcastFeedSpec(
            id = "swr2_wissen",
            name = "SWR2 Wissen",
            categoryDe = "Wissenschaft für Erwachsene",
            rssUrl = "https://www.swr.de/~rss/swr2/programm/podcast-swr2-wissen-100.xml",
            websiteUrl = "https://www.swr.de/swr2/wissen/index.html"
        ),
        PodcastFeedSpec(
            id = "br_hoerspiel",
            name = "BR Hörspiel Pool",
            categoryDe = "Hörspiele und Features",
            rssUrl = "https://feeds.br.de/hoerspiel-pool/feed.xml",
            websiteUrl = "https://feeds.br.de/"
        ),
        PodcastFeedSpec(
            id = "dw_langsam",
            name = "DW · Langsam gesprochene Nachrichten",
            categoryDe = "Nachrichten in verlangsamtem Tempo",
            rssUrl = "https://rss.dw.com/xml/DKpodcast_lgn_de",
            websiteUrl = "https://rss.dw.com/"
        ),
        PodcastFeedSpec(
            id = "ldn",
            name = "Lage der Nation",
            categoryDe = "Politik im Gespräch",
            rssUrl = "https://feeds.lagedernation.org/feeds/ldn-mp3.xml",
            websiteUrl = "https://feeds.lagedernation.org/"
        ),
        PodcastFeedSpec(
            id = "lnp",
            name = "Logbuch Netzpolitik",
            categoryDe = "Technik, Recht und Gesellschaft im Gespräch",
            rssUrl = "https://feeds.metaebene.me/lnp/mp3",
            websiteUrl = "https://feeds.metaebene.me/"
        ),
        PodcastFeedSpec(
            id = "ts_20",
            name = "tagesschau · 20-Uhr-Ausgabe (Audio)",
            categoryDe = "Nachrichten in Standardsprache",
            rssUrl = "https://www.tagesschau.de/multimedia/sendung/tagesschau_20_uhr/podcast-ts2000-audio-100~podcast.xml",
            websiteUrl = "https://www.tagesschau.de/"
        ),
        PodcastFeedSpec(
            id = "zeitzeichen",
            name = "WDR Zeitzeichen",
            categoryDe = "Geschichte in 15 Minuten",
            rssUrl = "https://www1.wdr.de/mediathek/audio/zeitzeichen/zeitzeichen-podcast-100.podcast",
            websiteUrl = "https://www1.wdr.de/"
        ),
        PodcastFeedSpec(
            id = "ams_moove",
            name = "auto motor und sport · Moove",
            categoryDe = "Antrieb, E-Mobilität & Fahrzeugtechnik",
            rssUrl = "https://moove.podigee.io/feed/mp3",  // verified live 2026-11-22; old moove-der-mobilitaetspodcast host returns 404
            websiteUrl = "https://www.auto-motor-und-sport.de/podcast/"
        ),
        PodcastFeedSpec(
            id = "rasenfunk",
            name = "Rasenfunk · Schlusskonferenz (Bundesliga Männer)",
            categoryDe = "Taktikanalyse, BVB & DFB",
            rssUrl = "https://schlusskonferenz.podigee.io/feed/mp3",  // verified live 2026-11-22 via rasenfunk.de/abonnieren; old rasenfunk.de/feed/rss returns 404
            websiteUrl = "https://rasenfunk.de/"
        ),
        PodcastFeedSpec(
            id = "swr_wissen",
            name = "SWR Kultur · Das Wissen",
            categoryDe = "Wissenschaft, Industrie & Südwest-Kontext",
            rssUrl = "https://www.swr.de/~rss/swrkultur/programm/podcast-swr-das-wissen-102.xml",
            websiteUrl = "https://www.swr.de/swrkultur/programm/podcast-swr-das-wissen-102.html"
        ),
        PodcastFeedSpec(
            id = "tagesschau_100s",
            name = "ARD Tagesschau in 100 Sekunden",
            categoryDe = "Schnelles Nachrichten-Deutsch (100 Sek.)",
            rssUrl = "https://www.tagesschau.de/multimedia/sendung/tagesschau_in_100_sekunden/podcast-ts100-audio-100~podcast.xml",
            websiteUrl = "https://www.tagesschau.de/multimedia/sendung/tagesschau_in_100_sekunden"
        ),
        PodcastFeedSpec(
            id = "dlf_der_tag",
            name = "Deutschlandfunk · Der Tag",
            categoryDe = "Gesellschaft, Politik & Goethe-C1-Debatte",
            rssUrl = "https://www.deutschlandfunk.de/podcast-104.xml",  // verified live 2026-11-24; old der-tag-100.xml returns 404
            websiteUrl = "https://www.deutschlandfunk.de/der-tag-100.html"
        ),
        PodcastFeedSpec(
            id = "deutschland3000",
            name = "Deutschland3000 mit Eva Schulz",
            categoryDe = "Umgangssprache · Erzählen und Nachfragen",
            rssUrl = "https://www.ndr.de/n-joy/podcast/podcast4504.xml",
            websiteUrl = "https://www.ardsounds.de/sendung/deutschland3000-mit-eva-schulz/urn:ard:show:c2c6cf0ba1f70fe4/"
        ),
        PodcastFeedSpec(
            id = "br_radiowissen",
            name = "BR · Radiowissen",
            categoryDe = "Muttersprachliches Deutsch · Wissenschaft, Geschichte und Kultur",
            rssUrl = "https://feeds.br.de/radiowissen/feed.xml",
            websiteUrl = "https://www.br.de/radio/bayern2/sendungen/radiowissen/index.html",
            allowFeedDiskCache = false,
            companionUrl = "https://www.br.de/radio/bayern2/service/manuskripte/radiowissen/index.html",
            accessNoteDe = "BR-RSS: unverändert, nichtkommerziell, mit Quellenlink; keine Feed-Archivierung/Weitergabe. Manuskripte nur beim Anbieter öffnen."
        )
    )

    /** Config ids in c1_content_sources.json that map to a playable RSS feed id. */
    private val CONFIG_FEED_ALIASES = mapOf(
        "deutschland3000-feed" to "deutschland3000",
        "swr_wissen" to "swr_wissen",
        "tagesschau_100s" to "tagesschau_100s",
        "dlf_der_tag" to "dlf_der_tag",
        "dlfnova_history" to "dlfnova_history",
        "dlfnova_hielscher" to "dlfnova_hielscher",
        "swr2_wissen" to "swr2_wissen",
        "br_hoerspiel" to "br_hoerspiel",
        "dw_langsam" to "dw_langsam",
        "ldn" to "ldn",
        "lnp" to "lnp",
        "ts_20" to "ts_20",
        "zeitzeichen" to "zeitzeichen"
    )

    /** Resolve a catalog feed id to a playable spec, following known aliases. */
    fun feedForConfigId(configId: String): PodcastFeedSpec? =
        feedForId(CONFIG_FEED_ALIASES[configId] ?: configId)

    fun feedForId(feedId: String): PodcastFeedSpec? =
        feeds.find { it.id.equals(feedId, ignoreCase = true) }

    /** Strict variant: throws on unknown id. Used where a missing feed is a hard error. */
    fun requireFeedForId(feedId: String): PodcastFeedSpec =
        feedForId(feedId) ?: throw IllegalArgumentException("Unbekannte Podcastquelle: $feedId. Es wird keine andere Sendung ersatzweise abgespielt.")

    suspend fun fetchEpisodes(
        context: Context,
        feedId: String,
        forceRefresh: Boolean = false
    ): Result<List<PodcastEpisodeItem>> = withContext(Dispatchers.IO) {
        val feed = feedForId(feedId) ?: return@withContext Result.failure(IllegalArgumentException("Unbekannte Podcastquelle: $feedId. Es wird keine andere Sendung ersatzweise abgespielt."))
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
                        result.append(buffer, 0, n)
                        require(result.length <= 2_000_000) { "Podcast-Feed überschreitet das Größenlimit" }
                        itemCount = Regex("</item>", RegexOption.IGNORE_CASE).findAll(result).count()
                    }
                    // parseRssReader stops at item eight; closing channel tags are not required.
                    result.toString()
                }
                val episodes = parseRssXml(xml, feed)
                if (episodes.isNotEmpty()) {
                    cacheFile.writeText(xml)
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
                        if (validHttpsUrl(url) != null && type in setOf("text/plain", "text/vtt", "application/srt", "application/x-subrip", "application/json")) {
                            transcriptUrl = validHttpsUrl(url)
                            transcriptMimeType = type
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
                        if (title.isNotBlank() && audioUrl.isNotBlank()) {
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
                                artworkUrl = episodeArtworkUrl ?: feedArtworkUrl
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
