package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.ai.GeminiApiClient
import com.example.ai.GeminiApiKeyStore
import com.example.domain.engine.ProficiencyProfileSnapshot
import com.example.domain.model.ContextTrack
import com.example.ui.components.VibeSignatureMark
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
import com.example.ui.theme.AppVibeTheme
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.VibePalette
import com.example.ui.theme.contentColorOnAccent
import com.example.ui.theme.paletteForVibe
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
 * All behavior (Gemini key storage, theme/track/goal selection, data deletion)
 * is unchanged; only the presentation moved to ds primitives.
 */
@Composable
fun ProfileScreen(
    selectedTheme: AppVibeTheme,
    dailyGoalMinutes: Int,
    selectedTrack: ContextTrack,
    isAutoRotateTrack: Boolean,
    selectedInterests: Set<String>,
    proficiencyProfile: ProficiencyProfileSnapshot,
    learnerProfile: String,
    learnerDataDeletionError: String?,
    pendingOfflineAssessmentCount: Int,
    offlineAssessmentQueueError: String?,
    onSelectTheme: (AppVibeTheme) -> Unit,
    onSelectGoal: (Int) -> Unit,
    onSelectTrack: (ContextTrack?) -> Unit,
    onToggleInterest: (String) -> Unit,
    onSaveLearnerProfile: (String) -> Unit,
    onRetryOfflineAssessments: () -> Unit,
    onDeleteAllLearnerData: () -> Unit,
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
            kicker = "Dein Studio",
            title = "Du",
            subtitle = "Dein echtes Niveau, dein Stil, dein Rhythmus."
        )

        // Dein Niveau — evaluated proficiency only; never XP, minutes or completions
        if (proficiencyProfile.validScoredSkillCount == 0 &&
            proficiencyProfile.demonstratedCompetencies.isEmpty() &&
            proficiencyProfile.remainingWeaknesses.isEmpty()
        ) {
            DsCard {
                DsSectionHeader(title = "Dein Niveau")
                Text(
                    text = "Noch keine belastbaren Ergebnisse. Sobald dein Coach erste Antworten bewertet hat, erscheint hier dein echtes C1-Profil.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        } else {
            if (proficiencyProfile.demonstratedCompetencies.isNotEmpty()) {
                DsCard {
                    DsSectionHeader(title = "Das kannst du schon")
                    proficiencyProfile.demonstratedCompetencies.take(4).forEach { comp ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                        ) {
                            Text(
                                text = comp.competencyLabelDe,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            DsPill(
                                text = "Ø ${comp.averageScorePercent}% · ${comp.assessmentCount} Belege",
                                mood = DsMood.SUCCESS
                            )
                        }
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
                            color = palette.textSecondary
                        )
                    }
                }
            }
            if (proficiencyProfile.retiredErrorPatterns.isNotEmpty()) {
                DsCard {
                    DsSectionHeader(title = "Überwundene Stolpersteine")
                    proficiencyProfile.retiredErrorPatterns.take(3).forEach { retired ->
                        Text(
                            text = "„${retired.wrongExample}“ → „${retired.correctForm}“",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        DsCard {
            DsSectionHeader(title = "Optionaler Lernkontext")
            Text(
                text = "Optional, bis zu 500 Zeichen. Dieser Text wird bei KI-Bewertungen an Gemini übermittelt. Standardmäßig werden keine persönlichen Angaben angenommen.",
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
            DsSectionHeader(title = "Dein Theme")
            Text(
                text = "Vier eigenständige Studios — mit eigener Lichtstimmung, Akzentfarbe und Cockpit-Charakter.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
            ) {
                AppVibeTheme.entries.forEach { theme ->
                    ThemePreviewCard(
                        theme = theme,
                        selected = theme == selectedTheme,
                        onSelect = { onSelectTheme(theme) }
                    )
                }
            }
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

        DsCard {
            DsSectionHeader(title = "Ausstehende KI-Bewertungen")
            Text(
                text = if (pendingOfflineAssessmentCount == 0) {
                    "Keine lokal gespeicherten Antworten warten auf eine Bewertung."
                } else {
                    "$pendingOfflineAssessmentCount Antwort(en) warten auf eine sichere KI-Bewertung. Sie beeinflussen deinen Lernstand erst nach erfolgreicher Bewertung."
                },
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

@Composable
private fun ThemePreviewCard(
    theme: AppVibeTheme,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val preview = paletteForVibe(theme)
    Surface(
        modifier = Modifier.width(220.dp).clickable(onClick = onSelect),
        shape = RoundedCornerShape(preview.visualStyle.largeRadiusDp.dp),
        color = preview.cardSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) preview.primaryAccent else preview.borderStroke
        )
    ) {
        Column {
            Box(
                modifier = Modifier.fillMaxWidth().height(126.dp),
                contentAlignment = Alignment.TopEnd
            ) {
                Image(
                    painter = painterResource(preview.heroDrawableRes),
                    contentDescription = "${theme.displayName} Vorschau",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(126.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, preview.imprintStageBg.copy(alpha = 0.88f))
                            )
                        )
                )
                VibeSignatureMark(
                    theme = theme,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .width(70.dp)
                        .height(50.dp),
                    opacity = 0.9f
                )
                if (selected) {
                    Box(
                        modifier = Modifier
                            .padding(9.dp)
                            .size(25.dp)
                            .clip(CircleShape)
                            .background(preview.primaryAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Ausgewählt",
                            tint = contentColorOnAccent(preview.primaryAccent),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(preview.primaryAccent, preview.secondaryAccent, preview.goldAccent).forEach { color ->
                        Box(
                            modifier = Modifier.size(8.dp).clip(CircleShape).background(color)
                        )
                    }
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = theme.badgeTag,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = theme.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = preview.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = theme.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = preview.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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
