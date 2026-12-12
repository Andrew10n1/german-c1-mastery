package com.example.audio

import com.example.domain.engine.RealTextAttachment

/**
 * 12 Dec 2026: a live-feed episode's publisher transcript as plain text, shaped for the text pipeline
 * (vet, rank, extract into gap/dictation exercises). Only a transcript the publisher put in its RSS feed
 * qualifies: a local KI transcript (provenance AI_GENERATED) never becomes exercise text, same rule as
 * `feedsExercises()`. The publisher transcript itself is not independently checked and may be machine-made
 * by the publisher; callers must keep its notice ([PublishedTranscript.noticeDe]) with the source credit.
 */
object LiveTranscriptText {
    const val MIN_CHARS = 200

    fun attachment(episode: PodcastEpisodeItem, transcript: PublishedTranscript): RealTextAttachment? {
        if (transcript.provenance == "AI_GENERATED") return null
        if (episode.transcriptUrl == null || transcript.sourceUrl != episode.transcriptUrl) return null
        val text = transcript.cues.joinToString(" ") { it.text.trim() }.replace(Regex("\\s+"), " ").trim()
        if (text.length < MIN_CHARS) return null
        return RealTextAttachment(
            id = "live_transcript_${episode.audioUrl.hashCode().toUInt()}",
            title = episode.title,
            sourceName = episode.sourceName,
            sourceUrl = episode.sourceUrl ?: episode.transcriptUrl,
            text = text
        )
    }
}
