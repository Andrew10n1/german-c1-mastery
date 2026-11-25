package com.example.data.resource

import android.content.Context
import com.example.domain.engine.VideoTranscriptIngestion
import org.json.JSONObject

/**
 * Loads the curated video-transcript bank (assets/c1_video_transcripts.json).
 * Entries are attached to live feed resources by URL; the caption tracks were
 * fetched and reviewed at curation time, so nothing is fetched from the video
 * platform at runtime.
 */
object VideoTranscriptRepository {
    private const val ASSET_NAME = "c1_video_transcripts.json"

    @Volatile private var cached: List<VideoTranscriptIngestion.CuratedVideoEntry>? = null

    fun load(context: Context): List<VideoTranscriptIngestion.CuratedVideoEntry> =
        cached ?: synchronized(this) {
            cached ?: run {
                val json = JSONObject(
                    context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
                )
                val videos = json.getJSONArray("videos")
                val entries = (0 until videos.length())
                    .map { VideoTranscriptIngestion.CuratedVideoEntry.fromJson(videos.getJSONObject(it)) }
                cached = entries
                entries
            }
        }

    /** Outcome for a feed resource; VIDEO items only. Never guesses an entry. */
    fun outcomeFor(
        context: Context,
        resource: GermanLearningResource
    ): VideoTranscriptIngestion.StudyOutcome {
        val entry = VideoTranscriptIngestion.matchEntry(load(context), resource.url)
            ?: return VideoTranscriptIngestion.StudyOutcome.NotServed(
                "Dieses Video hat noch keinen kuratierten Transkript-Eintrag.",
                VideoTranscriptIngestion.ReviewState.METADATA_ONLY
            )
        return VideoTranscriptIngestion.serveForStudy(entry)
    }
}
