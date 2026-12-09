package com.example.data.resource

import android.content.Context
import com.example.youtube.YouTubeCaptionParser
import com.example.youtube.YouTubeCaptionResult
import com.example.youtube.YouTubeChannelSource
import com.example.youtube.YouTubeEmbed
import com.example.youtube.YouTubeFeedParser
import com.example.youtube.YouTubeTranscript
import com.example.youtube.YouTubeVideoItem
import kotlinx.coroutines.CancellationException
import java.io.File

/** Channel list result. [stale] = the network failed and the last cached feed is shown. A failure with no cache is [Failed], never an invented list. */
sealed interface YouTubeFeedResult {
    data class Loaded(val videos: List<YouTubeVideoItem>, val stale: Boolean) : YouTubeFeedResult
    data class Failed(val reasonDe: String) : YouTubeFeedResult
}

/**
 * Reads the official channel Atom feed (no key, no scraping). The raw XML is cached under filesDir/youtube, so the list also
 * opens offline once it was loaded. Shorts are removed unless [includeShorts].
 */
object YouTubeChannelRepository {
    private const val FRESH_MS = 30 * 60_000L

    private fun cacheFile(context: Context, channel: YouTubeChannelSource) =
        File(File(context.filesDir, "youtube"), "${channel.channelId}.xml")

    suspend fun load(context: Context, channel: YouTubeChannelSource, includeShorts: Boolean = false, force: Boolean = false): YouTubeFeedResult {
        val file = cacheFile(context, channel)
        val cached = runCatching { if (file.isFile) file.readText() else null }.getOrNull()
        if (!force && cached != null && System.currentTimeMillis() - file.lastModified() < FRESH_MS) {
            parsed(context, cached, channel, includeShorts, stale = false)?.let { return it }
        }
        return try {
            val xml = PublicLearningSourceFetch.text(channel.feedUrl, maxBytes = 600_000)
            android.util.Log.i("SonareYTFeed", "feed ${channel.id} chars=${xml.length}")
            val result = parsed(context, xml, channel, includeShorts, stale = false)
                ?: return fallback(context, cached, channel, includeShorts, "Der Kanal hat in dieser Antwort keine Videos geliefert.")
            runCatching { file.parentFile?.mkdirs(); file.writeText(xml) }
            result
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            android.util.Log.i("SonareYTFeed", "feed ${channel.id} failed: ${e.javaClass.simpleName}: ${e.message}")
            fallback(context, cached, channel, includeShorts, "Die Videoliste von YouTube lässt sich gerade nicht laden.")
        }
    }

    private fun parsed(context: Context, xml: String, channel: YouTubeChannelSource, includeShorts: Boolean, stale: Boolean): YouTubeFeedResult.Loaded? {
        val all = YouTubeFeedParser.parse(xml, channel.channelId)
        // Videos that already failed to embed (owner decision 9 Dec 2026: in-app playback
        // only) never get a card again; see YouTubeEmbedBlocklist.
        val shown = (if (includeShorts) all else all.filter { !it.isShort })
            .filterNot { com.example.youtube.YouTubeEmbedBlocklist.isBlocked(context, it.videoId) }
        return if (shown.isEmpty()) null else YouTubeFeedResult.Loaded(shown, stale)
    }

    private fun fallback(context: Context, cached: String?, channel: YouTubeChannelSource, includeShorts: Boolean, reasonDe: String): YouTubeFeedResult =
        cached?.let { parsed(context, it, channel, includeShorts, stale = true) } ?: YouTubeFeedResult.Failed(reasonDe)
}

/**
 * German captions through the public `api/timedtext` endpoint. On 9 Dec 2026 this endpoint answered HTTP 200 with an EMPTY body for
 * every video tried from the test sandbox (including videos that certainly have captions), so a miss is the normal case and is
 * reported as [YouTubeCaptionResult.Unavailable]; the transcript view is only shown when real, parseable captions came back.
 * Uploader captions are preferred over automatic ones and the two are labelled differently.
 */
object YouTubeCaptionRepository {
    suspend fun load(videoId: String): YouTubeCaptionResult {
        if (!YouTubeEmbed.isValidId(videoId)) return YouTubeCaptionResult.Unavailable("Ungültige Video-ID.")
        return try {
            val listBody = PublicLearningSourceFetch.text(YouTubeCaptionParser.listUrl(videoId), maxBytes = 100_000)
            android.util.Log.i("SonareYTCap", "list v=$videoId bodyChars=${listBody.length}")
            val list = YouTubeCaptionParser.parseTrackList(listBody)
            val track = YouTubeCaptionParser.pickGerman(list)
                ?: return YouTubeCaptionResult.Unavailable("YouTube liefert für dieses Video keine deutschen Untertitel, die die App abrufen darf.")
            val ttBody = PublicLearningSourceFetch.text(YouTubeCaptionParser.timedTextUrl(videoId, track.kind), maxBytes = 3_000_000)
            android.util.Log.i("SonareYTCap", "timedtext v=$videoId kind=${track.kind} bodyChars=${ttBody.length}")
            val cues = YouTubeCaptionParser.parseJson3(ttBody)
            YouTubeCaptionResult.Available(YouTubeTranscript(videoId, track.kind, cues))
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            android.util.Log.i("SonareYTCap", "caption fetch failed v=$videoId: ${e.javaClass.simpleName}: ${e.message}")
            YouTubeCaptionResult.Unavailable("Für dieses Video ist kein Transkript abrufbar.")
        }
    }

}
