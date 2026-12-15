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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Source-backed podcast excerpts with listen-first exercises. The podcast's own transcript controls
 * are separate; the public exercise pack never contains a copy of the recording or transcript.
 *
 * Test seams: [clips] replaces the asset load, [onPlay] the real stream. Renders nothing when the
 * episode has no curated clips.
 */
@Composable
internal fun HoerenUebungClipsSection(
    entry: PodcastCatalogueEntry,
    episode: PodcastEpisodeItem,
    modifier: Modifier = Modifier,
    clips: List<HoerenUmgangClip>? = null,
    onPlay: ((HoerenUmgangClip) -> Unit)? = null
) {
    val context = LocalContext.current
    val ready by produceState(clips, context) {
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
        UcText("Übungen zu dieser Folge", 20.sp, SbeColors.TextPrimary, "huc_title")
        UcText(
            "Hör zuerst den Ausschnitt. Danach kannst du dein Verständnis und die Sprache im Gespräch prüfen.",
            13.sp, SbeColors.TextSecondary, "huc_note"
        )
        val audio: HybridC1AudioController? = if (onPlay == null) rememberHybridC1AudioController() else null
        var playingId by remember(entry.id, episode.audioUrl) { mutableStateOf<String?>(null) }
        val heard = remember(entry.id, episode.audioUrl) { mutableStateListOf<String>() }
        DisposableEffect(audio, episode.audioUrl) { onDispose { audio?.stop() } }
        val position = audio?.positionMs ?: 0
        val playing = audio?.isPlaying == true
        LaunchedEffect(position, playing, playingId) {
            val clip = mine.firstOrNull { it.id == playingId } ?: return@LaunchedEffect
            if (audio != null && playing) {
                if (position >= clip.endSec * 1000L) {
                    audio.stop()
                    playingId = null
                } else if (position > clip.startSec * 1000L && clip.id !in heard) {
                    heard += clip.id
                }
            }
        }
        mine.forEach { clip ->
            UcClipCard(
                clip = clip,
                heard = clip.id in heard,
                loading = playingId == clip.id && audio?.isLoading == true,
                playing = playingId == clip.id && playing,
                error = if (playingId == clip.id) audio?.errorMessage else null,
                onPlayClick = {
                    if (playingId == clip.id && audio?.isPlaying == true) {
                        audio.stop()
                        playingId = null
                    } else if (onPlay != null) {
                        onPlay(clip)
                        if (clip.id !in heard) heard += clip.id
                    } else {
                        playingId = clip.id
                        audio?.playPodcastFrom(episode, clip.startSec * 1000)
                    }
                }
            )
        }
    }
}

@Composable
private fun UcClipCard(
    clip: HoerenUmgangClip,
    heard: Boolean,
    loading: Boolean,
    playing: Boolean,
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
                loading -> "Ausschnitt lädt …"
                playing -> "Ausschnitt stoppen"
                heard -> "Ausschnitt nochmal hören"
                else -> "Ausschnitt hören"
            },
            onClick = onPlayClick,
            enabled = !loading,
            style = AppButtonStyle.Secondary,
            tag = "huc_clip_${clip.id}_play"
        )
        if (error != null) UcText(error, 13.sp, SbeColors.TextSecondary, "huc_clip_${clip.id}_error")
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
