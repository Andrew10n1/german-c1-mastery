package com.example.audio

import android.content.Context
import android.util.Log
import org.json.JSONObject

/**
 * Curated, bundled podcast catalogue (8 Dec 2026; owner decisions of 7 Dec 2026). Nothing in it is
 * written by the app: every entry points at a real recording that is streamed from the publisher or
 * from Wikimedia Commons / archive.org, never copied into the APK. Only the metadata (title, source,
 * licence, attribution, honest difficulty note) lives in `assets/podcasts/podcast_catalogue.json`.
 *
 * Licence honesty is enforced here, not just documented: an entry is either [PodcastVerification.VERIFIED]
 * (licence name + URL + how and when it was verified), [PodcastVerification.RSS_STREAM] (streamed from the
 * publisher's own free RSS feed, licence recorded but not verified; private-build decision of 10 Dec 2026,
 * must be licensed or replaced for a public release) or [PodcastVerification.NEEDS_VERIFICATION]
 * (no licence claimed, no stream, only a link to the publisher page). [PodcastCatalogueLoader.parse] drops
 * any entry that breaks these rules and lists it in [PodcastCatalogue.skipped].
 */
enum class PodcastTranscriptStatus(val jsonKey: String, val chipDe: String) {
    /** The publisher supplies text or captions ([PodcastCatalogueEntry.transcriptUrl]). */
    PUBLISHED("veroeffentlicht", "Transkript veröffentlicht"),

    /** No published text; the learner may create a local "KI-generiertes Transkript" (Whisper, on device). */
    ASR_POSSIBLE("ki_moeglich", "KI-Transkript möglich"),

    /** No transcript is offered in the app. */
    NONE("keins", "Kein Transkript");

    companion object {
        fun fromKey(key: String?): PodcastTranscriptStatus? = values().firstOrNull { it.jsonKey == key }
    }
}

enum class PodcastVerification(val jsonKey: String) {
    VERIFIED("verified"),

    /** Streamed from the publisher's own free RSS feed; licence recorded, not verified. Private build only. */
    RSS_STREAM("rss_stream"),

    NEEDS_VERIFICATION("needs_verification");

    companion object {
        fun fromKey(key: String?): PodcastVerification? = values().firstOrNull { it.jsonKey == key }
    }
}

/** What the learner gets: an in-app audio stream, or a link to a page (video file / publisher site). */
enum class PodcastMediaKind(val jsonKey: String) {
    AUDIO("audio"),
    VIDEO_FILE("video"),
    PAGE("page");

    companion object {
        fun fromKey(key: String?): PodcastMediaKind? = values().firstOrNull { it.jsonKey == key }
    }
}

data class PodcastShow(
    val id: String,
    val title: String,
    val publisher: String,
    val websiteUrl: String,
    val noteDe: String
)

data class PodcastCatalogueEntry(
    val id: String,
    val showId: String,
    val title: String,
    val publisher: String,
    val language: String,
    val durationSec: Int?,
    val audioBytes: Long?,
    /** Null exactly when [verification] is NEEDS_VERIFICATION: no licence is claimed. */
    val licenseName: String?,
    val licenseUrl: String?,
    val attributionDe: String,
    val verification: PodcastVerification,
    /** How the licence was verified (verified) or what is still open (needs verification). */
    val verificationNoteDe: String,
    val verifiedOn: String?,
    val mediaKind: PodcastMediaKind,
    /** Stream URL (https). Only for [PodcastMediaKind.AUDIO]. */
    val audioUrl: String?,
    /** Page of the publisher / Commons file page. Always present. */
    val pageUrl: String,
    val publishedOn: String?,
    val topicDe: String?,
    val transcript: PodcastTranscriptStatus,
    val transcriptUrl: String?,
    val transcriptMimeType: String?,
    /** Honest register note; the UI labels it "modellgeschätzt". */
    val levelNoteDe: String,
    /** Personality-rights / political-content warning, null when none applies. */
    val warningDe: String?,
    /** Direct https file URL of a verified [PodcastMediaKind.VIDEO_FILE]; null keeps the entry link-only. */
    val videoUrl: String? = null
) {
    val isPlayableVideo: Boolean get() = mediaKind == PodcastMediaKind.VIDEO_FILE && videoUrl != null
    val isVerified: Boolean get() = verification == PodcastVerification.VERIFIED
    val isStreamable: Boolean get() = mediaKind == PodcastMediaKind.AUDIO && audioUrl != null

    /** True when the attribution card should show [verificationNoteDe] (everything except plain link cards). */
    val showsVerificationNote: Boolean get() = verification != PodcastVerification.NEEDS_VERIFICATION

    /** "1:23:14" / "26:09" for the player's duration label, "" when unknown. */
    val durationLabel: String
        get() {
            val total = durationSec ?: return ""
            val h = total / 3600
            val m = (total % 3600) / 60
            val s = total % 60
            return if (h > 0) String.format(java.util.Locale.ROOT, "%d:%02d:%02d", h, m, s)
            else String.format(java.util.Locale.ROOT, "%d:%02d", m, s)
        }

    /** The existing player and ASR repository work on [PodcastEpisodeItem]; null when there is no stream. */
    fun toEpisodeItem(showTitle: String): PodcastEpisodeItem? {
        val url = audioUrl ?: return null
        return PodcastEpisodeItem(
            feedId = showId,
            sourceName = showTitle,
            title = title,
            audioUrl = url,
            pubDate = publishedOn.orEmpty(),
            durationLabel = durationLabel,
            summaryDe = "",
            sourceUrl = pageUrl,
            transcriptUrl = transcriptUrl,
            transcriptMimeType = transcriptMimeType
        )
    }
}

