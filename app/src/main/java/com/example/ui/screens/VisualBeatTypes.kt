package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.model.C1Pillar
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSpace
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette

// ============================================================
// Visual Beat Type Resolution
//
// Split out of VisualSessionBeat.kt on 1 Dec 2026: that file had grown to
// 3,235 lines and one file is one serial compile unit. Same package, so no
// call site changed. The three helpers are internal rather than private only
// because their callers stay in the sibling file.
// ============================================================

enum class VisualBeatType {
    VISUAL_LESSON,      // Grammar concept lessons
    VISUAL_STORY,       // Situational dialogues
    VISUAL_MEMORY,      // SRS vocab cards
    VISUAL_PRODUCTION,  // Speaking/writing production
    VISUAL_SITUATION,   // Mediation/transfer situations
    VISUAL_MEDIA,       // Native media immersion
    VISUAL_TRANSFER     // Delayed transfer recall
}

fun resolveVisualBeatType(beat: DailySessionBeat): VisualBeatType = when (beat.beatType) {
    DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT -> VisualBeatType.VISUAL_LESSON
    DailyBeatType.BLIND_LISTENING_SCENE -> VisualBeatType.VISUAL_STORY
    DailyBeatType.SRS_VOCAB_BURST -> VisualBeatType.VISUAL_MEMORY
    DailyBeatType.ADAPTIVE_PRODUCTION -> VisualBeatType.VISUAL_PRODUCTION
    DailyBeatType.DELAYED_TRANSFER -> VisualBeatType.VISUAL_TRANSFER
    DailyBeatType.LIVE_TACTICAL_TRANSFER -> VisualBeatType.VISUAL_SITUATION
    DailyBeatType.NATIVE_MEDIA_IMMERSION -> VisualBeatType.VISUAL_MEDIA
    DailyBeatType.ADAPTIVE_PROBE_BURST -> VisualBeatType.VISUAL_LESSON
    DailyBeatType.SPONTANEOUS_SPEAKING -> VisualBeatType.VISUAL_PRODUCTION
    else -> VisualBeatType.VISUAL_LESSON
}

/**
 * Content gate: does this beat have anything renderable? Fresh installs and
 * cold starts can queue beats whose payloads are not loaded yet; without this
 * gate the session renders chrome over a blank body. A beat that fails the
 * gate gets an honest unavailable state, never empty space.
 */
internal fun beatHasRenderableContent(beat: DailySessionBeat, moduleAvailable: Boolean): Boolean =
    when (resolveVisualBeatType(beat)) {
        VisualBeatType.VISUAL_LESSON -> beat.readingPassage != null || beat.repoUnit != null || moduleAvailable
        VisualBeatType.VISUAL_STORY -> beat.personalizedExercise != null
        VisualBeatType.VISUAL_MEMORY -> beat.srsCards.isNotEmpty()
        VisualBeatType.VISUAL_PRODUCTION ->
            beat.writingPrompt != null || beat.personalizedExercise != null ||
                beat.adaptiveProductionPrompts.isNotEmpty()
        VisualBeatType.VISUAL_SITUATION ->
            beat.personalizedExercise != null || beat.mediationScenario != null || beat.adaptiveProductionPrompts.isNotEmpty()
        VisualBeatType.VISUAL_MEDIA -> beat.authenticListeningMission != null || beat.mediaMission != null
        VisualBeatType.VISUAL_TRANSFER -> true
    }

/**
 * 6 Dec 2026 (worker 3, owner directive P0.1 interaction-first): whether this beat
 * carries a learner interaction whose answer is Practised or Assessed evidence
 * (comprehension question, SRS rating, evaluated response, assessed stage). A beat
 * without one is passive: opening it and tapping the generic continue is Viewed
 * only (P0.1a records no practice evidence for it), and the continue shows the
 * honest "angesehen, nicht geübt" state. Conservative on purpose: only payloads
 * this file can see count, so a beat is never labelled passive while a real
 * interaction waits inside it.
 */
