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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.HoerenUmgangClip
import com.example.audio.HoerenUmgangClipsLoader
import com.example.audio.HybridC1AudioController
import com.example.audio.PodcastCatalogueEntry
import com.example.audio.PodcastEpisodeItem
import com.example.audio.rememberHybridC1AudioController
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Playback advances only from a matching active decoder cursor, never from a Play tap. */
internal data class ClipPlaybackSample(
    val positionMs: Int = 0,
    val playing: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
)

internal enum class ClipCoverage { WAITING, ADVANCING, COMPLETE, INVALID }

/** One attempt from start to end. A reset, seek or large jump cannot unlock the exercises. */
internal class ClipWindowCoverage(private val startMs: Long, private val endMs: Long) {
    private var last: Long? = null
    private var terminal: ClipCoverage? = null

    fun observe(positionMs: Long): ClipCoverage {
        terminal?.let { return it }
        val previous = last
        if (previous == null) {
            if (positionMs < startMs) return ClipCoverage.WAITING // The initial seek may not have landed yet.
            if (positionMs > startMs + 1_500L) return ClipCoverage.INVALID.also { terminal = it }
            last = positionMs
            return ClipCoverage.WAITING
        }
        if (positionMs < startMs && previous <= startMs + 1_500L) {
            last = null
            return ClipCoverage.WAITING
        }
        if (positionMs < previous || positionMs > previous + 1_500L) return ClipCoverage.INVALID.also { terminal = it }
        last = positionMs
        return if (positionMs >= endMs) ClipCoverage.COMPLETE.also { terminal = it } else ClipCoverage.ADVANCING
    }
}

/**
 * Source-backed podcast excerpts with listen-first exercises. The podcast's own transcript controls
 * are separate; the public exercise pack never contains a copy of the recording or transcript.
 *
 * Tests may supply [clips], [onPlay] and independent [playback] observations. Renders nothing when the
 * episode has no curated clips.
 */
