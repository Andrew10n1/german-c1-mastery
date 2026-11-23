package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.ai.GeminiApiClient
import com.example.ai.GeminiApiKeyStore
import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.data.local.SavedWordReviewItem
import com.example.ui.theme.AccentStyle
import com.example.ui.theme.StyleCrest
import com.example.data.local.DailyActivityEntity
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.ProficiencyProfileSnapshot
import com.example.domain.model.ContextTrack
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsLinearProgress
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsScreen
import com.example.ui.ds.DsScreenHeader
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.VibePalette
import com.example.ui.theme.contentColorOnAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val goalOptions = listOf(10, 15, 20, 25, 30, 45)
private val interestTopics = listOf(
    "Technologie",
    "Wissenschaft",
    "Gesellschaft",
    "Wirtschaft",
    "Kultur",
    "Umwelt",
    "Sport"
)

/**
 * Profil — settings rebuilt on the shared design system (com.example.ui.ds).
 * All behavior (Gemini key storage, track/goal selection, data deletion)
 * is unchanged; only the presentation moved to ds primitives.
 */
@Composable
private fun MiniRing(
    percent: Int,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    strokeWidth: Dp = 4.dp,
    centerText: String? = null
) {
    val palette = LocalVibePalette.current
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val diameter = this.size.minDimension - strokePx
            val topLeft = Offset((this.size.width - diameter) / 2f, (this.size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)
            drawArc(
                color = palette.elevatedSurface,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = percent.coerceIn(0, 100) * 3.6f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        if (centerText != null) {
            Text(
                text = centerText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = palette.textPrimary
            )
        }
    }
}

@Composable
fun ProfileScreen(
    dailyGoalMinutes: Int,
    selectedTrack: ContextTrack,
    isAutoRotateTrack: Boolean,
    selectedInterests: Set<String>,
    proficiencyProfile: ProficiencyProfileSnapshot,
    streakDays: Int = 0,
    dailyActivity: List<DailyActivityEntity> = emptyList(),
    learningObservations: List<LearningObservationEntity> = emptyList(),
    learnerProfile: String,
    learnerDataDeletionError: String?,
    pendingOfflineAssessmentCount: Int,
    offlineAssessmentQueueError: String?,
    onSelectGoal: (Int) -> Unit,
    onSelectTrack: (ContextTrack?) -> Unit,
    /** (scenarioId, title) of the selected track's story scenes. */
    trackScenes: List<Pair<String, String>> = emptyList(),
    onOpenStory: (String) -> Unit = {},
    onToggleInterest: (String) -> Unit,
    onSaveLearnerProfile: (String) -> Unit,
    onRetryOfflineAssessments: () -> Unit,
    onDeleteAllLearnerData: () -> Unit,
    accentStyle: AccentStyle = AccentStyle.DEFAULT,
    onSelectAccentStyle: (AccentStyle) -> Unit = {},
    themeIconEnabled: Boolean = false,
    themeIconError: Boolean = false,
    onThemeIconEnabledChange: (Boolean) -> Unit = {},
    savedWords: List<SavedWordReviewItem> = emptyList(),
    onReviewSavedWord: (String, Int) -> Unit = { _, _ -> },
    onRemoveSavedWord: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var learnerProfileDraft by remember(learnerProfile) { mutableStateOf(learnerProfile) }
    var confirmDeleteData by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()
    var geminiApiKeyDraft by remember { mutableStateOf("") }
    var hasGeminiApiKey by remember { mutableStateOf(false) }
    var geminiKeyBusy by remember { mutableStateOf(false) }
    var geminiKeyMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(context) {
        try {
            hasGeminiApiKey = withContext(Dispatchers.IO) { GeminiApiKeyStore.hasApiKey() }
        } catch (error: Exception) {
            geminiKeyMessage = error.localizedMessage ?: "Der gespeicherte API-Key konnte nicht gelesen werden."
        }
    }

    DsScreen(modifier = modifier) {
        DsScreenHeader(
            kicker = "Dein Sprachprofil",
            title = "Wo du gerade stehst.",
            subtitle = "Dein echtes Niveau aus bewerteten Antworten.",
            trailing = { StyleCrest(style = accentStyle) }
        )

        // Dein Niveau — evaluated proficiency only; never XP, minutes or completions
        if (proficiencyProfile.validScoredSkillCount == 0 &&
            proficiencyProfile.demonstratedCompetencies.isEmpty() &&
            proficiencyProfile.remainingWeaknesses.isEmpty()
        ) {
            DsCard {
                DsSectionHeader(title = "Dein Niveau")
                Text(
                    text = "Sobald dein Coach erste Antworten bewertet hat, erscheint hier dein echtes C1-Profil.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        } else {
            // Competence dashboard: one real bar per evaluated skill
            if (proficiencyProfile.demonstratedCompetencies.isNotEmpty()) {
                DsCard {
                    DsSectionHeader(title = "Sprachprofil")
                    // Visual anchor: weighted overall ring, then the per-skill bars
                    val competencies = proficiencyProfile.demonstratedCompetencies
                    val totalEvidence = competencies.sumOf { it.assessmentCount }
                    val overall = if (totalEvidence > 0) {
                        competencies.sumOf { it.averageScorePercent * it.assessmentCount } / totalEvidence
                    } else {
                        0
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                    ) {
                        MiniRing(
                            percent = overall,
                            color = palette.accentFor(DsMood.PRIMARY),
                            size = 64.dp,
                            strokeWidth = 5.dp,
                            centerText = "$overall"
                        )
                        Column {
                            Text(
                                text = "Gesamtniveau",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "$totalEvidence Belege · ${competencies.size} Kompetenzen",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(DsSpace.sm))
                    proficiencyProfile.demonstratedCompetencies
                        .sortedByDescending { it.averageScorePercent }
                        .take(5)
                        .forEach { comp ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = comp.skill.labelDe,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "${comp.averageScorePercent}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accentFor(DsMood.PRIMARY)
                                )
                            }
                            DsLinearProgress(
                                progress = (comp.averageScorePercent / 100f).coerceIn(0f, 1f),
                                mood = DsMood.PRIMARY
                            )
                        }
                }
            }
            if (proficiencyProfile.demonstratedCompetencies.isNotEmpty()) {
                DsCard {
                    DsSectionHeader(title = "Das kannst du schon")
                    // Label wraps instead of clipping; evidence as quiet caption
                    proficiencyProfile.demonstratedCompetencies.take(4).forEach { comp ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                        ) {
                            MiniRing(
                                percent = comp.averageScorePercent,
                                color = palette.accentFor(DsMood.PRIMARY),
                                size = 28.dp,
                                strokeWidth = 3.dp
                            )
                            Text(
                                text = comp.competencyLabelDe,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Ø ${comp.averageScorePercent}%",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentFor(DsMood.PRIMARY)
                            )
                        }
                        Text(
                            text = "${comp.assessmentCount} Belege",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                        Spacer(Modifier.height(DsSpace.sm))
                    }
                }
            }
            if (proficiencyProfile.remainingWeaknesses.isNotEmpty()) {
                DsCard {
                    DsSectionHeader(title = "Daran arbeitest du")
                    proficiencyProfile.remainingWeaknesses.take(3).forEach { weakness ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = weakness.pillar.titleDe,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            DsPill(
                                text = "${weakness.accuracyPercent}% · Stufe ${weakness.targetDifficultyTier}",
                                mood = DsMood.SECONDARY
                            )
                        }
                        DsLinearProgress(
                            progress = (weakness.mastery / 100f).coerceIn(0f, 1f),
                            mood = DsMood.PRIMARY
                        )
                        Text(
                            text = weakness.evidenceSummaryDe,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Rhythm + evaluated trend (Owner's approved Du enrichment)
        StreakCalendarCard(streakDays = streakDays, dailyActivity = dailyActivity)
        ProficiencyTrendCard(learningObservations = learningObservations)

        // Mein Wortschatz: personal saved senses. A separate list — these
        // words do NOT join the automatic lesson queue, saving creates no
        // mastery, ratings only reschedule practice.
        SavedWordsCard(
            savedWords = savedWords,
            onReview = onReviewSavedWord,
            onRemove = onRemoveSavedWord
        )

        // Einstellungen: everything below configures, nothing here is an insight
        DsSectionHeader(
            title = "Einstellungen",
            modifier = Modifier.padding(top = DsSpace.md)
        )

        // Dein Stil: accent swap only — no background/font/gradient changes
        DsCard {
            DsSectionHeader(title = "Dein Stil")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                AccentStyle.entries.forEach { style ->
                    StylePill(
                        style = style,
                        selected = accentStyle == style,
                        onClick = { onSelectAccentStyle(style) }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onThemeIconEnabledChange(!themeIconEnabled) }
                    .testTag("theme_icon_toggle_row")
                    .padding(vertical = DsSpace.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "App-Icon",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (themeIconError) "Das Icon konnte nicht gewechselt werden. Das Standard-Icon bleibt aktiv."
                        else "Dein Stil als App-Icon nutzen. Der Launcher braucht danach einen Moment zum Aktualisieren.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (themeIconError) palette.warningRed else palette.textSecondary
                    )
                }
                androidx.compose.material3.Switch(
                    checked = themeIconEnabled,
                    onCheckedChange = onThemeIconEnabledChange,
                    colors = androidx.compose.material3.SwitchDefaults.colors(
                        checkedThumbColor = palette.canvasBg,
                        checkedTrackColor = palette.primaryAccent,
                        uncheckedThumbColor = palette.textSecondary,
                        uncheckedTrackColor = palette.elevatedSurface,
                        uncheckedBorderColor = palette.borderStroke
                    )
                )
            }
        }

        DsCard {
            DsSectionHeader(title = "Optionaler Lernkontext")
            Text(
                text = "Bis zu 500 Zeichen, wird bei KI-Bewertungen an Gemini übermittelt.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            OutlinedTextField(
                value = learnerProfileDraft,
                onValueChange = { if (it.length <= 500) learnerProfileDraft = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4,
                label = { Text("Lernkontext") }
            )
            DsGlowButton(
                text = "Lernkontext speichern",
                onClick = { onSaveLearnerProfile(learnerProfileDraft) },
                enabled = learnerProfileDraft != learnerProfile
            )
        }

        DsCard {
            DsSectionHeader(title = "Gemini API")
            Text(
                text = "Firebase wird nicht verwendet. Dein persönlicher Gemini-Key wird verschlüsselt auf diesem Gerät gespeichert und direkt an Google gesendet. Abrechnung und Limits gelten für dein Google-Projekt.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            OutlinedTextField(
                value = geminiApiKeyDraft,
                onValueChange = { geminiApiKeyDraft = it.trim() },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                label = { Text(if (hasGeminiApiKey) "Neuen API-Key eingeben" else "Gemini API-Key") },
                enabled = !geminiKeyBusy
            )
            if (hasGeminiApiKey) {
                Text(
                    text = "Ein API-Key ist auf diesem Gerät gespeichert.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            geminiKeyMessage?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (it.startsWith("OK")) palette.accentFor(DsMood.SUCCESS) else palette.accentFor(DsMood.DANGER)
                )
            }
            DsGlowButton(
                text = if (geminiKeyBusy) "Bitte warten ..." else "API-Key speichern",
                onClick = {
                    coroutineScope.launch {
                        geminiKeyBusy = true
                        geminiKeyMessage = null
                        try {
                            withContext(Dispatchers.IO) {
                                GeminiApiKeyStore.saveApiKey(geminiApiKeyDraft)
                            }
                            hasGeminiApiKey = true
                            geminiApiKeyDraft = ""
                            geminiKeyMessage = "OK — API-Key sicher gespeichert."
                        } catch (error: Exception) {
                            geminiKeyMessage = error.localizedMessage ?: "Der API-Key konnte nicht gespeichert werden."
                        } finally {
                            geminiKeyBusy = false
                        }
                    }
                },
                enabled = !geminiKeyBusy && geminiApiKeyDraft.length >= 20
            )
            DsGhostAction(
                text = "Verbindung testen",
                onClick = {
                    coroutineScope.launch {
                        geminiKeyBusy = true
                        geminiKeyMessage = null
                        try {
                            GeminiApiClient.testConnection()
                            geminiKeyMessage = "OK — Gemini API-Verbindung funktioniert."
                        } catch (error: Exception) {
                            geminiKeyMessage = error.localizedMessage ?: "Gemini API-Verbindung fehlgeschlagen."
                        } finally {
                            geminiKeyBusy = false
                        }
                    }
                }
            )
            DsGhostAction(
                text = "Gespeicherten API-Key löschen",
                onClick = {
                    coroutineScope.launch {
                        try {
                            withContext(Dispatchers.IO) { GeminiApiKeyStore.clearApiKey() }
                            hasGeminiApiKey = false
                            geminiApiKeyDraft = ""
                            geminiKeyMessage = "OK — API-Key von diesem Gerät entfernt."
                        } catch (error: Exception) {
                            geminiKeyMessage = error.localizedMessage ?: "Der API-Key konnte nicht entfernt werden."
                        }
                    }
                }
            )
            DsGhostAction(
                text = "Eigenen Gemini-Key bei Google erstellen",
                onClick = { uriHandler.openUri("https://aistudio.google.com/app/apikey") }
            )
        }

        DsCard {
            DsSectionHeader(title = "Deine Zeit")
            Text(
                text = "Wie viel Zeit soll eine adaptive Session ungefähr dauern?",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                goalOptions.forEach { minutes ->
                    SelectablePill(
                        label = "$minutes min",
                        selected = dailyGoalMinutes == minutes,
                        palette = palette,
                        onClick = { onSelectGoal(minutes) }
                    )
                }
            }
        }

        DsCard {
            DsSectionHeader(title = "Themenkontext")
            Text(
                text = "Der Controller rotiert automatisch oder kann sich an einem Themenbereich orientieren.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                SelectablePill("Automatisch", isAutoRotateTrack, palette) { onSelectTrack(null) }
                ContextTrack.entries.forEach { track ->
                    SelectablePill(
                        label = track.shortLabel,
                        selected = !isAutoRotateTrack && selectedTrack == track,
                        palette = palette,
                        onClick = { onSelectTrack(track) }
                    )
                }
            }
        }

        if (trackScenes.isNotEmpty()) {
            DsCard {
                DsSectionHeader(title = "Szenen: ${selectedTrack.shortLabel}")
                Text(
                    text = "Hör die Gespräche an, tippe jedes Wort für die Bedeutung und sprich den Schlusssatz nach.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                trackScenes.forEach { (scenarioId, title) ->
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenStory(scenarioId) }
                            .padding(vertical = DsSpace.sm)
                            .testTag("profile_story_$scenarioId")
                    )
                }
            }
        }

        // Plumbing state: only visible when something is actually waiting
        if (pendingOfflineAssessmentCount > 0 || offlineAssessmentQueueError != null) {
            DsCard {
                DsSectionHeader(title = "Ausstehende KI-Bewertungen")
                Text(
                    text = "$pendingOfflineAssessmentCount Antwort(en) warten auf eine sichere KI-Bewertung. Sie beeinflussen deinen Lernstand erst nach erfolgreicher Bewertung.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                offlineAssessmentQueueError?.let {
                    Text(it, color = palette.accentFor(DsMood.DANGER), style = MaterialTheme.typography.bodySmall)
                }
                if (pendingOfflineAssessmentCount > 0) {
                    DsGlowButton(
                        text = "Bewertungen erneut versuchen",
                        onClick = onRetryOfflineAssessments
                    )
                }
            }
        }

        DsCard {
            DsSectionHeader(title = "Deine Interessen")
            Text(
                text = "Empfehlungen rücken Themen, die dich interessieren, nach vorn. Du musst keine Inhalte selbst auswählen.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                interestTopics.forEach { topic ->
                    SelectablePill(
                        label = topic,
                        selected = topic in selectedInterests,
                        palette = palette,
                        onClick = { onToggleInterest(topic) }
                    )
                }
            }
        }

        DsCard {
            DsSectionHeader(title = "Daten auf diesem Gerät")
            Text(
                text = "Löscht Lernverlauf, Bewertungen, generierte Inhalte, Aufnahmen, Cache und gespeicherte Interessen von diesem Gerät. Die Aktion kann nicht rückgängig gemacht werden.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            learnerDataDeletionError?.let {
                Text(it, color = palette.accentFor(DsMood.DANGER), style = MaterialTheme.typography.bodySmall)
            }
            DsGlowButton(
                text = "Alle Lerndaten löschen",
                onClick = { confirmDeleteData = true },
                mood = DsMood.DANGER
            )
        }

        DsCard(modifier = Modifier.testTag("settings_sources_licenses")) {
            DsSectionHeader(title = "Quellen & Lizenzen")
            Text(
                text = "Deine Inhalte kommen direkt von deutschsprachigen Quellen — Artikel, Podcasts und Grafiken der jeweiligen Anbieter.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Text(
                text = "Bildmaterial ist das Originalbild des jeweiligen Beitrags: es wird direkt vom Anbieter geladen, immer mit „Bild: <Anbieter>“ ausgewiesen, und die Rechte bleiben beim Anbieter. Keine Stockfotos.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            val attributions = remember { GermanLearningResourceDiscovery.sourceAttributions(context) }
            attributions.forEach { entry ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        entry.name,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    entry.roleDe?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = palette.primaryAccent)
                    }
                    Text(
                        entry.accessNoteDe,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        if (confirmDeleteData) {
            AlertDialog(
                onDismissRequest = { confirmDeleteData = false },
                title = { Text("Alle Lerndaten löschen?") },
                text = { Text("Bewertungen, Fortschritt, generierte Inhalte und gespeicherte Aufnahmen werden dauerhaft entfernt.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmDeleteData = false
                            onDeleteAllLearnerData()
                        }
                    ) {
                        Text("Löschen")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDeleteData = false }) {
                        Text("Abbrechen")
                    }
                }
            )
        }
    }
}



@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedWordsCard(
    savedWords: List<SavedWordReviewItem>,
    onReview: (String, Int) -> Unit,
    onRemove: (String) -> Unit
) {
    val palette = LocalVibePalette.current
    val now = System.currentTimeMillis()
    val dueCount = savedWords.count { it.nextReviewAt == null || it.nextReviewAt <= now }
    DsCard {
        DsSectionHeader(
            title = "Mein Wortschatz",
            trailing = {
                if (savedWords.isNotEmpty()) {
                    val totalLabel = if (savedWords.size == 1) "1 Wort" else "${savedWords.size} Wörter"
                    Text(
                        text = if (dueCount > 0) "$dueCount fällig" else totalLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (dueCount > 0) {
                            palette.accentFor(DsMood.PRIMARY)
                        } else {
                            palette.textSecondary
                        }
                    )
                }
            }
        )
        if (savedWords.isEmpty()) {
            Text(
                text = "Tippe beim Lesen oder Hören ein Wort an und speichere seine Erklärung – hier sammelt sich dein persönlicher Wortschatz.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        } else {
            savedWords.take(5).forEach { item ->
                val isDue = item.nextReviewAt == null || item.nextReviewAt <= now
                var expanded by remember(item.word.id) { mutableStateOf(false) }
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = item.word.lemma,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = item.word.translation,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accentFor(DsMood.PRIMARY)
                            )
                            if (item.word.registerDe.isNotBlank() || item.word.provenance.isNotBlank()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(DsSpace.xs),
                                    verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                                ) {
                                    if (item.word.registerDe.isNotBlank()) {
                                        DsPill(text = item.word.registerDe, mood = DsMood.NEUTRAL)
                                    }
                                    if (item.word.provenance.isNotBlank()) {
                                        DsPill(text = "KI-generiert", mood = DsMood.GOLD)
                                    }
                                }
                            }
                            if (item.word.meaningDe.isNotBlank()) {
                                Text(
                                    text = item.word.meaningDe,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary
                                )
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onRemove(item.word.id) }
                                .padding(horizontal = DsSpace.sm)
                        ) {
                            Text(
                                text = "Entfernen",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    if (item.word.exampleDe.isNotBlank() || item.word.contextSentence.isNotBlank() || item.word.sourceTitle.isNotBlank()) {
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { expanded = !expanded }
                                .padding(horizontal = DsSpace.xs)
                        ) {
                            Text(
                                text = if (expanded) "Beispiel & Kontext ausblenden" else "Beispiel & Kontext zeigen",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.secondaryAccent
                            )
                        }
                        if (expanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.elevatedSurface)
                                    .padding(DsSpace.sm),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (item.word.exampleDe.isNotBlank()) {
                                    Text(
                                        text = "Beispiel: ${item.word.exampleDe}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary
                                    )
                                }
                                if (item.word.contextSentence.isNotBlank()) {
                                    Text(
                                        text = "Fundstelle: „${item.word.contextSentence}“",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                                if (item.word.sourceTitle.isNotBlank()) {
                                    Text(
                                        text = "Quelle: ${item.word.sourceTitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (isDue) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                            verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                        ) {
                            listOf(1 to "Nochmal", 2 to "Schwer", 3 to "Gut", 4 to "Leicht").forEach { (quality, label) ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .border(1.dp, palette.borderStroke, RoundedCornerShape(50))
                                        .clickable { onReview(item.word.id, quality) }
                                        .padding(horizontal = DsSpace.md, vertical = DsSpace.xs)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (savedWords.size > 5) {
                Text(
                    text = "+${savedWords.size - 5} weitere in deiner Liste",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
        }
    }
}

@Composable
private fun StylePill(
    style: AccentStyle,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalVibePalette.current
    val dotColor = style.accent ?: palette.primaryAccent
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) palette.elevatedSurface else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) dotColor else palette.borderStroke,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = DsSpace.md, vertical = DsSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = style.labelDe,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (selected) palette.textPrimary else palette.textSecondary
        )
    }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    palette: VibePalette,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp),
        color = if (selected) palette.primaryAccent else palette.elevatedSurface,
        border = BorderStroke(1.dp, if (selected) palette.primaryAccent else palette.borderStroke)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) palette.onPrimaryAccent else palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
