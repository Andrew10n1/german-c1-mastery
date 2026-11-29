package com.example.data.resource

import android.content.Context
import android.util.Log
import com.example.domain.engine.VideoTranscriptIngestion
import org.json.JSONArray
import org.json.JSONObject

/**
 * Loads the curated video-transcript bank (assets/c1_video_transcripts.json).
 * Entries are attached to live feed resources by URL; the caption tracks were
 * fetched and reviewed at curation time, so nothing is fetched from the video
 * platform at runtime.
 *
 * D5 (29 Nov 2026): a malformed file or a single bad entry used to throw and
 * take video transcripts down with it. A bad file now falls back to an empty
 * list and bad entries are skipped (logged).
 */
object VideoTranscriptRepository {
    private const val TAG = "VideoTranscriptRepository"
    private const val ASSET_NAME = "c1_video_transcripts.json"

    @Volatile private var cached: List<VideoTranscriptIngestion.CuratedVideoEntry>? = null

    fun load(context: Context): List<VideoTranscriptIngestion.CuratedVideoEntry> =
        cached ?: synchronized(this) {
            cached ?: run {
                val parsed = runCatching {
                    val json = JSONObject(
                        context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
                    )
                    val videos = json.optJSONArray("videos") ?: JSONArray()
                    (0 until videos.length()).mapNotNull { i ->
                        val obj = videos.optJSONObject(i) ?: return@mapNotNull null
                        runCatching { VideoTranscriptIngestion.CuratedVideoEntry.fromJson(obj) }
                            .onFailure { Log.w(TAG, "Skipping video transcript entry: ${it.message}") }
                            .getOrNull()
                    }
                }.onFailure {
                    Log.w(TAG, "Video transcript bank unreadable, serving empty list: ${it.message}", it)
                }
                val entries = parsed.getOrDefault(emptyList())
                // Cache only a successful parse (even if empty): a failed load
                // retries on the next call instead of poisoning the cache.
                if (parsed.isSuccess) cached = entries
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
