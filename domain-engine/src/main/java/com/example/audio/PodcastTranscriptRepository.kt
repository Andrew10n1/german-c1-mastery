package com.example.audio

import com.example.data.resource.PublicLearningSourceFetch
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

/** Published text, not an automatic ASR claim. Timing comes only from supplied captions. */
data class PublishedTranscriptCue(val text: String, val startMs: Long? = null, val endMs: Long? = null)
data class PublishedTranscript(val sourceUrl: String, val cues: List<PublishedTranscriptCue>,
    val provenance: String = "PUBLISHER_SUPPLIED_UNVERIFIED_TRANSCRIPT",
    val noticeDe: String = "Vom Anbieter veröffentlicht; nicht unabhängig geprüft.") {
    val text: String get() = cues.joinToString("\n") { it.text }
}

object PodcastTranscriptRepository {
    suspend fun load(episode: PodcastEpisodeItem): Result<PublishedTranscript> = try {
        val url = requireNotNull(episode.transcriptUrl) { "Für diese Folge ist kein veröffentlichtes Transkript im Feed hinterlegt. Die Episodenbeschreibung ist kein Transkript." }
        Result.success(parse(PublicLearningSourceFetch.text(url), requireNotNull(episode.transcriptMimeType), url))
    } catch (cancelled: CancellationException) { throw cancelled }
    catch (error: Exception) { Result.failure(error) }

    fun parse(raw: String, mimeType: String, sourceUrl: String): PublishedTranscript {
        require(raw.length <= 1_500_000)
        require(!raw.trimStart().startsWith("<!DOCTYPE html", true) && !raw.trimStart().startsWith("<html", true)) { "Publisher returned a web page, not a transcript" }
        val cues = when (mimeType.substringBefore(';').lowercase()) {
            "text/plain" -> raw.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.map { PublishedTranscriptCue(it) }.toList()
            "text/vtt", "application/srt", "application/x-subrip" -> parseTimed(raw)
            "application/json" -> {
                val segments = JSONObject(raw).getJSONArray("segments")
                (0 until segments.length()).map { index ->
                    val segment = segments.getJSONObject(index)
                    val start = (segment.getDouble("startTime") * 1000).toLong()
                    val end = (segment.getDouble("endTime") * 1000).toLong()
                    require(start >= 0 && end > start)
                    PublishedTranscriptCue(segment.getString("body").trim(), start, end)
                }
            }
            else -> error("Unsupported published transcript format")
        }.filter { it.text.isNotBlank() }
        require(cues.isNotEmpty() && cues.sumOf { it.text.length } >= 20) { "No usable published transcript" }
        require(cues.zipWithNext().none { (a, b) -> a.startMs != null && b.startMs != null && b.startMs < a.startMs })
        return PublishedTranscript(sourceUrl, cues)
    }
    private fun parseTimed(raw: String): List<PublishedTranscriptCue> = raw.replace("\r\n", "\n").split(Regex("\n\\s*\n")).mapNotNull { block ->
        val lines = block.lines()
        val timing = lines.indexOfFirst { "-->" in it }
        if (timing < 0) return@mapNotNull null
        val times = lines[timing].split("-->").map { it.trim().substringBefore(' ') }
        // 12 Dec 2026: one malformed or zero-length cue (seen in long publisher VTTs) skips that cue, not the whole transcript.
        if (times.size != 2) return@mapNotNull null
        val start = runCatching { timeMs(times[0]) }.getOrNull() ?: return@mapNotNull null
        val end = runCatching { timeMs(times[1]) }.getOrNull() ?: return@mapNotNull null
        if (end <= start) return@mapNotNull null
        val text = lines.drop(timing + 1).joinToString(" ")
            .replace(Regex("<[^>]*>"), "").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
        PublishedTranscriptCue(text.trim(), start, end)
    }
    private fun timeMs(raw: String): Long {
        val fields = raw.replace(',', '.').split(':')
        require(fields.size in 2..3)
        val seconds = fields.last().toDouble()
        val minutes = fields[fields.size - 2].toLong()
        val hours = fields.dropLast(2).firstOrNull()?.toLong() ?: 0
        require(seconds.isFinite() && seconds in 0.0..<60.0 && minutes in 0..59 && hours >= 0)
        return hours * 3_600_000 + minutes * 60_000 + (seconds * 1000).toLong()
    }
}
