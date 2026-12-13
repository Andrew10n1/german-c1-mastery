package com.example.domain.engine

import com.example.audio.PodcastEpisodeItem
import com.example.audio.PublishedTranscript
import com.example.audio.PublishedTranscriptCue

/**
 * Turns the cues of a real transcript (video captions, podcast transcript) into study text for the resource pipeline
 * (12 Dec 2026). Pure. Cue text is joined with spaces, because a caption cue often ends mid-sentence; paragraphs are
 * closed at a sentence end once they pass [PARAGRAPH_CHARS], and the whole text stops at [MAX_CHARS] on a sentence end.
 * Nothing is added, corrected or paraphrased: automatic captions without punctuation simply give few usable sentences
 * and are then rejected by [ResourceVetter], instead of being "repaired".
 */
object StudyMediaText {
    const val PARAGRAPH_CHARS = 600
    const val MAX_CHARS = 6000

    private val SPACES = Regex("\\s+")
    private val CUE_NOISE = Regex("^\\[[^\\]]*]$|^\\([^)]*\\)$") // "[Musik]", "(Applaus)"

    fun fromCues(cues: List<PublishedTranscriptCue>): String {
        val paragraphs = mutableListOf<String>()
        val current = StringBuilder()
        var total = 0
        for (cue in cues) {
            val t = cue.text.replace(SPACES, " ").trim()
            if (t.isEmpty() || CUE_NOISE.matches(t)) continue
            if (current.isNotEmpty()) current.append(' ')
            current.append(t)
            val endsSentence = t.last() in ".!?…"
            if (endsSentence && current.length >= PARAGRAPH_CHARS) {
                if (total + current.length > MAX_CHARS) break
                paragraphs += current.toString(); total += current.length; current.clear()
            }
        }
        if (current.isNotEmpty() && total + current.length <= MAX_CHARS) {
            // Keep only up to the last full sentence of the trailing fragment.
            val s = current.toString()
            val cut = s.indexOfLast { it in ".!?…" }
            if (cut > 0) paragraphs += s.substring(0, cut + 1)
        }
        return paragraphs.joinToString("\n")
    }

    fun attachment(
        id: String,
        title: String,
        sourceName: String,
        sourceUrl: String,
        cues: List<PublishedTranscriptCue>,
        media: StudyMediaKind,
        noticeDe: String,
        youTubeId: String? = null,
        mediaUrl: String? = null,
        register: TextRegister? = null
    ): RealTextAttachment? {
        val text = fromCues(cues)
        if (text.isBlank()) return null
        return RealTextAttachment(
            id = id, title = title, sourceName = sourceName, sourceUrl = sourceUrl, text = text,
            media = media, youTubeId = youTubeId, mediaUrl = mediaUrl, noticeDe = noticeDe,
            register = register
        )
    }

    /**
     * A podcast episode's publisher transcript as a PODCAST study text. Same acceptance rule as the live-feeds work
     * (LiveTranscriptText): only the transcript the episode's own RSS names, never a local KI transcript (AI_GENERATED).
     * The episode audio is carried as [RealTextAttachment.mediaUrl] for in-app playback; the transcript notice travels.
     */
    fun podcastAttachment(
        episode: PodcastEpisodeItem,
        transcript: PublishedTranscript,
        register: TextRegister? = null
    ): RealTextAttachment? {
        if (transcript.provenance == "AI_GENERATED") return null
        if (episode.transcriptUrl == null || transcript.sourceUrl != episode.transcriptUrl) return null
        return attachment(
            id = "podcast:" + episode.audioUrl.hashCode().toUInt(),
            title = episode.title, sourceName = episode.sourceName,
            sourceUrl = episode.sourceUrl ?: episode.transcriptUrl,
            cues = transcript.cues, media = StudyMediaKind.PODCAST, noticeDe = transcript.noticeDe,
            mediaUrl = episode.audioUrl, register = register
        )?.copy(transcriptUrl = episode.transcriptUrl)
    }
}
