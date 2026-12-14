package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.HybridC1AudioController
import com.example.audio.PodcastClipCutter
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PodcastLocalAsrRepository
import com.example.audio.PublishedTranscriptCue
import com.example.audio.rememberHybridC1AudioController
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Result of looking for clips of one episode. */
internal sealed interface PodcastClipsState {
    data object Loading : PodcastClipsState
    /** No on-device transcript exists for this episode (yet). */
    data object NoTranscript : PodcastClipsState
    /** A transcript exists but nothing in it is long/steady enough to cut. */
    data object NoClips : PodcastClipsState
    data class Ready(val clips: List<PodcastClipCutter.Clip>, val noticeDe: String) : PodcastClipsState
}

internal fun clipTimeDe(ms: Long): String {
    val s = (ms / 1000).toInt()
    return "%d:%02d".format(s / 60, s % 60)
}

internal fun clipSuitabilityDe(score: Int): String = when {
    score >= 75 -> "Eignung hoch"
    score >= 50 -> "Eignung mittel"
    else -> "Eignung niedrig"
}

/**
 * "Hörclips aus dieser Folge" (9 Dec 2026): 45 to 120 s clips cut from the on-device Whisper transcript at pauses and sentence ends.
 * Listen first; the transcript text is revealed only on tap after a clip was started, always with the transcript's own
 * label (KI-generiert, lokal). Nothing is stored here: clips are recomputed from the transcript cache. Questions are not offered:
 * machine transcripts never feed question generation (recognition errors must not become answers).
 *
 * Test seams: [cues] replaces the cache lookup, [ranks] the frequency list, [onPlay] the real stream.
 */
@Composable
internal fun PodcastClipsSection(
    episode: PodcastEpisodeItem,
    modifier: Modifier = Modifier,
    cues: List<PublishedTranscriptCue>? = null,
    ranks: Map<String, Int>? = null,
    onPlay: ((PodcastClipCutter.Clip) -> Unit)? = null,
    questionGenerate: (suspend (String) -> String)? = null,
    questionHasKey: suspend () -> Boolean = { withContext(Dispatchers.IO) { com.example.ai.GeminiApiKeyStore.hasApiKey() } },
    questionCacheDir: java.io.File? = null
) {
    val context = LocalContext.current
    val rankMap = ranks ?: rememberFrequencyRanks()
    val state by produceState<PodcastClipsState>(PodcastClipsState.Loading, episode.audioUrl, cues, rankMap) {
        value = withContext(Dispatchers.Default) {
            val transcript = if (cues != null) cues to PodcastLocalAsrRepository.NOTICE_DE
            else PodcastLocalAsrRepository(context).cached(episode)?.let { it.cues to it.noticeDe }
            if (transcript == null) PodcastClipsState.NoTranscript
            else {
                val clips = PodcastClipCutter.cut(transcript.first, { rankMap[it] ?: Int.MAX_VALUE })
                if (clips.isEmpty()) PodcastClipsState.NoClips else PodcastClipsState.Ready(clips, transcript.second)
            }
        }
    }
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SbeColors.Surface1)
            .border(1.dp, SbeColors.Hairline, shape)
            .padding(16.dp)
            .testTag("podcast_clips"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ClipText("Hörclips aus dieser Folge", 20.sp, SbeColors.TextPrimary, "podcast_clips_title")
        when (val s = state) {
            PodcastClipsState.Loading -> ClipText("Clips werden gesucht …", 14.sp, SbeColors.TextSecondary, "podcast_clips_loading")
            PodcastClipsState.NoTranscript -> ClipText(
                "Transkript zuerst erstellen. Hörclips entstehen aus dem Transkript, das dein Gerät selbst erzeugt hat.",
                14.sp, SbeColors.TextSecondary, "podcast_clips_empty"
            )
            PodcastClipsState.NoClips -> ClipText(
                "Aus diesem Transkript lassen sich keine passenden Clips schneiden (zu kurz oder zu viele Pausen).",
                14.sp, SbeColors.TextSecondary, "podcast_clips_none"
            )
            is PodcastClipsState.Ready -> ClipList(episode, s, onPlay, questionGenerate, questionHasKey, questionCacheDir)
        }
    }
}

