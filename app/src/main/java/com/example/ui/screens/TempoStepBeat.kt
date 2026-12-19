package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.Text
import com.example.ui.theme.LocalVibePalette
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

/** The session's pause sheet also pauses the isolated tempo player and cancels its mic. */
internal val LocalDailyTempoPaused = staticCompositionLocalOf { false }

/** Camera marks for the interaction, not learner progress or evidence. */
internal enum class TempoEchoStage(val offset: Float) {
    Waiting(-.09f), Playing(.04f), ReadyToSpeak(.10f), Recording(.15f), Compared(.18f), Recap(.23f), Limited(-.12f), Paused(-.15f)
}
internal val LocalTempoStageDispatch = staticCompositionLocalOf<((String, TempoEchoStage) -> Unit)?> { null }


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
    suppliedCatalogue: NativeSpeedClips? = null,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val onStage = LocalTempoStageDispatch.current
    val loaded by produceState<NativeSpeedClips?>(initialValue = suppliedCatalogue, beat.id, suppliedCatalogue) {
        if (suppliedCatalogue == null) value = withContext(Dispatchers.IO) { NativeSpeedClipsLoader.load(context).getOrNull() ?: NativeSpeedClips.EMPTY }
    }
    val data = loaded ?: run {
        androidx.compose.runtime.LaunchedEffect(beat.id) { onStage?.invoke(beat.id, TempoEchoStage.Waiting) }
        Text("Der Originalausschnitt wird vorbereitet …", modifier = Modifier.padding(DsSpace.lg).testTag("tempo_step_loading"),
            color = LocalVibePalette.current.textPrimary)
        return
    }
    val clip: NativeSpeedClip? = remember(data, beat.nativeSpeedClipId) { data.clips.firstOrNull { it.id == beat.nativeSpeedClipId } }
    if (clip == null) {
        androidx.compose.runtime.LaunchedEffect(beat.id) { onStage?.invoke(beat.id, TempoEchoStage.Limited) }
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
            paused = LocalDailyTempoPaused.current,
            onStage = { stage -> onStage?.invoke(beat.id, stage) },
            onFinish = { _, total -> if (total > 0) onComplete() else onSkipStep?.invoke() }
        )
    }
}
