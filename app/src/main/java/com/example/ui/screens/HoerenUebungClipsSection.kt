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
 * "Übungen zu dieser Folge" (10 Dec 2026, owner directive item 7c): the curated, ear-checked colloquial
 * clips of c1_hoeren_umgang_clips.json, surfaced on the catalogue episode they were cut from. Same
 * listen-first honesty as PodcastClipsSection: the machine transcript and the exercises unlock only
 * after the clip was started, and both carry their labels (ASR transcript; exercises machine-generated
 * from it, not human-reviewed). Nothing is stored.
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
    val ready by produceState<List<HoerenUmgangClip>?>(clips, entry.id) {
        if (clips != null) {
            value = clips.filter { it.catalogueEntryId == entry.id }
        } else {
            value = withContext(Dispatchers.IO) {
                HoerenUmgangClipsLoader.load(context).getOrNull()?.clips?.filter { it.catalogueEntryId == entry.id }
            }.orEmpty()
        }
    }
    val mine = ready.orEmpty()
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
            "Erst hören, dann üben. Transkript und Übungen sind maschinell erstellt und entsprechend gekennzeichnet.",
            13.sp, SbeColors.TextSecondary, "huc_note"
        )
        val audio: HybridC1AudioController? = if (onPlay == null) rememberHybridC1AudioController() else null
        var playingId by remember { mutableStateOf<String?>(null) }
        val heard = remember(entry.id) { mutableStateListOf<String>() }
        val shown = remember(entry.id) { mutableStateListOf<String>() }
        DisposableEffect(Unit) { onDispose { audio?.stop() } }
        val position = audio?.positionMs ?: 0
        LaunchedEffect(position, playingId) {
            val clip = mine.firstOrNull { it.id == playingId } ?: return@LaunchedEffect
            if (audio != null && audio.isPlaying && position >= clip.endSec * 1000L) { audio.pause(); playingId = null }
        }
        mine.forEach { clip ->
            UcClipCard(
                clip = clip,
                heard = clip.id in heard,
                transcriptShown = clip.id in shown,
                onPlayClick = {
                    if (clip.id !in heard) heard += clip.id
                    playingId = clip.id
                    if (onPlay != null) onPlay(clip) else audio?.playPodcastFrom(episode, clip.startSec * 1000)
                },
                onRevealTranscript = { if (clip.id !in shown) shown += clip.id }
            )
        }
    }
}

@Composable
private fun UcClipCard(
    clip: HoerenUmgangClip,
    heard: Boolean,
    transcriptShown: Boolean,
    onPlayClick: () -> Unit,
    onRevealTranscript: () -> Unit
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
        AppButton(
            text = if (heard) "Ausschnitt nochmal hören" else "Ausschnitt hören",
            onClick = onPlayClick,
            style = AppButtonStyle.Secondary,
            tag = "huc_clip_${clip.id}_play"
        )
        if (!heard) return@Column

        if (transcriptShown) {
            UcText(clip.transcriptDe, 15.sp, SbeColors.TextPrimary, "huc_clip_${clip.id}_text")
            UcText(clip.transcriptStatusDe, 12.sp, SbeColors.TextSecondary, "huc_clip_${clip.id}_tstatus")
        } else {
            AppButton(text = "Transkript zeigen", onClick = onRevealTranscript, style = AppButtonStyle.Tertiary, tag = "huc_clip_${clip.id}_reveal")
        }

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
                UcText("Im KI-Transkript: „${v.contextQuote}“", 13.sp, SbeColors.TextSecondary, "huc_v_${v.id}_quote")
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