internal fun beatHasPracticeInteraction(beat: DailySessionBeat): Boolean =
    when (resolveVisualBeatType(beat)) {
        VisualBeatType.VISUAL_LESSON ->
            beat.authenticLessonStageId != null || beat.readingPassage != null ||
                beat.repoUnit != null || beat.quizProbes.isNotEmpty()
        VisualBeatType.VISUAL_STORY ->
            !beat.personalizedExercise?.comprehensionTasks.isNullOrEmpty()
        VisualBeatType.VISUAL_MEMORY -> beat.srsCards.isNotEmpty()
        VisualBeatType.VISUAL_PRODUCTION ->
            beat.writingPrompt != null || beat.adaptiveTask != null ||
                beat.adaptiveProductionPrompts.isNotEmpty()
        VisualBeatType.VISUAL_SITUATION ->
            beat.personalizedExercise != null || beat.footballScenario != null ||
                beat.mediationScenario != null
        VisualBeatType.VISUAL_MEDIA ->
            beat.mediaMission != null || beat.repoUnit != null ||
                beat.authenticListeningMission != null
        // Worker 1's recall card (6 Dec 2026): typed response plus self-check is the
        // Practised interaction every TRANSFER beat now carries.
        VisualBeatType.VISUAL_TRANSFER -> true
    }

/**
 * 6 Dec 2026 (worker 3): the generic continue renders only when the beat does not own
 * its completion. Authentic lesson stages complete through the assessed response only;
 * TRANSFER beats complete through worker 1's recall self-check only — a Viewed escape
 * would skip the one interaction the beat exists for. The recall card always offers a
 * completion path ("Fertig" after a non-blank response, or reveal plus self-check), so
 * hiding the generic continue cannot dead-end the step.
 */
internal fun showGenericContinue(beat: DailySessionBeat, authenticStagePassed: Boolean): Boolean =
    (beat.authenticLessonStageId == null || authenticStagePassed) &&
        resolveVisualBeatType(beat) != VisualBeatType.VISUAL_TRANSFER

internal fun iconForEmptyBeat(beat: DailySessionBeat): AppIcon = when (resolveVisualBeatType(beat)) {
    VisualBeatType.VISUAL_LESSON -> AppIcon.READING
    VisualBeatType.VISUAL_STORY -> AppIcon.CONVERSATION
    VisualBeatType.VISUAL_MEMORY -> AppIcon.SRS
    VisualBeatType.VISUAL_PRODUCTION -> AppIcon.WRITING
    VisualBeatType.VISUAL_SITUATION -> AppIcon.CONVERSATION
    VisualBeatType.VISUAL_MEDIA -> AppIcon.LISTENING
    VisualBeatType.VISUAL_TRANSFER -> AppIcon.TRANSFER
}

@Composable
internal fun VisualBeatEmptyCard(beat: DailySessionBeat, pillarColor: Color, onSkipStep: (() -> Unit)? = null) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
        shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
        color = palette.imprintStageBg,
        border = null
    ) {
        Column(
            modifier = Modifier.padding(DsSpace.xxl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DsSpace.md)
        ) {
            DsIconChip(
                icon = iconForEmptyBeat(beat),
                mood = pillarMood(beat.targetPillar),
                size = 56.dp
            )
            Text(
                text = "Dieser Schritt ist noch nicht bereit",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.imprintStageText,
                textAlign = TextAlign.Center
            )
            // 6 Dec 2026 (worker 3, text cut): one sentence; the primary action below says the rest.
            Text(
                text = "Die Inhalte laden noch oder sind gerade nicht verfügbar.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            // 6 Dec 2026 (worker 3, owner bug "daily sessions have no action, I just skip"):
            // the dead step gets one real primary action. It runs the session's own skip path
            // (SessionController.skipBeat), so it records no evidence and lands on the next
            // step - or on the completion state when this was the last one.
            if (onSkipStep != null) {
                com.example.ui.ds.AppButton(
                    text = "Weiter zum nächsten Schritt",
                    onClick = onSkipStep,
                    fullWidth = false,
                    tag = "beat_empty_advance"
                )
            }
        }
    }
}

/** Map a learning pillar to the nearest ds mood for accent-driven chrome. */
internal fun pillarMood(pillar: C1Pillar): DsMood = DsMood.PRIMARY
