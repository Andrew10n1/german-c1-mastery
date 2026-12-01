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
internal fun MediaBeatAudioSection(
    mission: AuthenticListeningMission,
    phase: Int,
    pillarColor: Color,
    audioController: HybridC1AudioController?,
    onWordTapped: (String, String, String, String?) -> Unit,
    savedVocabularyWords: List<String>
) {
    val palette = LocalVibePalette.current
    if (audioController != null && mission.podcastFeedId.isNotBlank()) {
        PodcastPlayerCard(
            mission = com.example.domain.model.asLiveMediaMission(mission),
            audioController = audioController,
            onWordTapped = onWordTapped,
            showTranscript = phase >= 3,
            highlightedWords = savedVocabularyWords
        )
        Text(
            "Folge und Titel stammen aus dem Feed. Ein Transkript liegt nur vor, wenn der Anbieter eines veröffentlicht. Selbstkontrolle, kein bewerteter Hörtest.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            // 28 Nov 2026 (worker A): bare over the stage backdrop;
            // the opaque pill makes it 5.53:1 instead of 1.60:1 at
            // the top.
            modifier = Modifier
                .background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )
    } else {
        // No real feed: offer AI-generated speech from the (fictional)
        // transcript so the learner can still listen, then tap words in
        // the transcript for translation + vocab saving. Honest label.
        if (audioController != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp),
                color = palette.elevatedSurface,
                border = BorderStroke(1.dp, palette.borderStroke)
            ) {
                Column(modifier = Modifier.padding(DsSpace.md), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    Text("KI-HÖRBEISPIEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                    Text(
                        "Dieses Hörbeispiel ist eine KI-Stimme aus einem fiktiven Übungstext – kein echter Rundfunkbeitrag.",
                        style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
                    )
                    DsGlowButton(
                        text = if (audioController.activeKey?.startsWith("mis_") == true && audioController.isPlaying)
                            "KI-Stimme stoppen" else "KI-Stimme abspielen",
                        onClick = { audioController.speakMissionTranscript(mission.transcriptDe, mission.id) },
                        mood = DsMood.PRIMARY
                    )
                    if (audioController.isLoading && audioController.activeKey?.startsWith("mis_") == true) {
                        Text("KI-Stimme wird erzeugt …", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    audioController.errorMessage?.takeIf { audioController.activeKey?.startsWith("mis_") == true }?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = palette.warningRed)
                    }
                    if (audioController.activeKey?.startsWith("mis_") == true && audioController.durationMs > 0) {
                        LinearProgressIndicator(
                            progress = (audioController.positionMs.toFloat() / audioController.durationMs).coerceIn(0f, 1f),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        // 28 Nov 2026 (worker A): these instructions were bare over
        // the stage backdrop; the opaque pill makes them 12.53:1
        // (textPrimary on elevatedSurface) instead of 3.62:1 at the
        // top of the stage (scrim 0.55).
        when (phase) {
            0 -> Text("Hör zuerst blind: Thema, Sprecherrolle, drei Belege und Unsicherheiten.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp)).padding(horizontal = 10.dp, vertical = 6.dp))
            1 -> Text("Dann hörst du mit Notizen bei normaler Geschwindigkeit. Prüfe Namen, Zahlen und Argumentstruktur.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp)).padding(horizontal = 10.dp, vertical = 6.dp))
            2 -> Text("Antworte jetzt laut – ohne Vorlage. Erst im nächsten Schritt zeigst du dir das Transkript.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp)).padding(horizontal = 10.dp, vertical = 6.dp))
            else -> {
                TappableGermanText(
                    text = mission.transcriptDe,
                    onWordTapped = { word, sentence -> onWordTapped(word, sentence, mission.title, null) },
                    style = DsReadingBody,
                    color = palette.textPrimary
                )
                mission.comprehensionProbes.forEach { probe ->
                    MediaProbeCard(probe = probe, pillarColor = pillarColor)
                }
            }
        }
    }
}

@Composable
internal fun renderVisualTransferBeat(
    beat: DailySessionBeat,
    pillarColor: Color,
    onComplete: () -> Unit
) {
    val palette = LocalVibePalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
        verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
    ) {
        // Visual delayed transfer card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
            color = palette.imprintStageBg,
            border = BorderStroke(1.5.dp, palette.borderStroke)
        ) {
            Column(
                modifier = Modifier.padding(DsSpace.xxl),
                verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            drawCircle(color = palette.goldAccent, radius = cx, center = Offset(cx, cx))
                            drawCircle(color = com.example.ui.theme.contentColorOnAccent(palette.goldAccent), radius = cx * 0.4f, center = Offset(cx, cx))
                        }
                    }
                    Column {
                        Text("VERZÖGERTER TRANSFER", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.goldAccent)
                        Text("Erinnerung abrufen", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                    }
                }

                Text(
                    "Ruf die Struktur aus der letzten Sitzung ab – ohne Vorlage.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textPrimary
                )

                // Visual cue for what to recall
                Surface(
                    shape = RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp),
                    color = palette.goldAccent.copy(alpha = 0.1f),
                    border = BorderStroke(1.5.dp, palette.goldAccent)
                ) {
                    Column(
                        modifier = Modifier.padding(DsSpace.lg),
                        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                        ) {
                            Text("ABRUF-ZIEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.goldAccent)
                            Box(modifier = Modifier.width(24.dp).height(2.dp).background(palette.goldAccent.copy(alpha = 0.4f)))
                        }
                        Text(
                            beat.personalizedExercise?.promptDe ?: "Wende das Gelernte in einem neuen Kontext an.",
                            // The recall target is the task sentence — the
                            // dominant element (directive §3.5): large
                            // Spectral, not a body-text line.
                            style = DsArticleTitle,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaProbeCard(probe: com.example.domain.model.C1QuizItem, pillarColor: Color) {
    val palette = LocalVibePalette.current
    var selected by rememberSaveable(probe.id) { mutableStateOf<Int?>(null) }
    // Feedback is a lesson, not a verdict (directive §3.5, 29 Nov 2026):
    // correct → the explanation is framed as the WHY; incorrect → the
    // correct form is named and the learner's pick is marked (letter
    // prefixes); difficult → after a wrong pick a first-letter scaffold
    // appears without revealing the answer, and the learner may retry
    // (selection is local only; no evidence is recorded here).
    val wrongPick = selected != null && selected != probe.correctIndex
    val scaffold = if (wrongPick) {
        probe.options.getOrNull(probe.correctIndex)?.firstOrNull()?.let { first ->
            "Tipp: Die richtige Antwort beginnt mit „$first“ — lies den Satz noch einmal und achte auf die Struktur."
        }
    } else null
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp),
        color = palette.imprintStageBg,
        border = BorderStroke(1.dp, palette.borderStroke)
    ) {
        InteractiveExercise(
            prompt = probe.promptDe,
            options = probe.options,
            correctIndex = probe.correctIndex,
            selectedIndex = selected,
            explanation = probe.explanationDe.takeIf { it.isNotBlank() },
            subtitle = scaffold,
            lockAfterSelection = false,
            showOutcomeIcons = true,
            showLetterPrefixes = true,
            correctMessagePrefix = "Warum das stimmt · ",
            wrongMessagePrefix = "Nicht ganz · Richtig ist: „${probe.options.getOrNull(probe.correctIndex) ?: ""}“ · ",
            kickerColor = pillarColor,
            onSelect = { selected = it },
            modifier = Modifier.padding(DsSpace.lg)
        )
    }
}
