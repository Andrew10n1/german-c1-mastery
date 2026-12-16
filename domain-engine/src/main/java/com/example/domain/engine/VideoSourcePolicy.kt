package com.example.domain.engine

import java.net.URI

/**
 * Source-specific video playback policy (Task 3).
 *
 * We never fabricate media availability. A provider either exposes a direct,
 * permitted HTTPS media URL (native playback), an authorised embeddable page
 * (publisher-controlled playback inside the app), or nothing we may play
 * (honest external fallback). Caption/transcript availability is a separate,
 * explicitly reported signal — the abridged study transcript comes only from
 * the reviewed curated bank, never from scraping a player.
 *
 * Pure JVM logic (no Android types) so the full source matrix is unit-testable.
 */
object VideoSourcePolicy {

    enum class PlaybackMode {
        /** Direct permitted HTTPS media; in-app native player. */
        NATIVE_DIRECT,
        /** Approved publisher page; playback controlled by the provider embed. */
        PUBLISHER_EMBED,
        /** No permitted in-app playback; external source link only. */
        EXTERNAL_FALLBACK
    }

    data class Decision(
        val mode: PlaybackMode,
        val playbackUrl: String?,
        val reasonDe: String,
        val nativeControlsAvailable: Boolean
    )

    private val APPROVED_EMBED_HOSTS = setOf(
        "deutschlandfunkkultur.de", "swr.de", "dw.com", "zdf.de", "zdfheute.de",
        "podigee.io", "youtube-nocookie.com", "ardmediathek.de", "srf.ch"
    )

    private val APPROVED_DIRECT_MEDIA_HOSTS = setOf(
        "zdf.de", "zdfheute.de", "utstreaming.zdf.de", "zdfvod.akamaized.net",
        "zdfvod-rwrtr.akamaized.net", "ard-mcdn.de", "swr.de",
        "dw.com", "podigee-cdn.net", "deutschlandfunk.de",
        // Wikimedia Commons files (CC video catalogue entries, e.g. .webm); the extension rule still applies
        "upload.wikimedia.org",
        // Video feeds (8 Dec 2026): DW and ZDF serve their feed MP4s from these exact CDN hosts (not all of akamaihd.net)
        "tvdownloaddw-a.akamaihd.net", "podfileszdf-a.akamaihd.net"
    )

    /** Hosts that serve media, not web pages — D-43. */
    private val MEDIA_CDN_HOSTS = setOf(
        "zdfvod.akamaized.net", "zdfvod-rwrtr.akamaized.net", "ard-mcdn.de",
        "podigee-cdn.net", "utstreaming.zdf.de"
    )

    /** Path segments that mark a publisher page as a video page — D-42. */
    private val VIDEO_PAGE_PATH_MARKERS = listOf(
        "video", "mediathek", "embed", "watch", "player", "sendung",
        // ZDF explainer pages (29 Nov 2026 — device feedback): the curated
        // ZDF Global Politix video lives at zdf.de/explainer/… — without
        // this marker decide() returned EXTERNAL_FALLBACK for it and the
        // player showed a dead end ("Video nicht verfügbar") instead of
        // the provider embed.
        "explainer"
    )

    private fun parseHttps(raw: String): URI? {
        val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        if (uri.rawUserInfo != null || (uri.port != -1 && uri.port != 443)) return null
        return uri.takeIf { !it.host.isNullOrBlank() }
    }

    private fun hostMatches(host: String?, allowed: Set<String>): Boolean {
        if (host.isNullOrBlank()) return false
        val normalized = host.lowercase().trimEnd('.')
        return allowed.any { normalized == it || normalized.endsWith(".$it") }
    }

    /**
     * True only for a permitted direct media URL on an allowlisted host.
     * Used by the stream resolver so a fetched URL cannot bypass this policy.
     */
    fun isPermittedDirectMedia(raw: String?): Boolean {
        val uri = raw?.takeIf { it.isNotBlank() }?.let(::parseHttps) ?: return false
        if (!hostMatches(uri.host, APPROVED_DIRECT_MEDIA_HOSTS)) return false
        if (uri.path?.endsWithMediaPath() == true) return true
        // D-43 (29 Nov 2026): an extension-less URL on a dedicated media CDN
        // is media — the host serves media, not web pages — so no media
        // extension is needed. The path must be a real resource (not the
        // host root) and must not be a web page.
        val path = uri.path.orEmpty()
        return hostMatches(uri.host, MEDIA_CDN_HOSTS) &&
            path.length > 1 && !path.hasWebPageExtension()
    }

