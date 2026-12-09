package com.example.youtube

import com.example.audio.PublishedTranscript
import com.example.audio.PublishedTranscriptCue
import org.json.JSONObject

/** Where a caption track came from. Never mixed up in the UI: uploader captions are not machine captions. */
enum class YouTubeCaptionKind(val labelDe: String, val provenance: String, val noticeDe: String) {
    MANUAL(
        "Untertitel des Kanals", "YOUTUBE_UPLOADER_CAPTIONS",
        "Vom Kanal hochgeladene Untertitel; nicht von der App geprüft."
    ),
    AUTO(
        "automatische YouTube-Untertitel", "YOUTUBE_AUTO_CAPTIONS",
        "Von YouTube automatisch erzeugt und ungeprüft: Fehler bei Namen, Zahlen und Fachwörtern sind möglich."
    )
}

data class YouTubeTranscript(val videoId: String, val kind: YouTubeCaptionKind, val cues: List<PublishedTranscriptCue>) {
    fun toPublished(): PublishedTranscript = PublishedTranscript(
        sourceUrl = YouTubeEmbed.watchUrl(videoId), cues = cues, provenance = kind.provenance, noticeDe = kind.noticeDe
    )
}

/** Outcome of a caption lookup. Unavailable never carries text; the UI must not claim a transcript exists. */
sealed interface YouTubeCaptionResult {
    data class Available(val transcript: YouTubeTranscript) : YouTubeCaptionResult
    data class Unavailable(val reasonDe: String) : YouTubeCaptionResult
}

/**
 * Caption formats of the public `api/timedtext` endpoint (`fmt=json3`) and its track list. Parsing only; see
 * [com.example.data.resource.YouTubeCaptionRepository] for the fetch and docs/instinct for how fragile the endpoint is.
 */
object YouTubeCaptionParser {
    data class TrackInfo(val langCode: String, val kind: YouTubeCaptionKind)

    /** json3 -> cues. Throws IllegalArgumentException when nothing readable is in it. */
    fun parseJson3(raw: String): List<PublishedTranscriptCue> {
        require(raw.length <= 3_000_000) { "caption response too large" }
        val events = JSONObject(raw).optJSONArray("events") ?: throw IllegalArgumentException("no events")
        val cues = ArrayList<PublishedTranscriptCue>()
        for (i in 0 until events.length()) {
            val e = events.optJSONObject(i) ?: continue
            val segs = e.optJSONArray("segs") ?: continue
            val text = buildString { for (j in 0 until segs.length()) append(segs.optJSONObject(j)?.optString("utf8").orEmpty()) }
                .replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
            if (text.isEmpty()) continue
            val start = e.optLong("tStartMs", -1L)
            if (start < 0) continue
            val dur = e.optLong("dDurationMs", 0L)
            cues += PublishedTranscriptCue(text, start, start + dur.coerceAtLeast(1L))
        }
        require(cues.isNotEmpty() && cues.sumOf { it.text.length } >= 20) { "no usable captions" }
        return cues.sortedBy { it.startMs }
    }

    /** `<track lang_code="de" kind="asr" .../>` entries of `timedtext?type=list`. */
    fun parseTrackList(xml: String): List<TrackInfo> =
        Regex("<track\\s[^>]*>").findAll(xml).mapNotNull { m ->
            val t = m.value
            val lang = Regex("lang_code=\"([^\"]+)\"").find(t)?.groupValues?.get(1) ?: return@mapNotNull null
            val asr = Regex("kind=\"asr\"").containsMatchIn(t)
            TrackInfo(lang, if (asr) YouTubeCaptionKind.AUTO else YouTubeCaptionKind.MANUAL)
        }.toList()

    /** German track to use: uploader captions win over automatic ones; null when there is no German track. */
    fun pickGerman(tracks: List<TrackInfo>): TrackInfo? {
        val de = tracks.filter { it.langCode == "de" || it.langCode.startsWith("de-") }
        return de.firstOrNull { it.kind == YouTubeCaptionKind.MANUAL } ?: de.firstOrNull()
    }

    fun timedTextUrl(videoId: String, kind: YouTubeCaptionKind): String {
        require(YouTubeEmbed.isValidId(videoId))
        val asr = if (kind == YouTubeCaptionKind.AUTO) "&kind=asr" else ""
        return "https://www.youtube.com/api/timedtext?v=$videoId&lang=de&fmt=json3$asr"
    }

    fun listUrl(videoId: String): String {
        require(YouTubeEmbed.isValidId(videoId))
        return "https://www.youtube.com/api/timedtext?type=list&v=$videoId"
    }

    /** Index of the cue playing at [positionMs], or -1 before the first cue. */
    fun activeIndex(cues: List<PublishedTranscriptCue>, positionMs: Long): Int {
        var lo = 0; var hi = cues.size - 1; var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if ((cues[mid].startMs ?: 0L) <= positionMs) { ans = mid; lo = mid + 1 } else hi = mid - 1
        }
        return ans
    }
}
