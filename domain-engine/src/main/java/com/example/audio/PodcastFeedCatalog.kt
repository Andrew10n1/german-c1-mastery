package com.example.audio

data class PodcastFeedSpec(
    val id: String,
    val name: String,
    val categoryDe: String,
    val rssUrl: String,
    val websiteUrl: String,
    val allowFeedDiskCache: Boolean = true,
    val companionUrl: String? = null,
    val accessNoteDe: String? = null,
    /** Topic and format tags (WISSEN, POLITIK, FEATURE, ...), used by [PodcastFeedPicker]. Empty for the hand-picked base feeds. */
    val tags: Set<String> = emptySet(),
    /** Video feed (8 Dec 2026): episodes carry a direct video file ([PodcastEpisodeItem.videoUrl]) and may have no audio enclosure. */
    val video: Boolean = false
)

/**
 * Static podcast feed catalog (moved out of PodcastRssClient so the domain
 * engine can verify feed provenance without depending on network code).
 */
object PodcastFeedCatalog {

    private val baseFeeds: List<PodcastFeedSpec> = listOf(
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

    /**
     * Hand-picked base feeds first (the first one stays dlfnova_history), then the generated library, then the BR feed that is
     * kept last. Library ids start with `lib_` and never clash with a base id.
     */
    val feeds: List<PodcastFeedSpec> = baseFeeds.dropLast(1) + PodcastFeedLibrary.feeds.filter { lib -> baseFeeds.none { it.id == lib.id || it.rssUrl == lib.rssUrl } } + baseFeeds.last()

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
}