data class PodcastCatalogue(
    val shows: List<PodcastShow>,
    val entries: List<PodcastCatalogueEntry>,
    val footerDe: String,
    /** "id: reason" for every entry or show the parser refused. Empty for a healthy asset. */
    val skipped: List<String>
) {
    fun show(id: String): PodcastShow? = shows.firstOrNull { it.id == id }
    fun entry(id: String): PodcastCatalogueEntry? = entries.firstOrNull { it.id == id }

    /** Shows in file order, only those that have entries; entries keep file order. */
    fun groupedByShow(): List<Pair<PodcastShow, List<PodcastCatalogueEntry>>> =
        shows.mapNotNull { s -> entries.filter { it.showId == s.id }.takeIf { it.isNotEmpty() }?.let { s to it } }

    companion object {
        val EMPTY = PodcastCatalogue(emptyList(), emptyList(), "", emptyList())
    }
}

object PodcastCatalogueLoader {
    private const val TAG = "PodcastCatalogue"
    const val FILE = "podcasts/podcast_catalogue.json"

    /** Transcript formats [PodcastTranscriptRepository.parse] understands. */
    private val SUPPORTED_TRANSCRIPT_MIME = setOf(
        "text/plain", "text/vtt", "application/srt", "application/x-subrip", "application/json"
    )

    /** Failure = file missing or not JSON (the UI shows its error state with a retry). Empty is a success. */
    fun load(context: Context?): Result<PodcastCatalogue> {
        if (context == null) return Result.failure(IllegalStateException("no context"))
        return runCatching {
            val raw = context.assets.open(FILE).bufferedReader().use { it.readText() }
            parse(JSONObject(raw))
        }.onFailure { Log.w(TAG, "$FILE unusable: ${it.message}") }
    }

    fun parse(root: JSONObject): PodcastCatalogue {
        val skipped = mutableListOf<String>()
        val shows = mutableListOf<PodcastShow>()
        val showArr = root.optJSONArray("shows")
        if (showArr != null) for (i in 0 until showArr.length()) {
            val o = showArr.optJSONObject(i) ?: continue
            runCatching {
                val id = o.getString("id").trim()
                require(id.isNotEmpty()) { "empty show id" }
                require(shows.none { it.id == id }) { "duplicate show id" }
                val site = o.getString("websiteUrl")
                require(site.startsWith("https://")) { "websiteUrl must be https" }
                shows += PodcastShow(
                    id, o.getString("title").trim(), o.getString("publisher").trim(), site, o.optString("noteDe")
                )
            }.onFailure { skipped += "show ${o.optString("id", "?")}: ${it.message}" }
        }
        val entries = mutableListOf<PodcastCatalogueEntry>()
        val entryArr = root.optJSONArray("entries")
        if (entryArr != null) for (i in 0 until entryArr.length()) {
            val o = entryArr.optJSONObject(i) ?: continue
            runCatching { parseEntry(o, shows.map { it.id }.toSet(), shows.associate { it.id to it.websiteUrl }, entries.map { it.id }.toSet()) }
                .onSuccess { entries += it }
                .onFailure { skipped += "${o.optString("id", "?")}: ${it.message}" }
        }
        skipped.forEach { Log.w(TAG, "skipped $it") }
        return PodcastCatalogue(shows, entries, root.optString("footerDe"), skipped)
    }

    private fun JSONObject.optNonBlank(key: String): String? =
        if (isNull(key)) null else optString(key).trim().takeIf { it.isNotEmpty() }

