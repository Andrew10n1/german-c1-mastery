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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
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
import com.example.domain.model.ContextTrack
import com.example.ui.components.VibeSignatureMark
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

@Composable
fun ProfileScreen(
    selectedTheme: AppVibeTheme,
    dailyGoalMinutes: Int,
    selectedTrack: ContextTrack,
    isAutoRotateTrack: Boolean,
    selectedInterests: Set<String>,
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "DEIN STUDIO",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryAccent
            )
            Text(
                text = "Dein Stil. Dein Rhythmus.",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Text(
                text = "Persönliche Einstellungen bleiben bei dir und ändern nicht, wie Fortschritt gemessen wird.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }

        SettingsSection(title = "OPTIONALER LERNKONTEXT", palette = palette) {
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
            Button(
                onClick = { onSaveLearnerProfile(learnerProfileDraft) },
                enabled = learnerProfileDraft != learnerProfile,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Lernkontext speichern")
            }
        }

        SettingsSection(title = "GEMINI API", palette = palette) {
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
                    color = if (it.startsWith("OK")) palette.primaryAccent else MaterialTheme.colorScheme.error
                )
            }
            Button(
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
                enabled = !geminiKeyBusy && geminiApiKeyDraft.length >= 20,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (geminiKeyBusy) "Bitte warten ..." else "API-Key speichern")
            }
            OutlinedButton(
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
                },
                enabled = !geminiKeyBusy && hasGeminiApiKey,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Verbindung testen")
            }
            TextButton(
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
                },
                enabled = !geminiKeyBusy && hasGeminiApiKey,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Gespeicherten API-Key löschen")
            }
            TextButton(
                onClick = { uriHandler.openUri("https://aistudio.google.com/app/apikey") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Eigenen Gemini-Key bei Google erstellen")
            }
        }

        SettingsSection(title = "DEIN THEME", palette = palette) {
            Text(
                text = "Vier eigenständige Studios — mit eigener Lichtstimmung, Akzentfarbe und Cockpit-Charakter.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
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

        SettingsSection(title = "DEINE ZEIT", palette = palette) {
            Text(
                text = "Wie viel Zeit soll eine adaptive Session ungefähr dauern?",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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

        SettingsSection(title = "THEMENKONTEXT", palette = palette) {
            Text(
                text = "Der Controller rotiert automatisch oder kann sich an einem Themenbereich orientieren.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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

        SettingsSection(title = "AUSSTEHENDE KI-BEWERTUNGEN", palette = palette) {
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
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            if (pendingOfflineAssessmentCount > 0) {
                Button(
                    onClick = onRetryOfflineAssessments,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Bewertungen erneut versuchen")
                }
            }
        }

        SettingsSection(title = "DEINE INTERESSEN", palette = palette) {
            Text(
                text = "Empfehlungen rücken Themen, die dich interessieren, nach vorn. Du musst keine Inhalte selbst auswählen.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                interestTopics.forEach { topic ->
                    SelectablePill(
                        label = topic,
                        selected = topic in selectedInterests,
                        palette = palette,
                        onClick = { onToggleInterest(topic) }
                    )
                }

                SettingsSection(title = "DATEN AUF DIESEM GERÄT", palette = palette) {
                    Text(
                        text = "Löscht Lernverlauf, Bewertungen, generierte Inhalte, Aufnahmen, Cache und gespeicherte Interessen von diesem Gerät. Die Aktion kann nicht rückgängig gemacht werden.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    learnerDataDeletionError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                    Button(
                        onClick = { confirmDeleteData = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Alle Lerndaten löschen")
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
}

@Composable
private fun SettingsSection(
    title: String,
    palette: VibePalette,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.borderStroke)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.secondaryAccent
            )
            content()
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
