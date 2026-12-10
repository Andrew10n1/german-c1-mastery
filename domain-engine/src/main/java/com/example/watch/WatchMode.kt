package com.example.watch

import com.example.audio.PublishedTranscriptCue
import java.security.MessageDigest

/**
 * Watch mode and sentence mining (10 Dec 2026, item 6 of the 20/10 list). Pure Kotlin, no Android imports.
 *
 * Dependency note: the transcript pipeline is owned by the merge lane. Watch mode reads transcripts only through
 * [TranscriptStore]; until the pipeline's store exists, the video player passes the cues it already holds
 * (curated VTT) through [InMemoryTranscriptStore]. Nothing here fetches or generates transcript text.
 */

/** Where a transcript came from. Captions are preferred; ASR is the fallback and is always labelled. */
enum class TranscriptOrigin(val id: String, val labelDe: String) {
    PUBLISHER_CAPTIONS("captions", "Untertitel"),
    ASR("asr", "Automatische Erkennung");

    companion object {
        fun fromId(id: String?): TranscriptOrigin = entries.firstOrNull { it.id == id } ?: PUBLISHER_CAPTIONS
    }
}

data class WatchTranscript(val mediaKey: String, val cues: List<PublishedTranscriptCue>, val origin: TranscriptOrigin)

/** Interface to the merge lane's transcript pipeline. Returns null when no transcript exists (yet). */
interface TranscriptStore {
    suspend fun transcriptFor(mediaKey: String): WatchTranscript?
}

class InMemoryTranscriptStore(private val items: Map<String, WatchTranscript> = emptyMap()) : TranscriptStore {
    override suspend fun transcriptFor(mediaKey: String): WatchTranscript? = items[mediaKey]
}

/** One mined sentence. [audioClipPath] is a cut audio file; null means only the time range into [mediaUrl] is known. */
data class SentenceCard(
    val id: String,
    val sentence: String,
    val translation: String?,
    val mediaUrl: String,
    val mediaTitle: String,
    val clipStartMs: Long,
    val clipEndMs: Long,
    val audioClipPath: String?,
    val origin: TranscriptOrigin,
    val createdAtMs: Long,
) {
    val durationMs: Long get() = clipEndMs - clipStartMs
    /** Label that must stay on anything generated from this card. */
    val provenanceDe: String get() = "Aus: $mediaTitle · ${origin.labelDe}" + if (translation != null) " · Übersetzung maschinell" else ""
}

object SentenceMining {
    /** Audio around the sentence so the clip does not start or end mid-syllable. */
    const val PAD_BEFORE_MS = 250L
    const val PAD_AFTER_MS = 350L
    const val MAX_CLIP_MS = 30_000L

    /** Clip window for the cue at [cueIndex] among timed cues. Null for untimed or unusable cues. */
    fun clipWindow(cues: List<PublishedTranscriptCue>, cueIndex: Int, durationMs: Long = 0L): LongRange? {
        val cue = cues.getOrNull(cueIndex) ?: return null
        val start = cue.startMs?.takeIf { it >= 0 } ?: return null
        val end = cue.endMs?.takeIf { it > start }
            ?: (cueIndex + 1 until cues.size).firstNotNullOfOrNull { j -> cues[j].startMs?.takeIf { it > start } }
            ?: durationMs.takeIf { it > start }
            ?: return null
        val from = (start - PAD_BEFORE_MS).coerceAtLeast(0L)
        var to = end + PAD_AFTER_MS
        if (durationMs > 0) to = to.coerceAtMost(durationMs)
        if (to - from > MAX_CLIP_MS) to = from + MAX_CLIP_MS
        return if (to > from) from..to else null
    }

    /** Index of the cue playing at [positionMs] (own start/end, falling back to the next start). -1 if none. */
    fun cueIndexAt(cues: List<PublishedTranscriptCue>, positionMs: Long): Int {
        var found = -1
        for (i in cues.indices) {
            val s = cues[i].startMs ?: continue
            if (s <= positionMs) found = i else break
        }
        if (found < 0) return -1
        val end = cues[found].endMs
            ?: (found + 1 until cues.size).firstNotNullOfOrNull { j -> cues[j].startMs?.takeIf { it > (cues[found].startMs ?: 0) } }
            ?: return found
        return if (positionMs < end + 1_500L) found else -1
    }

    /** Stable id: saving the same sentence of the same media twice yields the same card (dedupe by overwrite). */
    fun cardId(mediaUrl: String, startMs: Long, sentence: String): String {
        val raw = "$mediaUrl|$startMs|${sentence.trim().lowercase()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.take(10).joinToString("") { "%02x".format(it) }
    }

    fun buildCard(
        cues: List<PublishedTranscriptCue>,
        cueIndex: Int,
        mediaUrl: String,
        mediaTitle: String,
        translation: String?,
        origin: TranscriptOrigin,
        durationMs: Long = 0L,
        nowMs: Long = System.currentTimeMillis(),
    ): SentenceCard? {
        val cue = cues.getOrNull(cueIndex) ?: return null
        val text = cue.text.replace(Regex("\\s+"), " ").trim()
        if (text.isEmpty() || mediaUrl.isBlank()) return null
        val window = clipWindow(cues, cueIndex, durationMs) ?: return null
        return SentenceCard(
            id = cardId(mediaUrl, cue.startMs ?: window.first, text),
            sentence = text,
            translation = translation?.trim()?.takeIf { it.isNotEmpty() },
            mediaUrl = mediaUrl,
            mediaTitle = mediaTitle.ifBlank { "Video" },
            clipStartMs = window.first,
            clipEndMs = window.last,
            audioClipPath = null,
            origin = origin,
            createdAtMs = nowMs,
        )
    }
}