    private fun parseEntry(o: JSONObject, showIds: Set<String>, showSites: Map<String, String>, seenIds: Set<String>): PodcastCatalogueEntry {
        val id = o.getString("id").trim()
        require(id.isNotEmpty()) { "empty id" }
        require(id !in seenIds) { "duplicate id" }
        val showId = o.getString("showId")
        require(showId in showIds) { "unknown show $showId" }
        val title = o.getString("title").trim()
        require(title.isNotEmpty()) { "empty title" }
        val language = o.optNonBlank("language") ?: error("language missing")
        val verification = PodcastVerification.fromKey(o.optString("verification")) ?: error("bad verification")
        // Feeds repeat episodes without a per-episode page (DLF Nova does). rss_stream entries may leave
        // pageUrl blank and fall back to the show's websiteUrl; every other kind needs the real https page.
        val pageUrlRaw = o.optString("pageUrl").trim()
        val pageUrl = if (pageUrlRaw.isBlank() && verification == PodcastVerification.RSS_STREAM) {
            showSites[showId] ?: error("rss entry without pageUrl needs a show websiteUrl")
        } else pageUrlRaw
        require(pageUrl.startsWith("https://")) { "pageUrl must be https" }
        val kind = PodcastMediaKind.fromKey(o.optString("mediaKind")) ?: error("bad mediaKind")
        val transcript = PodcastTranscriptStatus.fromKey(o.optString("transcript")) ?: error("bad transcript status")
        val licenseName = o.optNonBlank("licenseName")
        val licenseUrl = o.optNonBlank("licenseUrl")
        val audioUrl = o.optNonBlank("audioUrl")
        val duration = if (o.isNull("durationSec")) null else o.optInt("durationSec", -1)
        require(duration == null || duration in 1..86_400) { "durationSec out of range" }
        val attribution = o.optString("attributionDe").trim()
        val note = o.optString("verificationNoteDe").trim()
        val level = o.optString("levelNoteDe").trim()
        val videoUrl = o.optNonBlank("videoUrl")
        val transcriptUrl = o.optNonBlank("transcriptUrl")
        val transcriptMime = o.optNonBlank("transcriptMimeType")

        when (verification) {
            PodcastVerification.VERIFIED -> {
                require(licenseName != null && licenseUrl != null) { "verified entry needs licenceName and licenceUrl" }
                require(licenseUrl.startsWith("https://") || licenseUrl.startsWith("http://creativecommons.org/")) {
                    "licenceUrl must be a Creative Commons / https URL"
                }
                require(attribution.isNotEmpty()) { "verified entry needs an attribution text" }
                require(note.isNotEmpty() && !o.optNonBlank("verifiedOn").isNullOrEmpty()) {
                    "verified entry needs verificationNoteDe and verifiedOn"
                }
                require(level.isNotEmpty()) { "verified entry needs a levelNoteDe" }
            }
            PodcastVerification.RSS_STREAM -> {
                require(licenseName != null) { "rss entry records its licence name" }
                require(licenseUrl == null || licenseUrl.startsWith("https://")) { "licenceUrl must be https when set" }
                require(attribution.isNotEmpty()) { "rss entry needs an attribution text" }
                require(note.isNotEmpty()) { "rss entry must explain the feed stream and the private-build status" }
                require(level.isNotEmpty()) { "rss entry needs a levelNoteDe" }
            }
            PodcastVerification.NEEDS_VERIFICATION -> {
                require(licenseName == null && licenseUrl == null) { "unverified entry must not claim a licence" }
                require(audioUrl == null && kind == PodcastMediaKind.PAGE) { "unverified entry is a page link only" }
                require(transcript == PodcastTranscriptStatus.NONE) { "unverified entry offers no transcript" }
                require(note.isNotEmpty()) { "unverified entry must say what is still open" }
            }
        }
        when (kind) {
            PodcastMediaKind.AUDIO -> {
                require(audioUrl != null && audioUrl.startsWith("https://")) { "audio entry needs an https audioUrl" }
                require(verification == PodcastVerification.VERIFIED || verification == PodcastVerification.RSS_STREAM) {
                    "only verified or rss-feed entries may stream"
                }
            }
            PodcastMediaKind.VIDEO_FILE, PodcastMediaKind.PAGE -> {
                require(audioUrl == null) { "only audio entries carry audioUrl" }
                require(videoUrl == null || (kind == PodcastMediaKind.VIDEO_FILE && verification == PodcastVerification.VERIFIED &&
                    videoUrl.startsWith("https://upload.wikimedia.org/"))) { "videoUrl only on a verified Commons video" }
            }
        }
        when (transcript) {
            PodcastTranscriptStatus.PUBLISHED -> require(
                transcriptUrl != null && transcriptUrl.startsWith("https://") && transcriptMime != null &&
                    transcriptMime.substringBefore(';').lowercase() in SUPPORTED_TRANSCRIPT_MIME
            ) { "published transcript needs an https transcriptUrl and a supported mime type" }
            PodcastTranscriptStatus.ASR_POSSIBLE ->
                require(audioUrl != null && transcriptUrl == null) { "ASR needs a stream and no published transcript" }
            PodcastTranscriptStatus.NONE ->
                require(transcriptUrl == null) { "transcriptUrl set although status is keins" }
        }
        return PodcastCatalogueEntry(
            id = id, showId = showId, title = title,
            publisher = o.optNonBlank("publisher") ?: error("publisher missing"),
            language = language, durationSec = duration,
            audioBytes = if (o.isNull("audioBytes")) null else o.optLong("audioBytes", 0L).takeIf { it > 0 },
            licenseName = licenseName, licenseUrl = licenseUrl, attributionDe = attribution,
            verification = verification, verificationNoteDe = note, verifiedOn = o.optNonBlank("verifiedOn"),
            mediaKind = kind, audioUrl = audioUrl, pageUrl = pageUrl,
            publishedOn = o.optNonBlank("publishedOn"), topicDe = o.optNonBlank("topicDe"),
            transcript = transcript, transcriptUrl = transcriptUrl, transcriptMimeType = transcriptMime,
            levelNoteDe = level, warningDe = o.optNonBlank("warningDe"), videoUrl = videoUrl
        )
    }
}
