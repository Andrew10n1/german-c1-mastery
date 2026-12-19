package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.PodcastClipCutter
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PodcastLocalAsrRepository
import com.example.audio.PodcastOfflineStore
import com.example.audio.PublishedTranscriptCue
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.SonareRooms
import com.example.ui.ds.daylightReading
import com.example.ui.ds.daylightSerif
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
    return String.format(Locale.GERMANY, "%d:%02d", s / 60, s % 60)
}

internal fun clipSuitabilityDe(score: Int): String = when {
    score >= 75 -> "Eignung hoch"
    score >= 50 -> "Eignung mittel"
    else -> "Eignung niedrig"
}

/**
 * "Hörclips aus dieser Folge" (9 Dec 2026): 45 to 120 s clips cut from the on-device Whisper transcript at pauses and sentence ends.
 * Listen first. Only a completed bounded playback reveals the option to read the machine transcript.
 * Nothing is stored here: clips are recomputed from the transcript cache. Production questions stay closed.
 * [cues], [ranks] and [audioPort] are injection points for local tests.
 */
@Composable
internal fun PodcastClipsSection(
    episode: PodcastEpisodeItem,
    modifier: Modifier = Modifier,
    cues: List<PublishedTranscriptCue>? = null,
    ranks: Map<String, Int>? = null,
    audioPort: FastDictationAudio? = null,
    episodePlaying: Boolean = false,
    onStartClip: () -> Unit = {},
    transcriptRefresh: Boolean = false,
    questionGenerate: (suspend (String) -> String)? = null,
    questionHasKey: suspend () -> Boolean = { false },
    questionCacheDir: java.io.File? = null
) {
    val context = LocalContext.current
    val rankMap = ranks ?: rememberFrequencyRanks()
    val state by produceState<PodcastClipsState>(PodcastClipsState.Loading, episode.audioUrl, cues, rankMap, transcriptRefresh) {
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
    Column(modifier.fillMaxWidth().padding(vertical = 12.dp).testTag("podcast_clips"),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(.15f).height(2.dp).background(SonareRooms.Hoeren.ink))
        Text("Hörclips aus dieser Folge", style = daylightSerif(32.sp, lineHeightEm = 1.08f), color = SbeColors.TextPrimary,
            modifier = Modifier.semantics { heading() }.testTag("podcast_clips_title"))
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
            is PodcastClipsState.Ready -> androidx.compose.runtime.key(episode.audioUrl, s.clips) {
                ClipList(episode, s, audioPort, episodePlaying, onStartClip, questionGenerate, questionHasKey, questionCacheDir)
            }
        }
    }
}

private enum class PodcastClipPhase { Idle, Loading, Seeking, Playing }

