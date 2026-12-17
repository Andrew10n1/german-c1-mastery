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
import androidx.compose.ui.platform.testTag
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
    VISUAL_TRANSFER,    // Delayed transfer recall
    VISUAL_TEMPO,       // Echtes Tempo: native-speed clip, say it back
    UNKNOWN             // Beat type this build does not recognize: honest card, Viewed only
}

// TRACK B (6 Dec 2026, worker 3): every current DailyBeatType is mapped explicitly.
// The else is the honest fallback for a FUTURE value this build does not know yet —
// never a silent lesson renderer (the old else -> VISUAL_LESSON showed the wrong card
// and let the step count as practised reading).
private fun visualBeatTypeFor(type: DailyBeatType): VisualBeatType = when (type) {
    DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT -> VisualBeatType.VISUAL_LESSON
    DailyBeatType.BLIND_LISTENING_SCENE -> VisualBeatType.VISUAL_STORY
    DailyBeatType.SRS_VOCAB_BURST -> VisualBeatType.VISUAL_MEMORY
    DailyBeatType.ADAPTIVE_PRODUCTION -> VisualBeatType.VISUAL_PRODUCTION
    DailyBeatType.DELAYED_TRANSFER -> VisualBeatType.VISUAL_TRANSFER
    DailyBeatType.LIVE_TACTICAL_TRANSFER -> VisualBeatType.VISUAL_SITUATION
    DailyBeatType.NATIVE_MEDIA_IMMERSION -> VisualBeatType.VISUAL_MEDIA
    DailyBeatType.ADAPTIVE_PROBE_BURST -> VisualBeatType.VISUAL_LESSON
    DailyBeatType.SPONTANEOUS_SPEAKING -> VisualBeatType.VISUAL_PRODUCTION
    DailyBeatType.NATIVE_SPEED_ECHO -> VisualBeatType.VISUAL_TEMPO
    else -> VisualBeatType.UNKNOWN
}

fun resolveVisualBeatType(beat: DailySessionBeat): VisualBeatType = visualBeatTypeFor(beat.beatType)

/**
 * TRACK B: resolve a raw beat-type name (payload strings, stored values). Exact enum
 * names only — a legacy marker, a typo or a future type is UNKNOWN, never a guessed
 * renderer.
 */
fun visualBeatTypeForRawName(raw: String): VisualBeatType =
    DailyBeatType.entries.firstOrNull { it.name == raw }?.let { visualBeatTypeFor(it) }
        ?: VisualBeatType.UNKNOWN

/**
 * Content gate: does this beat have anything renderable? Fresh installs and
 * cold starts can queue beats whose payloads are not loaded yet; without this
 * gate the session renders chrome over a blank body. A beat that fails the
 * gate gets an honest unavailable state, never empty space.
 */
internal fun isMeasuredRepair(beat: DailySessionBeat): Boolean =
    beat.beatType == DailyBeatType.ADAPTIVE_PROBE_BURST && beat.adaptiveTask?.evidenceCount?.let { it > 0 } == true

internal fun reviewedRepairQuestions(beat: DailySessionBeat): List<com.example.domain.model.C1QuizItem> =
    if (!isMeasuredRepair(beat)) emptyList() else beat.adaptiveTask?.let {
        com.example.domain.engine.ReviewedDailyRepair.select(it, beat.quizProbes)
    }.orEmpty()