    /** True for a path ending in a web-page extension (.html, .php, ...). */
    private fun String.hasWebPageExtension(): Boolean =
        substringBefore('?').substringBefore('#').lowercase().let { path ->
            path.endsWith(".html") || path.endsWith(".htm") || path.endsWith(".php") ||
                path.endsWith(".aspx") || path.endsWith(".jsp")
        }

    /**
     * True only for an approved publisher page that actually looks like a video
     * page. D-42 (29 Nov 2026): the old code granted PUBLISHER_EMBED to any
     * page on an approved host, including plain articles with no video.
     */
    private fun looksLikeVideoPage(uri: URI): Boolean {
        val host = uri.host?.lowercase().orEmpty()
        if (host == "youtube-nocookie.com" || host.endsWith(".youtube-nocookie.com")) return true
        val path = uri.path?.lowercase().orEmpty()
        return VIDEO_PAGE_PATH_MARKERS.any { path.contains(it) }
    }

    /** True only for an approved publisher page whose stream may be resolved. */
    fun isApprovedPublisherPage(raw: String): Boolean {
        val uri = parseHttps(raw) ?: return false
        return hostMatches(uri.host, APPROVED_EMBED_HOSTS)
    }

    /**
     * Test-only seam (16 Dec 2026): instrumented playback-recovery tests serve media from
     * a loopback mock on 127.0.0.1, which parseHttps correctly rejects (plain http, custom
     * port). Production code never sets this flag; only androidTest does, and only
     * loopback http URLs pass through it.
     */
    @Volatile
    var loopbackDirectMediaForTesting: Boolean = false

    /** Decide how a video resource may be played, with an honest reason. */
    fun decide(
        resourceUrl: String,
        directVideoUrl: String? = null,
        allowEmbed: Boolean = true
    ): Decision {
        // D-43: the NATIVE_DIRECT branch uses the same isPermittedDirectMedia
        // rule as the stream resolver, so extension-less CDN media is native
        // here too (one rule, not two).
        if (loopbackDirectMediaForTesting && directVideoUrl != null &&
            directVideoUrl.startsWith("http://127.0.0.1:")
        ) {
            return Decision(
                PlaybackMode.NATIVE_DIRECT, directVideoUrl,
                "Loopback-Testquelle.",
                nativeControlsAvailable = true
            )
        }
        val directUri = directVideoUrl?.takeIf { it.isNotBlank() }?.let { parseHttps(it) }
        if (directUri != null && isPermittedDirectMedia(directVideoUrl)) {
            return Decision(
                PlaybackMode.NATIVE_DIRECT, directUri.toString(),
                "Direktes, freigegebenes Medienfile – Wiedergabe mit nativen Steuerungen in der App.",
                nativeControlsAvailable = true
            )
        }
        val page = parseHttps(resourceUrl)
        if (allowEmbed && page != null && hostMatches(page.host, APPROVED_EMBED_HOSTS) &&
            looksLikeVideoPage(page)
        ) {
            return Decision(
                PlaybackMode.PUBLISHER_EMBED, page.toString(),
                "Wiedergabe im eingebetteten Anbieter-Player. Steuerungen und Untertitel liegen beim Anbieter; die App bietet Vollbild und Quellenlink.",
                nativeControlsAvailable = false
            )
        }
        return Decision(
            PlaybackMode.EXTERNAL_FALLBACK, null,
            "Für diese Quelle ist keine erlaubte In-App-Wiedergabe verfügbar. Bitte beim Anbieter öffnen.",
            nativeControlsAvailable = false
        )
    }

    private fun String.endsWithMediaPath(): Boolean =
        substringBefore('?').substringBefore('#').lowercase().let { path ->
            path.endsWith(".mp4") || path.endsWith(".webm") || path.endsWith(".m4v") ||
                path.endsWith(".mp3") || path.endsWith(".m3u8")
        }

    /**
     * Truthful caption label. Only a served, reviewed study transcript may be
     * described as available for tap-to-practice; auto or metadata-only tracks
     * are explicitly not study captions.
     */
    fun captionLabel(outcome: VideoTranscriptIngestion.StudyOutcome): String = when (outcome) {
        is VideoTranscriptIngestion.StudyOutcome.Served -> "Geprüftes Transkript · Wörter antippbar"
        is VideoTranscriptIngestion.StudyOutcome.NotServed -> when (outcome.review) {
            VideoTranscriptIngestion.ReviewState.AUTO_FETCHED -> "Auto-Untertitel ungeprüft · nicht als Lerntext"
            VideoTranscriptIngestion.ReviewState.METADATA_ONLY -> "Kein geprüftes Transkript verfügbar"
            VideoTranscriptIngestion.ReviewState.REVIEWED -> "Transkript in dieser Version nicht lesbar"
        }
    }
}
