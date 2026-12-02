package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.ai.GeminiApiClient
import com.example.ai.GeminiApiKeyStore
import com.example.data.local.SavedWordReviewItem
import com.example.ui.theme.AccentStyle
import com.example.ui.theme.StyleCrest
import com.example.domain.model.ContextTrack
import com.example.ui.ds.DsShape
import com.example.ui.components.DsGoalKnob
import com.example.ui.components.DsTopicInterestCard
import com.example.ui.components.visuallearning.MascotTyping
import com.example.diagnostics.CrashCapture
import com.example.diagnostics.FunnelLog
import java.io.File
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.VibePalette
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
 *
 * 29 Nov 2026 (§09): the screen is a personal archive, progressively
 * revealed — journey + saved words open; collection + settings start
 * closed and reveal on tap (move 11).
 */
@Composable
fun ProfileScreen(
    dailyGoalMinutes: Int,
    selectedTrack: ContextTrack,
    isAutoRotateTrack: Boolean,
    selectedInterests: Set<String>,
    learnerProfile: String,
    learnerDataDeletionError: String?,
    pendingOfflineAssessmentCount: Int,
    offlineAssessmentQueueError: String?,
    isRetryingOfflineAssessments: Boolean = false,
    onSelectGoal: (Int) -> Unit,
    onSelectTrack: (ContextTrack?) -> Unit,
    /** (scenarioId, title) of the selected track's story scenes. */
    trackScenes: List<Pair<String, String>> = emptyList(),
    onOpenStory: (String) -> Unit = {},
    /** §47.10: library areas — Wortschatz, Lesezeichen, Verlauf, Notizen, Wiederholung. */
    onOpenLibraryArea: (String) -> Unit = {},
    onOpenProgress: () -> Unit = {},
    onToggleInterest: (String) -> Unit,
    onSaveLearnerProfile: (String) -> Unit,
    onRetryOfflineAssessments: () -> Unit,
    onDeleteAllLearnerData: () -> Unit,
    accentStyle: AccentStyle = AccentStyle.DEFAULT,
    onSelectAccentStyle: (AccentStyle) -> Unit = {},
    themeIconEnabled: Boolean = false,
    themeIconError: Boolean = false,
    onThemeIconEnabledChange: (Boolean) -> Unit = {},
    onSelectThemeMode: (com.example.ui.theme.ThemeMode) -> Unit = {},
    savedWords: List<SavedWordReviewItem> = emptyList(),
    onReviewSavedWord: (String, Int) -> Unit = { _, _ -> },
    onRemoveSavedWord: (String) -> Unit = {},
    audioSpeed: Float = 1.0f,
    onSelectAudioSpeed: (Float) -> Unit = {},
    feedbackIntensity: String = "Ausgewogen",
    onSelectFeedbackIntensity: (String) -> Unit = {},
    speakingIntensity: String = "Ausgewogen",
    onSelectSpeakingIntensity: (String) -> Unit = {},
    reviewFrequencyDays: Int = 1,
    onSelectReviewFrequencyDays: (Int) -> Unit = {},
    preferredFormats: Set<String> = setOf("Story", "Infografik", "Medien"),
    onTogglePreferredFormat: (String) -> Unit = {},
    saveRecordingsLocally: Boolean = true,
    onToggleSaveRecordingsLocally: (Boolean) -> Unit = {},
    voiceRecordingConsent: Boolean = false,
    onToggleVoiceRecordingConsent: (Boolean) -> Unit = {},
    remindersEnabled: Boolean = true,
    onToggleRemindersEnabled: (Boolean) -> Unit = {},
    reminderHour: Int = 19,
    onSelectReminderHour: (Int) -> Unit = {},
    quietHoursStart: Int = 22,
    quietHoursEnd: Int = 7,
    onSetQuietHours: (Int, Int) -> Unit = { _, _ -> },
    onOpenLegal: (String) -> Unit = {},
    premiumUnlocked: Boolean = false,
    onOpenPaywall: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = daylightNightPalette(LocalVibePalette.current)
    // (Bug scan S-09, 29 Nov 2026.) The draft used to be keyed on the very
    // value it edits — any upstream re-emission reset the text mid-edit.
    // The draft is seeded once and only re-seeded when the upstream value
    // changes while the draft still holds the previous upstream value
    // (i.e. the user has not edited it); an edited draft is never clobbered.
    var learnerProfileDraft by remember { mutableStateOf(learnerProfile) }
    var lastSeenLearnerProfile by remember { mutableStateOf(learnerProfile) }
    if (learnerProfile != lastSeenLearnerProfile) {
        if (learnerProfileDraft == lastSeenLearnerProfile) learnerProfileDraft = learnerProfile
        lastSeenLearnerProfile = learnerProfile
    }
    var confirmDeleteData by remember { mutableStateOf(false) }
    // 29 Nov 2026 (AI-report): in-app report for AI-generated content (Play).
    var showAiReportDialog by remember { mutableStateOf(false) }
    // 30 Nov 2026: progression reporting now has one home in Fortschritt.
    // Profile stays an identity, vocabulary and preferences archive; the
    // explicit progress link above opens the canonical report. The
    // collection and settings reveal in order and start closed, so
    // configuration never dominates the screen.
    var libraryExpanded by remember { mutableStateOf(false) }
    var settingsExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onToggleRemindersEnabled(true)
    }
    val coroutineScope = rememberCoroutineScope()
    var geminiApiKeyDraft by remember { mutableStateOf("") }
    var hasGeminiApiKey by remember { mutableStateOf(false) }
    var geminiKeyBusy by remember { mutableStateOf(false) }
    var geminiKeyMessage by remember { mutableStateOf<String?>(null) }
    // S-09, same pattern as the profile draft — and with independent
    // tracking per field, so changing the start hour no longer resets the
    // end-hour draft (and vice versa).
    var quietHoursStartDraft by remember { mutableStateOf(quietHoursStart) }
    var quietHoursEndDraft by remember { mutableStateOf(quietHoursEnd) }
    var lastSeenQuietHoursStart by remember { mutableStateOf(quietHoursStart) }
    var lastSeenQuietHoursEnd by remember { mutableStateOf(quietHoursEnd) }
    if (quietHoursStart != lastSeenQuietHoursStart) {
        if (quietHoursStartDraft == lastSeenQuietHoursStart) quietHoursStartDraft = quietHoursStart
        lastSeenQuietHoursStart = quietHoursStart
    }
    if (quietHoursEnd != lastSeenQuietHoursEnd) {
        if (quietHoursEndDraft == lastSeenQuietHoursEnd) quietHoursEndDraft = quietHoursEnd
        lastSeenQuietHoursEnd = quietHoursEnd
    }

    LaunchedEffect(context) {
        try {
            hasGeminiApiKey = withContext(Dispatchers.IO) { GeminiApiKeyStore.hasApiKey() }
        } catch (error: Exception) {
            geminiKeyMessage = error.localizedMessage ?: "Der gespeicherte API-Key konnte nicht gelesen werden."
        }
    }

    DaylightProfilePage(modifier = modifier) {
        // 29 Nov 2026 (lane W6b): the decorative auroraWash behind the header
        // is deleted (§4.2). Profil is the quietest screen in the app (§3.6);
        // the header leads plain.
        DaylightProfileHeader(
            kicker = "Profil",
            title = "Dein Profil.",
            subtitle = "Ziele, Stil und Einstellungen.",
            trailing = { StyleCrest(style = accentStyle) }
        )

        DsGhostAction(
            text = "Fortschritt ansehen",
            onClick = onOpenProgress,
            modifier = Modifier.fillMaxWidth().testTag("profile_open_progress_btn")
        )

        // Mein Wortschatz: personal saved senses. A separate list — these
        // words do NOT join the automatic lesson queue, saving creates no
        // mastery, ratings only reschedule practice.
        SavedWordsCard(
            savedWords = savedWords,
            onReview = onReviewSavedWord,
            onRemove = onRemoveSavedWord
        )

        // §47.10: My learning library — distinct from settings below.
        // 29 Nov 2026 (lane W6b): the 2×2 photo-tile grid is deleted (§1.6 — a
        // grid of equal cards with 64dp catalogue thumbnails is the composition
        // this directive removes). The library is a quiet list of four entries
        // on the quietest screen in the app; each entry opens its area.
        // 29 Nov 2026 (§09, move 11): the collection reveals on tap —
        // the whole header row is the toggle (48 dp min touch height,
        // like LibraryRow); the chevron shows the state. The rows below
        // are unchanged navigation, only gated on the toggle.
        DaylightSectionHeader(
            title = "Meine Bibliothek",
            modifier = Modifier
                .padding(top = DsSpace.md)
                .heightIn(min = 48.dp)
                .clickable { libraryExpanded = !libraryExpanded }
                .testTag("archive_library_toggle"),
            trailing = { ArchiveChevron(expanded = libraryExpanded) }
        )
        if (libraryExpanded) {
            listOf(
                LibraryArea("Wortschatz", "${savedWords.size} gespeichert"),
                // 2 Dec 2026 (Instinct, Andrew 11:04): "Verlauf" and "Meine Notizen" are
                // removed. Fortschritt already opens from the top of Profil and from
                // Coach, and the app has no notes feature or storage.
                LibraryArea("Wiederholung", "Geplante Wiederholungen")
            ).forEachIndexed { index, area ->
                // 29 Nov 2026 (visual-first de-text): true divider-separated
                // rows instead of centred ghost actions — no card chrome.
                if (index > 0) HorizontalDivider(color = palette.borderStroke, thickness = 1.dp)
                LibraryRow(area = area, onClick = { onOpenLibraryArea(area.label) })
            }
        }

        // Plumbing state: only visible when something is actually waiting
        if (pendingOfflineAssessmentCount > 0 || offlineAssessmentQueueError != null) {
            DaylightCard {
                DaylightSectionHeader(title = "Ausstehende KI-Bewertungen")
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
                        text = if (isRetryingOfflineAssessments) "Wird erneut versucht …" else "Bewertungen erneut versuchen",
                        onClick = onRetryOfflineAssessments,
                        enabled = !isRetryingOfflineAssessments
                    )
                }
            }
        }

        // Einstellungen: everything below configures, nothing here is an insight.
        // 29 Nov 2026 (§09, move 11): settings sit at the bottom, quiet —
        // they start closed and reveal on tap, so they never dominate the
        // screen. The conditional "Ausstehende KI-Bewertungen" card above
        // stays outside this toggle: it is an alert, not a setting.
        DaylightSectionHeader(
            title = "Einstellungen",
            modifier = Modifier
                .padding(top = DsSpace.md)
                .heightIn(min = 48.dp)
                .clickable { settingsExpanded = !settingsExpanded }
                .testTag("archive_settings_toggle"),
            trailing = { ArchiveChevron(expanded = settingsExpanded) }
        )

        if (settingsExpanded) {
            // Dein Stil: accent swap only — no background/font/gradient changes
            DaylightCard {
                DaylightSectionHeader(title = "Dein Stil")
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
                // Appearance: the app is dark-only by design; no theme switcher (§47.13).
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp))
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

            DaylightCard {
                DaylightSectionHeader(title = "Optionaler Lernkontext")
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

            DaylightCard {
                DaylightSectionHeader(title = "Gemini API")
                // 29 Nov 2026 (visual-first de-text): one short line — the
                // storage fact. The Firebase/billing sentences were cut here;
                // restore them if the key-cost note is wanted back.
                Text(
                    text = "Dein persönlicher Gemini-Key wird verschlüsselt auf diesem Gerät gespeichert und direkt an Google gesendet.",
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
                        // (Bug scan A-16, 29 Nov 2026.) The busy flag was set
                        // but never guarded the tap: rapid taps launched
                        // concurrent testConnection() calls racing to write the
                        // status line. A tap while a test is running is a no-op.
                        // (Guarded in onClick rather than via an enabled param:
                        // DsGhostAction's params were not verified in this lane.)
                        if (!geminiKeyBusy) {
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
                    }
                )
                DsGhostAction(
                    text = "Gespeicherten API-Key löschen",
                    onClick = {
                        // N-A-12: the clear is an async DataStore write; without
                        // this guard a double tap started a second coroutine and
                        // both reset the key state / messages.
                        if (!geminiKeyBusy) {
                            geminiKeyBusy = true
                            coroutineScope.launch {
                                try {
                                    withContext(Dispatchers.IO) { GeminiApiKeyStore.clearApiKey() }
                                    hasGeminiApiKey = false
                                    geminiApiKeyDraft = ""
                                    geminiKeyMessage = "OK — API-Key von diesem Gerät entfernt."
                                } catch (error: Exception) {
                                    geminiKeyMessage = error.localizedMessage ?: "Der API-Key konnte nicht entfernt werden."
                                } finally {
                                    geminiKeyBusy = false
                                }
                            }
                        }
                    }
                )
                DsGhostAction(
                    text = "Eigenen Gemini-Key bei Google erstellen",
                    onClick = { uriHandler.openUri("https://aistudio.google.com/app/apikey") }
                )
            }

            DaylightCard {
                DaylightSectionHeader(title = "Klang der Bühne")
                val soundMuted by com.example.ui.sound.FocusStageSoundManager.muted
                    .collectAsState(initial = false)
                Text(
                    text = if (soundMuted) {
                        "Klang und Vibration aus. Die Lektionen selbst (Audio, Stimmen) bleiben unverändert."
                    } else {
                        "Leise Bestätigungen, Phasen-Ticks und Welt-Ambiente begleiten die Sitzung."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                SelectablePill(
                    label = if (soundMuted) "Stumm — wieder einschalten" else "Stumm schalten",
                    selected = false,
                    palette = palette,
                    onClick = {
                        com.example.ui.sound.FocusStageSoundManager.setMuted(context, !soundMuted)
                    }
                )
            }

            DaylightCard {
                DaylightSectionHeader(title = "Deine Zeit")
                Text(
                    text = "Wie viel Zeit soll eine adaptive Session ungefähr dauern?",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                DsGoalKnob(
                    options = goalOptions,
                    selectedIndex = goalOptions.indexOf(dailyGoalMinutes).coerceAtLeast(0),
                    onSelect = onSelectGoal,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = DsSpace.md)
                )
            }

            DaylightCard {
                DaylightSectionHeader(title = "Lerneinstellungen")
                Text(
                    text = "Passe Intensität, Taktung und Medienformate an (§25.2).",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )

                Text(
                    text = "Audio-Tempo (${String.format(java.util.Locale.US, "%.2f", audioSpeed)}×)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    listOf(0.85f to "0.85×", 1.0f to "1.0×", 1.15f to "1.15×", 1.30f to "1.30×").forEach { (speed, label) ->
                        SelectablePill(
                            label = label,
                            selected = kotlin.math.abs(audioSpeed - speed) < 0.05f,
                            palette = palette,
                            onClick = { onSelectAudioSpeed(speed) }
                        )
                    }
                }

                Text(
                    text = "Feedback-Intensität",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    listOf("Kompakt", "Ausgewogen", "Rigoros").forEach { intensity ->
                        SelectablePill(
                            label = intensity,
                            selected = feedbackIntensity.equals(intensity, ignoreCase = true),
                            palette = palette,
                            onClick = { onSelectFeedbackIntensity(intensity) }
                        )
                    }
                }

                Text(
                    text = "Sprech-Fokus",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    listOf("Niedrig", "Ausgewogen", "Fokus Sprechen").forEach { intensity ->
                        SelectablePill(
                            label = intensity,
                            selected = speakingIntensity.equals(intensity, ignoreCase = true),
                            palette = palette,
                            onClick = { onSelectSpeakingIntensity(intensity) }
                        )
                    }
                }

                Text(
                    text = "Wiederholungs-Taktung",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    listOf(1 to "Täglich", 2 to "Alle 2 Tage", 7 to "Wöchentlich").forEach { (days, label) ->
                        SelectablePill(
                            label = label,
                            selected = reviewFrequencyDays == days,
                            palette = palette,
                            onClick = { onSelectReviewFrequencyDays(days) }
                        )
                    }
                }

                Text(
                    text = "Bevorzugte Formate",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    listOf("Story" to "Geschichten", "Infografik" to "Infografiken", "Medien" to "Echte Medien").forEach { (fmt, label) ->
                        SelectablePill(
                            label = label,
                            selected = fmt in preferredFormats,
                            palette = palette,
                            onClick = { onTogglePreferredFormat(fmt) }
                        )
                    }
                }
            }

            DaylightCard {
                DaylightSectionHeader(title = "Lern-Erinnerungen (§31)")
                Text(
                    text = "Tägliche Impulse ohne Druck, abgestimmt auf deine Ruhezeiten.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tägliche Erinnerung",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (remindersEnabled) "Aktiviert" else "Pausiert",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    SelectablePill(
                        label = if (remindersEnabled) "Aktiv" else "Pausiert",
                        selected = remindersEnabled,
                        palette = palette,
                        onClick = {
                            val enabling = !remindersEnabled
                            if (enabling &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onToggleRemindersEnabled(enabling)
                            }
                        }
                    )
                }
                if (remindersEnabled) {
                    Spacer(Modifier.height(DsSpace.xs))
                    Text(
                        text = "Uhrzeit",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        listOf(8 to "08:00", 12 to "12:00", 18 to "18:00", 19 to "19:00", 20 to "20:00").forEach { (h, label) ->
                            SelectablePill(
                                label = label,
                                selected = reminderHour == h,
                                palette = palette,
                                onClick = { onSelectReminderHour(h) }
                            )
                        }
                    }
                    Spacer(Modifier.height(DsSpace.xs))
                    Text(
                        text = "Ruhezeiten (keine Mitteilungen)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        listOf(22 to "22:00", 23 to "23:00", 0 to "00:00", 1 to "01:00", 6 to "06:00", 7 to "07:00").forEach { (h, label) ->
                            SelectablePill(
                                label = label,
                                selected = quietHoursStartDraft == h,
                                palette = palette,
                                onClick = {
                                    quietHoursStartDraft = h
                                    onSetQuietHours(h, quietHoursEndDraft)
                                }
                            )
                        }
                        Text(
                            text = "bis",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        listOf(6 to "06:00", 7 to "07:00", 8 to "08:00", 9 to "09:00", 10 to "10:00").forEach { (h, label) ->
                            SelectablePill(
                                label = label,
                                selected = quietHoursEndDraft == h,
                                palette = palette,
                                onClick = {
                                    quietHoursEndDraft = h
                                    onSetQuietHours(quietHoursStartDraft, h)
                                }
                            )
                        }
                    }
                    Text(
                        text = "${String.format(java.util.Locale.US, "%02d:00", quietHoursStartDraft)} – ${String.format(java.util.Locale.US, "%02d:00", quietHoursEndDraft)} aktiv",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }

            DaylightCard {
                DaylightSectionHeader(title = "Themenkontext")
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
                DaylightCard {
                    DaylightSectionHeader(title = "Szenen: ${selectedTrack.shortLabel}")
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

            DaylightCard {
                DaylightSectionHeader(title = "Deine Interessen")
                Text(
                    text = "Empfehlungen rücken Themen, die dich interessieren, nach vorn.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    interestTopics.forEach { topic ->
                        DsTopicInterestCard(
                            topic = topic,
                            selected = topic in selectedInterests,
                            palette = palette,
                            onClick = { onToggleInterest(topic) }
                        )
                    }
                }
                Text(
                    text = "Ausgewählt: ${selectedInterests.size} von ${interestTopics.size} Themen",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(top = DsSpace.xs)
                )
            }

            DaylightCard {
                DaylightSectionHeader(title = "Premium")
                Text(
                    text = if (premiumUnlocked) "Premium ist aktiv — vielen Dank!" else
                        "Alle Lektionen und Trainer freischalten.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                if (!premiumUnlocked) {
                    DsGhostAction(text = "Premium entdecken", onClick = onOpenPaywall)
                }
            }

            DaylightCard {
                DaylightSectionHeader(title = "Rechtliches")
                Text(
                    text = "Datenschutzerklärung, Impressum, Nutzungsbedingungen und Bildnachweise. Hier kannst du auch unangemessene KI-Inhalte melden.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                DsGhostAction(text = "Datenschutzerklärung", onClick = { onOpenLegal("privacy") })
                DsGhostAction(text = "Impressum", onClick = { onOpenLegal("imprint") })
                DsGhostAction(text = "Nutzungsbedingungen", onClick = { onOpenLegal("terms") })
                DsGhostAction(text = "Bildnachweise", onClick = { onOpenLegal("credits") })
                DsGhostAction(text = "KI-Inhalte melden", onClick = { showAiReportDialog = true })
            }

            if (showAiReportDialog) {
                AiContentReportDialog(onDismiss = { showAiReportDialog = false })
            }

            DaylightCard {
                DaylightSectionHeader(title = "Datenschutz")
                Text(
                    text = "Einstellungen für lokale Speicherung und Sprachaufnahmen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sprachaufnahmen lokal speichern",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Audio zur Selbstkontrolle behalten",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    SelectablePill(
                        label = if (saveRecordingsLocally) "Aktiv" else "Inaktiv",
                        selected = saveRecordingsLocally,
                        palette = palette,
                        onClick = { onToggleSaveRecordingsLocally(!saveRecordingsLocally) }
                    )
                }
                Spacer(Modifier.height(DsSpace.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sprachaufnahme erlauben (§38)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Explizite Zustimmung zur Nutzung des Mikrofons für Sprechübungen. Widerrufbar.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    SelectablePill(
                        label = if (voiceRecordingConsent) "Zugestimmt" else "Ausstehend",
                        selected = voiceRecordingConsent,
                        palette = palette,
                        onClick = { onToggleVoiceRecordingConsent(!voiceRecordingConsent) }
                    )
                }
            }

            DaylightCard {
                DaylightSectionHeader(title = "Daten auf diesem Gerät")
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

            // Sources & licences moved to Entdecken (they are content, not settings) and are
            // now tappable there; the static list here could not be opened at all.

            DaylightCard(modifier = Modifier.testTag("settings_diagnostics")) {
                DaylightSectionHeader(title = "Diagnose")
                Text(
                    text = "Absturzberichte und anonyme Nutzungs-Ereignisse (Trichter: Paywall, Sitzungen, Prüfung) liegen nur auf diesem Gerät. Export erstellt eine Datei zum Teilen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                val crashCount = remember { CrashCapture.reports(context).size }
                Text(
                    text = if (crashCount == 0) "Keine Absturzberichte" else "$crashCount Absturzberichte vorhanden",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary
                )
                var exportMessage by remember { mutableStateOf<String?>(null) }
                DsGhostAction(text = "Diagnose exportieren", onClick = {
                    val target = File(
                        context.getExternalFilesDir(null) ?: context.filesDir,
                        "diagnose-export.json"
                    )
                    val crashExport = runCatching {
                        CrashCapture.reports(context).firstOrNull()?.readText()
                    }.getOrNull()
                    val result = FunnelLog.export(File(context.filesDir, "diagnostics"), target)
                    exportMessage = result.fold(
                        { exported ->
                            // The crash report is part of the diagnostic evidence: append it
                            // verbatim, not just a blank line (a previous version dropped it).
                            if (crashExport != null) {
                                exported.appendText("\n---\n" + crashExport)
                            }
                            "Exportiert: ${exported.absolutePath}"
                        },
                        { it.message ?: "Export fehlgeschlagen" }
                    )
                })
                exportMessage?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                DsGhostAction(text = "Berichte löschen", onClick = {
                    CrashCapture.clear(context)
                    FunnelLog.trim(File(context.filesDir, "diagnostics"))
                })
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



private data class LibraryArea(
    val label: String,
    val subtitle: String
)

/**
 * 29 Nov 2026 (visual-first de-text): one quiet library row — label left,
 * count/detail right, separated from its neighbours by a hairline, no card
 * chrome. Labels and subtitles are the existing strings, only re-laid-out.
 */
@Composable
private fun LibraryRow(
    area: LibraryArea,
    onClick: () -> Unit
) {
    val palette = LocalVibePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = DsSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        Text(
            text = area.label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = area.subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary
        )
    }
}

/**
 * 29 Nov 2026 (§09, move 11 — progressively revealed archive): the
 * expand/collapse chevron for an archive section header — down when the
 * section is closed, up when it is open. No new copy: the section title
 * is the label and the icon is the affordance. The header row itself is
 * the toggle; the icon is decorative (contentDescription null) so the
 * section title stays the announced label.
 */
@Composable
private fun ArchiveChevron(expanded: Boolean) {
    val palette = LocalVibePalette.current
    Icon(
        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
        contentDescription = null,
        tint = palette.textSecondary
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedWordListItem(
    item: SavedWordReviewItem,
    showDivider: Boolean,
    now: Long,
    palette: VibePalette,
    onReview: (String, Int) -> Unit,
    onRemove: (String) -> Unit
) {
                    if (showDivider) HorizontalDivider(color = palette.borderStroke, thickness = 1.dp)
                val isDue = item.nextReviewAt.let { it == null || it <= now }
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
                                .clip(RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp))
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
                                .clip(RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp))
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
                                    .clip(RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp))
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
                                        .clip(DsShape.pill)
                                        .border(1.dp, palette.borderStroke, DsShape.pill)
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

@Composable
private fun SavedWordsCard(
    savedWords: List<SavedWordReviewItem>,
    onReview: (String, Int) -> Unit,
    onRemove: (String) -> Unit
) {
    val palette = LocalVibePalette.current
    val now = System.currentTimeMillis()
    val dueCount = savedWords.count { it.nextReviewAt.let { due -> due == null || due <= now } }
    var groupIndex by remember { mutableIntStateOf(0) }
    val grouping = com.example.domain.vocabulary.SavedVocabularyGrouping.fromIndex(groupIndex)
    val groups = remember(savedWords, groupIndex, now) {
        com.example.domain.vocabulary.SavedVocabularyCollections.group(savedWords, grouping, now)
    }
    // 29 Nov 2026 (visual-first de-text): no card chrome — the Wortschatz
    // list sits directly on the page as quiet divider-separated rows; the
    // empty state is one short line, not a paragraph.
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
        DaylightSectionHeader(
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
            // Fux keeps the empty vocabulary company — the honest line
            // below is unchanged; he adds no new copy. (Mascot lane,
            // merged 29 Nov 2026 onto the visual-first base.)
            MascotTyping(showTerminal = false, compact = true)
            Text(
                text = "Tippe beim Lesen oder Hören ein Wort an.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            // Collections view (feature review #7): group the flat list by real
            // provenance/register/practice status. Never a fake mastery stage.
            com.example.ui.theme.SegmentedPillMenu(
                options = com.example.domain.vocabulary.SavedVocabularyGrouping.options,
                selectedIndex = groupIndex,
                onSelect = { groupIndex = it },
                testTagPrefix = "saved_words_group"
            )
            groups.forEach { group ->
                if (grouping != com.example.domain.vocabulary.SavedVocabularyGrouping.NONE) {
                    DaylightSectionHeader(
                        title = "${group.labelDe} · ${group.items.size}",
                        modifier = Modifier.padding(top = DsSpace.sm)
                    )
                }
                group.items.take(5).forEachIndexed { index, item ->
                    SavedWordListItem(
                        item = item,
                        showDivider = index > 0,
                        now = now,
                        palette = palette,
                        onReview = onReview,
                        onRemove = onRemove
                    )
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
            .testTag("style_pill_${style.id}")
            .clip(DsShape.pill)
            .background(if (selected) palette.elevatedSurface else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) dotColor else palette.borderStroke,
                shape = DsShape.pill
            )
            .clickable(role = Role.Button, onClick = onClick)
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
            .clickable(role = Role.Button, onClick = onClick),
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

/**
 * §23.4 evidence-of-progression: the shared progress report. Shows the per-skill trend,
 * the "was hält dich auf?" pick and an honest caveat when the evidence is thin —
 * it never shows a fabricated number.
 */
@Composable
internal fun ProgressionReportSection(report: com.example.domain.engine.ProgressionReportEngine.Report?) {
    if (report == null) return
    val palette = LocalVibePalette.current
    // 29 Nov 2026 (visual-first de-text): no card chrome — a quiet editorial
    // column on the page: headline + week pill as the focal element, plain
    // divider-separated skill rows with counts (NatGeo-board style).
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = report.narrative.headlineDe,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            DsPill(text = "${report.windowWeeks} Wochen", mood = DsMood.NEUTRAL)
        }
        // Empty state (assessedSkillCount == 0): the engine's line is two
        // sentences; only the first — the honest fact — is shown.
        // With evidence, every narrative line is kept (each names a real
        // finding), bullet-free and capped at two lines.
        val linesToShow = if (report.assessedSkillCount == 0) {
            report.narrative.linesDe.firstOrNull()?.let { listOf(firstSentence(it)) }.orEmpty()
        } else {
            report.narrative.linesDe
        }
        linesToShow.forEach { line ->
            Text(
                text = line,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        report.skills
            .filter { it.currentLevelPercent != null }
            .take(4)
            .forEachIndexed { index, skill ->
                if (index > 0) HorizontalDivider(color = palette.borderStroke, thickness = 1.dp)
                val level = skill.currentLevelPercent ?: return@forEachIndexed
                val arrow = when (skill.trend.direction) {
                    com.example.domain.engine.ProgressionReportEngine.Direction.RISING -> "↑"
                    com.example.domain.engine.ProgressionReportEngine.Direction.FALLING -> "↓"
                    com.example.domain.engine.ProgressionReportEngine.Direction.STAGNANT -> "→"
                    com.example.domain.engine.ProgressionReportEngine.Direction.UNORDERED -> "~"
                }
                val mood = when (skill.trend.direction) {
                    com.example.domain.engine.ProgressionReportEngine.Direction.RISING -> DsMood.SUCCESS
                    com.example.domain.engine.ProgressionReportEngine.Direction.FALLING -> DsMood.DANGER
                    else -> DsMood.NEUTRAL
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = skill.skill.labelDe,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    DsPill(text = "$arrow ${level}%", mood = mood)
                }
            }
        // Next-action rule (§3.6): the levels name where the learner stands; the
        // lowest level in this window names the next focus. Derived from the
        // report itself — no new data, no invented target.
        report.skills
            .filter { it.currentLevelPercent != null }
            .minByOrNull { it.currentLevelPercent ?: Int.MAX_VALUE }
            ?.let { weakest ->
                Text(
                    text = "Nächster Fokus: ${weakest.skill.labelDe}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.accentFor(DsMood.PRIMARY)
                )
            }
        report.narrative.honestCaveatDe?.let { caveat ->
            Text(
                text = caveat,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                fontStyle = FontStyle.Italic
            )
        }
    }
}

/**
 * 29 Nov 2026 (visual-first de-text): first sentence of an existing engine
 * line, verbatim — no invented words. Used for the empty-state one-liner.
 */
private fun firstSentence(line: String): String {
    val first = line.substringBefore(". ").trim()
    return if (first.endsWith(".")) first else "$first."
}