@Composable
private fun ClipList(
    episode: PodcastEpisodeItem,
    ready: PodcastClipsState.Ready,
    onPlay: ((PodcastClipCutter.Clip) -> Unit)?,
    questionGenerate: (suspend (String) -> String)?,
    questionHasKey: suspend () -> Boolean,
    questionCacheDir: java.io.File?
) {
    ClipText(
        "Erst hören, dann lesen. Die Eignung ist ein automatisches Maß aus Tempo, Satzlänge und seltenen Wörtern, keine Niveauangabe.",
        13.sp, SbeColors.TextSecondary, "podcast_clips_note"
    )
    // The real controller is only created when no test seam replaces playback.
    val audio: HybridC1AudioController? = if (onPlay == null) rememberHybridC1AudioController() else null
    var playing by remember { mutableStateOf(-1) }
    val heard = remember(episode.audioUrl) { mutableStateListOf<Int>() }
    val shown = remember(episode.audioUrl) { mutableStateListOf<Int>() }
    DisposableEffect(Unit) { onDispose { audio?.stop() } }
    // Stop at the end of the clip: the stream plays the whole episode otherwise.
    val position = audio?.positionMs ?: 0
    LaunchedEffect(position, playing) {
        val clip = ready.clips.firstOrNull { it.index == playing } ?: return@LaunchedEffect
        if (audio != null && audio.isPlaying && position >= clip.endMs) { audio.pause(); playing = -1 }
    }
    ready.clips.forEach { clip ->
        val i = clip.index
        val shape = RoundedCornerShape(12.dp)
        Column(
            Modifier.fillMaxWidth().clip(shape).border(1.dp, SbeColors.Hairline, shape).padding(12.dp).testTag("podcast_clip_$i"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ClipText("Clip $i · ${clipTimeDe(clip.startMs)} bis ${clipTimeDe(clip.endMs)} · ${clip.durationMs / 1000} s", 15.sp, SbeColors.TextPrimary, "podcast_clip_${i}_title")
            ClipText(
                "${clipSuitabilityDe(clip.score)} · ${clip.wordsPerMinute} Wörter/Min. · ${"%.0f".format(clip.avgSentenceWords)} Wörter/Satz",
                13.sp, SbeColors.TextSecondary, "podcast_clip_${i}_meta"
            )
            AppButton(
                text = if (i in heard) "Clip nochmal hören" else "Clip hören",
                onClick = {
                    heard.takeIf { i !in it }?.add(i)
                    playing = i
                    if (onPlay != null) onPlay(clip) else audio?.playPodcastFrom(episode, clip.startMs.toInt())
                },
                style = AppButtonStyle.Secondary,
                tag = "podcast_clip_${i}_play"
            )
            if (i in heard) {
                if (i in shown) {
                    ClipText(clip.text, 15.sp, SbeColors.TextPrimary, "podcast_clip_${i}_text")
                    ClipText(ready.noticeDe, 12.sp, SbeColors.TextSecondary, "podcast_clip_${i}_notice")
                } else {
                    AppButton(text = "Transkript zeigen", onClick = { shown.add(i) }, style = AppButtonStyle.Tertiary, tag = "podcast_clip_${i}_reveal")
                }
                // 14 Dec 2026: optional questions from this clip's own transcript, off by default (Feature.CLIP_QUESTIONS).
                if (com.example.FeatureFlags.isEnabled(com.example.Feature.CLIP_QUESTIONS)) {
                    ClipQuestionsBlock(episode.audioUrl, clip, generate = questionGenerate, hasKey = questionHasKey, cacheDir = questionCacheDir)
                }
            }
        }
    }
}

@Composable
private fun ClipText(text: String, size: androidx.compose.ui.unit.TextUnit, color: androidx.compose.ui.graphics.Color, tag: String) {
    Text(
        text,
        style = DaylightLabel.copy(fontSize = size, lineHeight = (size.value * 1.4f).sp, letterSpacing = 0.sp),
        color = color,
        modifier = Modifier.testTag(tag)
    )
}