@Composable
internal fun HoerenUebungClipsSection(
    entry: PodcastCatalogueEntry,
    episode: PodcastEpisodeItem,
    modifier: Modifier = Modifier,
    clips: List<HoerenUmgangClip>? = null,
    onPlay: ((HoerenUmgangClip) -> Unit)? = null,
    playback: ClipPlaybackSample? = null,
) {
    val context = LocalContext.current
    val ready by produceState(clips, context, clips) {
        if (clips == null) {
            value = withContext(Dispatchers.IO) { HoerenUmgangClipsLoader.load(context).getOrNull()?.clips }
        }
    }
    val mine = (clips ?: ready).orEmpty().filter { it.matches(entry) && it.audioUrl == episode.audioUrl }
    if (mine.isEmpty()) return

    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SbeColors.Surface1)
            .border(1.dp, SbeColors.Hairline, shape)
            .padding(16.dp)
            .testTag("hoeren_umgang_clips"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("HÖREN · UMGANGSSPRACHE", style = DaylightLabel, color = SbeColors.AccentText)
        Text("Übungen zur Folge", style = daylightSerif(25.sp, lineHeightEm = 1.16f), color = SbeColors.TextPrimary,
            modifier = Modifier.testTag("huc_title").semantics { heading() })
        Text("Hör den Ausschnitt bis zum Ende. Dann öffnen sich die Fragen.", color = SbeColors.TextSecondary,
            modifier = Modifier.testTag("huc_note"))
        val audio: HybridC1AudioController? = if (onPlay == null) rememberHybridC1AudioController() else null
        var playingId by remember(entry.id, episode.audioUrl) { mutableStateOf<String?>(null) }
        var coverage by remember(entry.id, episode.audioUrl) { mutableStateOf<ClipWindowCoverage?>(null) }
        var activePosition by remember(entry.id, episode.audioUrl) { mutableStateOf<Long?>(null) }
        var started by remember(entry.id, episode.audioUrl) { mutableStateOf(false) }
        var failure by remember(entry.id, episode.audioUrl) { mutableStateOf<Pair<String, String>?>(null) }
        val heard = remember(entry.id, episode.audioUrl) { mutableStateListOf<String>() }
        fun stopAttempt() {
            audio?.stop()
            playingId = null
            coverage = null
            started = false
            activePosition = null
        }
        DisposableEffect(audio, episode.audioUrl) { onDispose { audio?.stop() } }
        LifecycleEventEffect(Lifecycle.Event.ON_STOP) { stopAttempt() }
        val decoder = playback ?: if (audio?.activeKey == "pod_${episode.audioUrl.hashCode()}") {
            ClipPlaybackSample(audio.positionMs, audio.isPlaying, audio.isLoading, audio.errorMessage)
        } else ClipPlaybackSample()
        LaunchedEffect(decoder, playingId, coverage) {
            val clip = mine.firstOrNull { it.id == playingId } ?: return@LaunchedEffect
            val take = coverage ?: return@LaunchedEffect
            if (decoder.error != null) {
                stopAttempt()
                failure = clip.id to decoder.error
            } else if (decoder.playing && !decoder.loading) {
                started = true
                when (take.observe(decoder.positionMs.toLong())) {
                    ClipCoverage.COMPLETE -> {
                        if (clip.id !in heard) heard += clip.id
                        stopAttempt()
                    }
                    ClipCoverage.INVALID -> {
                        stopAttempt()
                        failure = clip.id to "Der Ausschnitt wurde unterbrochen. Starte ihn noch einmal von vorn."
                    }
                    ClipCoverage.WAITING, ClipCoverage.ADVANCING -> activePosition = decoder.positionMs.toLong()
                }
            } else if (started && !decoder.loading) {
                stopAttempt()
                failure = clip.id to "Der Ausschnitt ist noch nicht zu Ende. Du kannst ihn von vorn hören."
            }
        }
        mine.forEach { clip ->
            androidx.compose.runtime.key(clip.id) {
                val active = playingId == clip.id
                UcClipCard(
                    clip = clip,
                    heard = clip.id in heard,
                    active = active,
                    waiting = active && !decoder.playing,
                    playedMs = if (active) activePosition?.minus(clip.startSec * 1000L)?.coerceAtLeast(0L) else null,
                    error = failure?.takeIf { it.first == clip.id }?.second,
                    onPlayClick = {
                        if (active) stopAttempt()
                        else {
                            stopAttempt()
                            failure = null
                            coverage = ClipWindowCoverage(clip.startSec * 1000L, clip.endSec * 1000L)
                            playingId = clip.id
                            if (onPlay != null) onPlay(clip) else audio?.playPodcastFrom(episode, clip.startSec * 1000)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun UcClipCard(
    clip: HoerenUmgangClip,
    heard: Boolean,
    active: Boolean,
    waiting: Boolean,
    playedMs: Long?,
    error: String?,
    onPlayClick: () -> Unit
) {
    val picks = remember(clip.id) { mutableStateMapOf<String, Int>() }
    val regShown = remember(clip.id) { mutableStateListOf<String>() }
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).border(1.dp, SbeColors.Hairline, shape).padding(12.dp)
            .testTag("huc_clip_${clip.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        UcText(
            "Ausschnitt ${clipTimeDe(clip.startSec * 1000L)} bis ${clipTimeDe(clip.endSec * 1000L)} · ${clip.durationSec} s",
            15.sp, SbeColors.TextPrimary, "huc_clip_${clip.id}_title"
        )
        UcText(clip.focusDe, 14.sp, SbeColors.TextSecondary, "huc_clip_${clip.id}_focus")
        AppButton(
            text = when {
                waiting -> "Laden abbrechen"
                active -> "Ausschnitt stoppen"
                heard -> "Nochmal hören"
                else -> "Ausschnitt hören"
            },
            onClick = onPlayClick,
            style = AppButtonStyle.Secondary,
            tag = "huc_clip_${clip.id}_play"
        )
        if (waiting) Text("Ausschnitt lädt …", color = SbeColors.TextSecondary,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        if (playedMs != null && !heard) androidx.compose.material3.LinearProgressIndicator(
            progress = { (playedMs.toFloat() / (clip.durationSec * 1_000f)).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().testTag("huc_clip_${clip.id}_progress"), color = SbeColors.Accent,
        )
        if (error != null) Text(error, color = SbeColors.TextSecondary,
            modifier = Modifier.testTag("huc_clip_${clip.id}_error").semantics { liveRegion = LiveRegionMode.Polite })
        if (!heard) return@Column

        UcText("Verständnis", 17.sp, SbeColors.TextPrimary, "huc_clip_${clip.id}_mc_head")
        clip.mc.forEach { q ->
            val pick = picks[q.id]
            Column(Modifier.fillMaxWidth().testTag("huc_q_${q.id}"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                UcText(q.questionDe, 15.sp, SbeColors.TextPrimary, "huc_q_${q.id}_q")
                q.options.forEachIndexed { i, opt ->
                    AppButton(
                        text = opt,
                        onClick = { if (picks[q.id] == null) picks[q.id] = i },
                        style = when {
                            pick == null -> AppButtonStyle.Tertiary
                            i == q.correctIndex -> AppButtonStyle.Secondary
                            else -> AppButtonStyle.Tertiary
                        },
                        tag = "huc_q_${q.id}_opt_$i"
                    )
                }
                if (pick != null) {
                    UcText(
                        (if (pick == q.correctIndex) "Richtig. " else "Nicht ganz. ") + q.explanationDe,
                        14.sp, SbeColors.TextSecondary, "huc_q_${q.id}_feedback"
                    )
                }
            }
        }

        UcText("So klingt Umgangssprache", 17.sp, SbeColors.TextPrimary, "huc_clip_${clip.id}_reg_head")
        clip.register.forEach { q ->
            Column(Modifier.fillMaxWidth().testTag("huc_r_${q.id}"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                UcText(q.questionDe, 15.sp, SbeColors.TextPrimary, "huc_r_${q.id}_q")
                if (q.id in regShown) {
                    UcText(q.answerDe, 15.sp, SbeColors.TextPrimary, "huc_r_${q.id}_a")
                    UcText(q.explanationDe, 13.sp, SbeColors.TextSecondary, "huc_r_${q.id}_e")
                } else {
                    AppButton(
                        text = "Antwort zeigen",
                        onClick = { regShown += q.id },
                        style = AppButtonStyle.Tertiary,
                        tag = "huc_r_${q.id}_show"
                    )
                }
            }
        }

        UcText("Wörter zum Mitnehmen", 17.sp, SbeColors.TextPrimary, "huc_clip_${clip.id}_v_head")
        clip.vocab.forEach { v ->
            Column(Modifier.fillMaxWidth().testTag("huc_v_${v.id}"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                UcText(v.expression, 15.sp, SbeColors.TextPrimary, "huc_v_${v.id}_expr")
                UcText("Im Gespräch: ${v.contextDe}", 13.sp, SbeColors.TextSecondary, "huc_v_${v.id}_quote")
                UcText(v.explanationDe, 14.sp, SbeColors.TextPrimary, "huc_v_${v.id}_expl")
                UcText("Förmlich: ${v.formalEquivalentDe}", 13.sp, SbeColors.TextSecondary, "huc_v_${v.id}_formal")
                UcText("Beispiel: ${v.exampleDe}", 13.sp, SbeColors.TextSecondary, "huc_v_${v.id}_ex")
            }
        }

        UcText(clip.exerciseLabelDe, 12.sp, SbeColors.TextSecondary, "huc_clip_${clip.id}_elabel")
    }
}

@Composable
private fun UcText(text: String, size: androidx.compose.ui.unit.TextUnit, color: androidx.compose.ui.graphics.Color, tag: String) {
    Text(
        text,
        style = DaylightLabel.copy(fontSize = size, lineHeight = (size.value * 1.4f).sp, letterSpacing = 0.sp),
        color = color,
        modifier = Modifier.testTag(tag)
    )
}
