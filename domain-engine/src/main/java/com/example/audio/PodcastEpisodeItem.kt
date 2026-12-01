package com.example.audio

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