internal fun beatHasRenderableContent(beat: DailySessionBeat, moduleAvailable: Boolean): Boolean =
    when (resolveVisualBeatType(beat)) {
        VisualBeatType.VISUAL_LESSON -> isMeasuredRepair(beat) || beat.readingPassage != null || beat.repoUnit != null || moduleAvailable
        VisualBeatType.VISUAL_STORY -> beat.personalizedExercise != null
        VisualBeatType.VISUAL_MEMORY -> beat.srsCards.isNotEmpty()
        VisualBeatType.VISUAL_PRODUCTION ->
            beat.writingPrompt != null || beat.personalizedExercise != null ||
                beat.adaptiveProductionPrompts.isNotEmpty()
        VisualBeatType.VISUAL_SITUATION ->
            beat.personalizedExercise != null || beat.mediationScenario != null || beat.adaptiveProductionPrompts.isNotEmpty()
        VisualBeatType.VISUAL_MEDIA -> beat.authenticListeningMission != null || beat.mediaMission != null
        VisualBeatType.VISUAL_TEMPO -> !beat.nativeSpeedClipId.isNullOrBlank()
        // TRACK B (6 Dec 2026, worker 3): the recall card needs a real scenario/question.
        // A repo unit feeds the pilot flow; an authored promptDe feeds the recall card.
        // Neither = nothing to recall against, so the step is honestly unavailable
        // instead of a generic placeholder prompt.
        VisualBeatType.VISUAL_TRANSFER ->
            beat.repoUnit != null || !beat.personalizedExercise?.promptDe.isNullOrBlank()
        // The dispatch owns the honest unknown-type card; routing UNKNOWN through the
        // "contents are still loading" empty card would lie about why the step is blank.
        VisualBeatType.UNKNOWN -> true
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
                beat.repoUnit != null || (if (isMeasuredRepair(beat)) reviewedRepairQuestions(beat).isNotEmpty() else beat.quizProbes.isNotEmpty())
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
        // Echtes Tempo: saying the line back and seeing which words were heard is the interaction.
        VisualBeatType.VISUAL_TEMPO -> true
        // TRACK B: an unrecognized beat type has no interaction to practise.
        VisualBeatType.UNKNOWN -> false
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
    !isMeasuredRepair(beat) && (beat.authenticLessonStageId == null || authenticStagePassed) &&
        resolveVisualBeatType(beat) != VisualBeatType.VISUAL_TRANSFER &&
        // The tempo step owns its completion too: its own "Weiter" after the last line.
        resolveVisualBeatType(beat) != VisualBeatType.VISUAL_TEMPO

internal fun iconForEmptyBeat(beat: DailySessionBeat): AppIcon = when (resolveVisualBeatType(beat)) {
    VisualBeatType.VISUAL_LESSON -> AppIcon.READING
    VisualBeatType.VISUAL_STORY -> AppIcon.CONVERSATION
    VisualBeatType.VISUAL_MEMORY -> AppIcon.SRS
    VisualBeatType.VISUAL_PRODUCTION -> AppIcon.WRITING
    VisualBeatType.VISUAL_SITUATION -> AppIcon.CONVERSATION
    VisualBeatType.VISUAL_MEDIA -> AppIcon.LISTENING
    VisualBeatType.VISUAL_TRANSFER -> AppIcon.TRANSFER
    VisualBeatType.VISUAL_TEMPO -> AppIcon.SPEAK
    VisualBeatType.UNKNOWN -> AppIcon.TRANSFER
}

/**
 * TRACK B (6 Dec 2026, worker 3): honest state for a beat whose type this build does
 * not recognize (a future or unparsable beat type). Never the wrong renderer, never a
 * silent lesson. The primary action runs the session's own skip path: the step counts
 * as Viewed and records no practice evidence (DiagnosticController ignores beat-type
 * names it cannot recognize).
 */
@Composable
internal fun VisualBeatUnknownCard(beat: DailySessionBeat, pillarColor: Color, onSkipStep: (() -> Unit)? = null) {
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
            Text(
                text = "Diesen Schritttyp kennt diese App-Version nicht",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.imprintStageText,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("beat_unknown_title")
            )
            Text(
                text = "Überspringen zählt als angesehen, nicht als geübt.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            if (onSkipStep != null) {
                com.example.ui.ds.AppButton(
                    text = "Weiter zum nächsten Schritt",
                    onClick = onSkipStep,
                    fullWidth = false,
                    tag = "beat_unknown_advance"
                )
            }
        }
    }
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
