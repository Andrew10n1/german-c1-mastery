package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.audio.NativeSpeedClip
import com.example.audio.NativeSpeedClips
import com.example.audio.NativeSpeedClipsLoader
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.TempoClipCandidate
import com.example.domain.engine.TempoStepPlanner
import com.example.ui.ds.DsSpace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Clip -> planner candidate. Only the lines the loop would really offer count as usable. */
internal fun tempoCandidates(clips: NativeSpeedClips): List<TempoClipCandidate> =
    clips.clips.map { clip ->
        TempoClipCandidate(
            id = clip.id,
            show = clip.show,
            episodeTitle = clip.episodeTitle,
            wordsPerMinute = clip.wordsPerMinute,
            syllablesPerSecond = clip.syllablesPerSecond,
            usableLines = com.example.domain.engine.FastSpeechDictation
                .lines(schnellHoerenCues(clip), max = TempoStepPlanner.LINES).size
        )
    }

/**
 * The "Echtes Tempo" daily step in the session player (14 Dec 2026, Feature.ECHTES_TEMPO_STEP): the Schnell-Hören loop
 * (play at native speed, say it back, see which words were heard) over [TempoStepPlanner.LINES] lines of the clip the
 * planner chose. Finishing with at least one spoken attempt completes the step; finishing without speaking is only
 * "angesehen" (the session's skip path).
 */
@Composable
internal fun renderVisualTempoBeat(
    beat: DailySessionBeat,
    pillarColor: Color,
    onSkipStep: (() -> Unit)?,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val loaded by produceState<NativeSpeedClips?>(initialValue = null, beat.id) {
        value = withContext(Dispatchers.IO) { NativeSpeedClipsLoader.load(context).getOrNull() ?: NativeSpeedClips.EMPTY }
    }
    val data = loaded ?: return
    val clip: NativeSpeedClip? = remember(data, beat.nativeSpeedClipId) { data.clips.firstOrNull { it.id == beat.nativeSpeedClipId } }
    if (clip == null) {
        VisualBeatEmptyCard(beat = beat, pillarColor = pillarColor, onSkipStep = onSkipStep)
        return
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md).testTag("tempo_step")) {
        MirrorPane(
            clip = clip,
            onClose = {},
            onTyping = {},
            embedded = true,
            lineLimit = TempoStepPlanner.LINES,
            onFinish = { _, total -> if (total > 0 || onSkipStep == null) onComplete() else onSkipStep() }
        )
    }
}
