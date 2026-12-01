package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.VisualSupportKind
import com.example.domain.engine.AuthenticListeningMission
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.SessionActivityDurationEstimator
import com.example.domain.engine.MasterControlState
import com.example.domain.model.C1Pillar
import com.example.domain.model.asReadingPassage
import com.example.domain.model.C1VocabCard
import com.example.domain.model.ListeningEpisodeInfo
import com.example.domain.model.MediaImmersionMission
import com.example.domain.model.MediaQuizQuestion
import com.example.domain.model.shuffledOptions
import com.example.domain.engine.PilotSessionRetention
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PostSessionAdaptationSummary
import com.example.domain.vocabulary.ReadingHighlights
import com.example.domain.model.VisualLessonModule
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.AuthenticAssessmentUiState
import com.example.ui.SituationEvalUiState
import com.example.ui.WordLookupUiState
import com.example.audio.HybridC1AudioController
import com.example.audio.DialogueTtsController
import com.example.audio.speedLabel
import com.example.audio.PodcastEpisodeItem
import com.example.ui.components.PodcastPlayerCard
import com.example.ui.components.PublisherMediaPage
import com.example.ui.components.TappableGermanText
import com.example.ui.components.WordMeaningSheet
import com.example.ui.SpontaneousEvalUiState
import com.example.ui.WritingEvalUiState
import com.example.ui.components.VisualMediationFunnelCard
import com.example.ui.components.VisualMemoryCard
import com.example.ui.components.VisualConceptInfographic
import com.example.domain.model.VisualDiagramType
import com.example.ui.components.VisualStoryModule
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsShape
import com.example.ui.ds.SceneStageBackdrop
import com.example.domain.model.ContextTrack
import com.example.ui.components.InteractiveExercise
import com.example.ui.components.LessonSummaryVisual
import com.example.ui.components.ReadingContext
import com.example.ui.components.SentenceBuilder
import com.example.ui.components.UnitVisualLearningExperience
import com.example.ui.components.visuallearning.ArgumentMap
import com.example.ui.components.visuallearning.DiscussionMapCard
import com.example.ui.components.visuallearning.GrammarVisualChoice
import com.example.ui.components.visuallearning.KonnektorenArgumentMap
import com.example.ui.components.visuallearning.ListeningSupportCard
import com.example.ui.components.visuallearning.MascotTyping
import com.example.ui.components.visuallearning.SpeakingScaffoldCard
import com.example.ui.components.visuallearning.TextStructure
import com.example.ui.components.visuallearning.WritingAnnotatedDraft
import com.example.ui.components.visuallearning.WritingStructureCard
import com.example.ui.components.visuallearning.argumentMapForPassage
import com.example.ui.components.visuallearning.discussionMapFromTopic
import com.example.ui.components.visuallearning.enrichTextStructure
import com.example.ui.components.visuallearning.listeningSupportFromMission
import com.example.ui.components.visuallearning.paragraphsFromText
import com.example.ui.components.visuallearning.selectGrammarVisual
import com.example.ui.components.visuallearning.speakingScaffoldFromExercise
import com.example.ui.components.visuallearning.speakingScaffoldFromPrompt
import com.example.ui.components.visuallearning.writingStructureFromProductionPrompt
import com.example.ui.components.visuallearning.writingStructureFromPrompt
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsLinearProgress
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSkeletonLine
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.icons.AppIcon
import com.example.ui.theme.AccentStyle
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.DsReadingBodyCompact
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.contentColorOnAccent
import kotlinx.coroutines.launch
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.settings.DraftPrefs
import com.example.data.settings.draftsDataStore
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.aspectRatio
import com.example.ui.components.TopicImageWithCredit
import com.example.ui.components.SourceGenreVisualCard
import com.example.ui.components.sourceGenreFor