@Composable
private fun ClipList(
    episode: PodcastEpisodeItem,
    ready: PodcastClipsState.Ready,
    audioPort: FastDictationAudio?,
    episodePlaying: Boolean,
    onStartClip: () -> Unit,
    questionGenerate: (suspend (String) -> String)?,
    questionHasKey: suspend () -> Boolean,
    questionCacheDir: java.io.File?
) {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val audio = remember(episode.audioUrl, audioPort) { audioPort ?: PodcastClipAudio(context) }
    val heard = remember { mutableStateListOf<Int>() }
    val shown = remember { mutableStateListOf<Int>() }
    var requested by remember { mutableStateOf<PodcastClipCutter.Clip?>(null) }
    var phase by remember { mutableStateOf(PodcastClipPhase.Idle) }
    var generation by remember { mutableStateOf(0L) }
    var issue by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var receipt by remember { mutableStateOf<TempoCueReceipt?>(null) }
    var elapsedSeconds by remember { mutableStateOf(0L) }
    val notComplete = "Der Clip wurde nicht vollständig abgespielt. Versuch es erneut."
    fun end(problem: String? = null) {
        issue = requested?.index?.let { i -> problem?.let { i to it } }
        generation++
        requested = null
        phase = PodcastClipPhase.Idle
        receipt = null
        audio.stopCue()
        audio.release()
    }
    DisposableEffect(audio, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                if (requested != null) end(notComplete)
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); end() }
    }
    LaunchedEffect(episodePlaying) { if (episodePlaying && requested != null) end() }

    LaunchedEffect(requested, generation) {
        val clip = requested ?: return@LaunchedEffect
        val ticket = generation
        val source = if (audioPort == null) withContext(Dispatchers.IO) {
            PodcastOfflineStore(context).fileFor(episode.audioUrl)?.absolutePath ?: episode.audioUrl
        } else episode.audioUrl
        if (ticket != generation) return@LaunchedEffect
        audio.prepare(source, ready = {
            if (generation == ticket && phase == PodcastClipPhase.Loading) {
                phase = PodcastClipPhase.Seeking
                audio.playCue(clip.startMs, clip.endMs, 1f) { started ->
                    if (generation == ticket && phase == PodcastClipPhase.Seeking) {
                        val first = audio.sample()
                        if (!started || first.positionMs !in (clip.startMs - 260).coerceAtLeast(0)..(clip.startMs + 420)) end(notComplete)
                        else {
                            receipt = TempoCueReceipt(clip.startMs, clip.endMs).also { it.sample(first.positionMs, first.playing) }
                            phase = PodcastClipPhase.Playing
                        }
                    }
                }
            }
        }, error = { if (generation == ticket) end("Der Clip lässt sich gerade nicht abspielen. Versuch es erneut.") })
    }
    LaunchedEffect(phase, generation) {
        val clip = requested ?: return@LaunchedEffect
        val ticket = generation
        when (phase) {
            PodcastClipPhase.Loading, PodcastClipPhase.Seeking -> {
                val waiting = phase
                delay(if (waiting == PodcastClipPhase.Loading) 15_000L else 7_500L)
                if (generation == ticket && phase == waiting) end(notComplete)
            }
            PodcastClipPhase.Playing -> {
                var ticks = 0L
                var stalled = 0
                var boundaryWaits = 0
                var last = clip.startMs
                while (generation == ticket && phase == PodcastClipPhase.Playing) {
                    delay(60)
                    if (generation != ticket || phase != PodcastClipPhase.Playing) break
                    val sample = audio.sample()
                    val eof = sample.naturalEndMs?.takeIf { it in clip.endMs..(clip.endMs + 140) }
                    val cursor = eof ?: sample.positionMs
                    val reached = if (cursor >= clip.endMs && !sample.playing && eof == null) false
                        else receipt?.sample(cursor, sample.playing || eof != null) == true
                    if (reached) {
                        if (clip.index !in heard) heard.add(clip.index)
                        end()
                    } else if (cursor >= clip.endMs && !sample.playing && eof == null && boundaryWaits++ < 4) {
                        // MediaPlayer can deliver the natural completion callback after its final position.
                        // Wait briefly for that exact callback, without treating a paused sample as proof.
                    } else if (cursor >= clip.endMs || ++ticks > clip.durationMs / 40 + 150) {
                        end(notComplete)
                    } else {
                        if (cursor > last) { last = cursor; stalled = 0 } else stalled++
                        if (stalled >= 125) end(notComplete)
                        elapsedSeconds = ((cursor - clip.startMs).coerceIn(0L, clip.durationMs) / 1000L)
                    }
                }
            }
            PodcastClipPhase.Idle -> Unit
        }
    }

    ClipText("Erst hören, dann lesen. Die Eignung schätzt Tempo, Satzlänge und seltene Wörter, nicht dein Sprachniveau.",
        13.sp, SbeColors.TextSecondary, "podcast_clips_note")
    ready.clips.forEach { clip ->
        val i = clip.index
        val active = requested?.index == i
        val problem = issue?.takeIf { it.first == i }?.second
        val shape = RoundedCornerShape(16.dp)
        Column(
            Modifier.fillMaxWidth().clip(shape)
                .background(Brush.verticalGradient(listOf(SbeColors.Surface2, SbeColors.Surface1)))
                .border(1.dp, if (active) SonareRooms.Hoeren.ink else SbeColors.Hairline, shape)
                .padding(14.dp).testTag("podcast_clip_$i"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Clip $i · ${clipTimeDe(clip.durationMs)}", style = daylightSerif(25.sp, lineHeightEm = 1.12f),
                color = SbeColors.TextPrimary, modifier = Modifier.semantics { heading() }.testTag("podcast_clip_${i}_title"))
            ClipText("Aus der Folge: ${clipTimeDe(clip.startMs)} bis ${clipTimeDe(clip.endMs)}", 14.sp,
                SbeColors.TextSecondary, "podcast_clip_${i}_source_range")
            ClipText("${clipSuitabilityDe(clip.score)} · ${clip.wordsPerMinute} Wörter/Min. · ${String.format(Locale.GERMANY, "%.0f", clip.avgSentenceWords)} Wörter/Satz",
                13.sp, SbeColors.TextSecondary, "podcast_clip_${i}_meta")
            AppButton(
                text = when {
                    active -> "Clip stoppen"
                    problem != null -> "Erneut hören"
                    i in heard -> "Clip nochmal hören"
                    else -> "Clip hören"
                },
                onClick = {
                    end()
                    if (!active && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        onStartClip()
                        elapsedSeconds = 0
                        requested = clip
                        phase = PodcastClipPhase.Loading
                    }
                },
                style = AppButtonStyle.Secondary,
                tag = "podcast_clip_${i}_play"
            )
            if (active) {
                val status = when (phase) {
                    PodcastClipPhase.Loading -> "Audio lädt …"
                    PodcastClipPhase.Seeking -> "Clipanfang wird gesucht …"
                    PodcastClipPhase.Playing -> "${clipTimeDe(elapsedSeconds * 1000)} / ${clipTimeDe(clip.durationMs)}"
                    PodcastClipPhase.Idle -> ""
                }
                Text(status, style = DaylightLabel, color = SbeColors.TextPrimary,
                    modifier = Modifier.then(if (phase == PodcastClipPhase.Playing) Modifier else Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                        .testTag("podcast_clip_${i}_status"))
            }
            problem?.let { message ->
                Text(message, style = DaylightLabel, color = SbeColors.TextPrimary,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("podcast_clip_${i}_error"))
            }
            if (i in heard) {
                val visible = i in shown
                AppButton(text = if (visible) "Transkript ausblenden" else "Transkript zeigen",
                    onClick = { if (visible) shown.remove(i) else shown.add(i) },
                    style = AppButtonStyle.Tertiary, tag = "podcast_clip_${i}_reveal")
                if (visible) {
                    ClipText(ready.noticeDe, 12.sp, SbeColors.TextSecondary, "podcast_clip_${i}_notice")
                    Text(clip.text, style = daylightReading(20.sp, 1.43f), color = SbeColors.TextPrimary,
                        modifier = Modifier.testTag("podcast_clip_${i}_text"))
                }
                // Only a test supplies a generator; machine captions never feed production questions.
                if (questionGenerate != null && com.example.FeatureFlags.isEnabled(com.example.Feature.CLIP_QUESTIONS)) {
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
        style = DaylightLabel.copy(fontSize = size, lineHeight = (size.value * 1.4f).sp, letterSpacing = 0.sp, fontWeight = FontWeight.Normal),
        color = color,
        modifier = Modifier.testTag(tag)
    )
}
