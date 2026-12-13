package com.example.audio

import android.content.Context
import android.util.Log
import org.json.JSONObject

/**
 * Native-speed listening clips (13 Dec 2026): 4-minute windows of real German talk podcasts, built on a GitHub runner by
 * scripts/native_speed/build_clips.py. The audio is never copied: a clip is the publisher's own episode file plus a time
 * window. The text is a Whisper machine transcript, so it is labelled "modellgeschätzt" wherever it is shown, and only
 * its confident cues are used for dictation. Tempo (words per minute, syllables per second) is measured, not guessed.
 * A clip that is not https, has no usable cues or lacks the machine-transcript label is dropped, never shown.
 */
data class NativeSpeedCue(val text: String, val startMs: Long, val endMs: Long, val confidence: Double)

data class NativeSpeedClip(
    val id: String,
    val show: String,
    val publisher: String,
    val episodeTitle: String,
    val episodeUrl: String,
    val audioUrl: String,
    val startMs: Long,
    val endMs: Long,
    val wordsPerMinute: Int,
    val syllablesPerSecond: Double,
    val informalPerMinute: Double,
    val confidence: Double,
    val topics: List<String>,
    val cues: List<NativeSpeedCue>
)

data class NativeSpeedClips(val noticeDe: String, val clips: List<NativeSpeedClip>, val skipped: List<String>) {
    companion object { val EMPTY = NativeSpeedClips("", emptyList(), emptyList()) }
}

object NativeSpeedClipsLoader {
    private const val TAG = "NativeSpeedClips"
    const val FILE = "native_speed/clips.json"
    /** Cues below this Whisper confidence are not used for dictation (a wrong "answer" would teach the wrong word). */
    const val MIN_CUE_CONFIDENCE = 0.8
    const val MIN_CLIP_CONFIDENCE = 0.8
    const val MIN_USABLE_CUES = 4

    fun load(context: Context?): Result<NativeSpeedClips> {
        if (context == null) return Result.failure(IllegalStateException("no context"))
        return runCatching {
            parse(JSONObject(context.assets.open(FILE).bufferedReader().use { it.readText() }))
        }.onFailure { runCatching { Log.w(TAG, "$FILE unusable: ${it.message}") } }
    }

    fun parse(root: JSONObject): NativeSpeedClips {
        val notice = root.optString("noticeDe")
        val skipped = mutableListOf<String>()
        val clips = mutableListOf<NativeSpeedClip>()
        // Honesty gate: the file must say the transcript is machine-made, or nothing from it is shown.
        if (!notice.contains("modellgeschätzt")) return NativeSpeedClips(notice, emptyList(), listOf("file: noticeDe lacks the modellgeschätzt label"))
        val arr = root.optJSONArray("clips")
        if (arr != null) for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            runCatching { parseClip(o) }
                .onSuccess { c -> if (clips.none { it.id == c.id }) clips += c else skipped += "${c.id}: duplicate id" }
                .onFailure { skipped += "${o.optString("id", "?")}: ${it.message}" }
        }
        return NativeSpeedClips(notice, clips, skipped)
    }

    private fun parseClip(o: JSONObject): NativeSpeedClip {
        val id = o.getString("id").trim()
        require(id.isNotEmpty()) { "empty id" }
        val audioUrl = o.getString("audioUrl")
        require(audioUrl.startsWith("https://")) { "audioUrl must be https" }
        val confidence = o.optDouble("confidence", 0.0)
        require(confidence >= MIN_CLIP_CONFIDENCE) { "clip confidence $confidence below $MIN_CLIP_CONFIDENCE" }
        val cuesArr = o.optJSONArray("cues") ?: error("no cues")
        val cues = (0 until cuesArr.length()).mapNotNull { i ->
            val c = cuesArr.optJSONObject(i) ?: return@mapNotNull null
            val text = c.optString("t").trim()
            val s = c.optLong("s", -1L)
            val e = c.optLong("e", -1L)
            val conf = c.optDouble("c", 0.0)
            if (text.isEmpty() || s < 0 || e <= s || conf < MIN_CUE_CONFIDENCE) null else NativeSpeedCue(text, s, e, conf)
        }
        require(cues.size >= MIN_USABLE_CUES) { "only ${cues.size} confident cues" }
        val topics = o.optJSONArray("topics")?.let { a -> (0 until a.length()).map { a.optString(it) } }.orEmpty()
        return NativeSpeedClip(
            id = id,
            show = o.optString("show"),
            publisher = o.optString("publisher"),
            episodeTitle = o.optString("episodeTitle"),
            episodeUrl = o.optString("episodeUrl"),
            audioUrl = audioUrl,
            startMs = o.getLong("startMs"),
            endMs = o.getLong("endMs"),
            wordsPerMinute = o.optInt("wpm"),
            syllablesPerSecond = o.optDouble("sps", 0.0),
            informalPerMinute = o.optDouble("informalPerMin", 0.0),
            confidence = confidence,
            topics = topics,
            cues = cues
        )
    }

    /** Fastest first (measured syllables per second); the more informal clip first on a tie. */
    fun byTempo(clips: List<NativeSpeedClip>): List<NativeSpeedClip> =
        clips.sortedWith(compareByDescending<NativeSpeedClip> { it.syllablesPerSecond }.thenByDescending { it.informalPerMinute })
}