@Composable
internal fun VisualBeatTopBar(
    beat: DailySessionBeat,
    controlState: MasterControlState,
    pillarColor: Color,
    onClose: () -> Unit,
    onEngineSettings: () -> Unit
) {
    val palette = LocalVibePalette.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = palette.visualStyle.stageRadiusDp.dp, bottomEnd = palette.visualStyle.stageRadiusDp.dp),
        color = palette.imprintStageSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, palette.borderStroke.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DsSpace.md, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                // Compact 36dp visual, full 48dp hit area (accessibility minimum).
                // 26 Nov 2026 (Instinct): labelled button semantics for the back target.
                Box(
                    modifier = Modifier
                        .testTag("session_close_btn")
                        .size(48.dp)
                        .semantics {
                            contentDescription = "Zurück"
                            role = Role.Button
                        }
                        .clip(RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp))
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    DsIconChip(
                        icon = AppIcon.CHEVRON_LEFT,
                        mood = DsMood.NEUTRAL,
                        size = 36.dp
                    )
                }

                DsLinearProgress(
                    // N-A-10: a goal of 0 made this NaN (0/0), and a NaN
                    // progress is not drawable; treat "no goal" as 0 %.
                    progress = if (controlState.dailyGoalMinutes <= 0) 0f else
                        (controlState.minutesToday.toFloat() / controlState.dailyGoalMinutes).coerceIn(0f, 1f),
                    mood = pillarMood(beat.targetPillar),
                    modifier = Modifier.weight(1f).testTag("session_progress_bar")
                )

                Surface(
                    shape = DsShape.pill,
                    color = palette.elevatedSurface,
                    border = BorderStroke(1.dp, palette.borderStroke)
                ) {
                    Text(
                        text = "Tag ${controlState.minutesToday}' / ${controlState.dailyGoalMinutes}'",
                        style = MonoTelemetryStyle.copy(fontWeight = FontWeight.Bold),
                        color = pillarColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DsPill(
                        text = beat.targetPillar.shortLabel,
                        mood = pillarMood(beat.targetPillar)
                    )
                    Text(
                        text = beat.beatType.shortSectorLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
                val playableSeconds = SessionActivityDurationEstimator.totalSeconds(controlState.dailySessionQueue)
                val playableMinutes = SessionActivityDurationEstimator.ceilMinutes(playableSeconds)
                val phaseCount = controlState.dailySessionQueue.mapNotNull { it.sessionPhase }.distinct().size
                val phaseLabel = if (phaseCount > 0) "$phaseCount/7 Phasen · " else ""
                val estimateLabel = when {
                    playableSeconds <= 0 -> "Keine verfügbare Aktivität"
                    playableSeconds < controlState.dailyGoalMinutes * 60 ->
                        phaseLabel + "verfügbar ~${playableMinutes} min · Ziel ${controlState.dailyGoalMinutes} min"
                    else -> phaseLabel + "Aktivität ~${beat.estimatedMinutes} min · Session ~${playableMinutes} min"
                }
                Text(estimateLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }
        }
    }
}

@Composable
internal fun AdaptiveProductionPracticeCard(
    prompt: com.example.domain.model.AdaptiveProductionPrompt,
    pillar: C1Pillar,
    pillarColor: Color,
    anchorImageUrl: String? = null,
    anchorImageCreditDe: String? = null,
    badge: String? = null,
    expandContextInitially: Boolean = false,
    onOpenArticle: (() -> Unit)? = null
) {
    val palette = LocalVibePalette.current
    // Visual-first (Imprint directive): a cover band carries the anchor, one
    // idea per card. Provenance notes (public-page text, missing images) stay
    // one tap away behind the Kontext toggle — accessible, never deleted.
    var contextExpanded by androidx.compose.runtime.remember(prompt.promptId) {
        androidx.compose.runtime.mutableStateOf(expandContextInitially)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
        color = palette.imprintStageBg,
        border = BorderStroke(1.5.dp, palette.borderStroke)
    ) {
        Column {
            // Anchor-article image as a 16:9 hero; absent without a credited
            // image the pattern's own teaching graphic leads (never a
            // substitute photo, never an icon band).
            TopicImageWithCredit(
                imageUrl = anchorImageUrl,
                creditDe = anchorImageCreditDe,
                creditUrl = null,
                imageModifier = Modifier.aspectRatio(16f / 9f)
            )
            Column(modifier = Modifier.padding(DsSpace.xl), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val genreAid = sourceGenreFor(prompt.sourceResourceTitle, prompt.sourceResourceUrl, prompt.sourceResourceId)
            // Feature review #1: teach the ACTUAL source with labelled, sourced
            // lines instead of the blank-prompt genre template. Falls back to
            // the genre card when no real source context is present.
            val sourceInsight = com.example.domain.engine.SourceInsightExtractor.from(prompt)
            if (sourceInsight != null) {
                com.example.ui.components.SourceInsightVisual(insight = sourceInsight)
            } else {
                genreAid?.let { SourceGenreVisualCard(it) }
            }
            // The pillar fallback diagram only leads when no source aid is shown.
            if (sourceInsight == null && genreAid == null && (anchorImageUrl == null || anchorImageCreditDe == null)) {
                val (diagram, before, after) = practiceDiagramFor(pillar)
                VisualConceptInfographic(
                    diagramType = diagram,
                    formulaBefore = before,
                    formulaAfter = after,
                    highlightRule = prompt.targetObjectiveDe.ifBlank { prompt.instructionDe }
                )
            }
            Text(
                (badge ?: "ÜBUNG") + " · ${prompt.skill.labelDe.uppercase()}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = pillarColor
            )
            // No type token (28 Nov 2026): 22.sp/28.sp matches headlineMedium except letterSpacing (-0.1 vs -0.25sp); left as an override rather than silently changing spacing.
            Text(prompt.titleDe, style = DsArticleTitle.copy(fontSize = 22.sp, lineHeight = 28.sp), color = palette.imprintStageText)
            Text(prompt.instructionDe, style = DsReadingBodyCompact, color = palette.textPrimary)
            if (prompt.contextDe.isNotBlank()) {
                Row(
                    modifier = Modifier.clickable { contextExpanded = !contextExpanded },
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (contextExpanded) "Kontext ausblenden" else "Kontext & Quellenhinweis",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = pillarColor
                    )
                }
                if (contextExpanded) {
                    Text(prompt.contextDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
            if (prompt.targetObjectiveDe.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm), verticalAlignment = Alignment.CenterVertically) {
                    Text("ZIEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                    Text(prompt.targetObjectiveDe, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                }
            }
            if (onOpenArticle != null) {
                DsGhostAction(text = "Artikel in der Lesansicht öffnen", onClick = onOpenArticle)
            }
            }
        }
    }
}
