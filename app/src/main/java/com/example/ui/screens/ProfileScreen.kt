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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import com.example.ui.ds.SkillAccent
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import com.example.ai.GeminiApiClient
import com.example.ai.GeminiApiKeyStore
import com.example.data.local.SavedWordReviewItem
import com.example.domain.model.ContextTrack
import com.example.ui.ds.DsShape
import com.example.ui.components.DsGoalKnob
import com.example.ui.components.DsTopicInterestCard
import com.example.diagnostics.CrashCapture
import com.example.data.backup.LocalProfile
import com.example.ui.BackupUiState
import com.example.ui.ProfileBackupActions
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val goalOptions = listOf(10, 15, 20, 25, 30, 45)
private val interestTopics = com.example.data.resource.InterestTopics.ALL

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
    /** 7 Dec 2026 (M3): on-device FSRS personaliser status; null hides the group. */
    fsrsStatus: com.example.domain.engine.FsrsPersonalizationStatus? = null,
    onResetFsrs: () -> Unit = {},
    targetRetention: Float = 0.90f,
    onTargetRetentionChange: ((Float) -> Unit)? = null,
    onAllowFsrsFitting: () -> Unit = {},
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
    remindersEnabled: Boolean = false,
    onToggleRemindersEnabled: (Boolean) -> Unit = {},
    reminderHour: Int = 19,
    onSelectReminderHour: (Int) -> Unit = {},
    quietHoursStart: Int = 22,
    quietHoursEnd: Int = 7,
    onSetQuietHours: (Int, Int) -> Unit = { _, _ -> },
    onOpenLegal: (String) -> Unit = {},
    /** Opens Dein Deutsch (field dial, mix), 3 Dec 2026, lane I. */
    onOpenMix: () -> Unit = {},
    /** 7 Dec 2026: local profile (name, initials, created date); shown with the backup group. */
    localProfile: LocalProfile = LocalProfile.EMPTY,
    /** State of the "Sicherung" group. */
    backupState: BackupUiState = BackupUiState.Idle,
    /** Null hides the profile card and the Sicherung group (screens that do not wire the backup). */
    backupActions: ProfileBackupActions? = null,
    modifier: Modifier = Modifier
) {
    val palette = daylightNightPalette(LocalVibePalette.current)
    // (Bug scan S-09, 29 Nov 2026.) The draft used to be keyed on the very
    // value it edits — any upstream re-emission reset the text mid-edit.
    // The draft is seeded once and only re-seeded when the upstream value
    // changes while the draft still holds the previous upstream value
    // (i.e. the user has not edited it); an edited draft is never clobbered.
    // rememberSaveable (7 Dec 2026): a typed draft survives process death, not only recomposition.
    var learnerProfileDraft by rememberSaveable { mutableStateOf(learnerProfile) }
    var lastSeenLearnerProfile by rememberSaveable { mutableStateOf(learnerProfile) }
    if (learnerProfile != lastSeenLearnerProfile) {
        if (learnerProfileDraft == lastSeenLearnerProfile) learnerProfileDraft = learnerProfile
        lastSeenLearnerProfile = learnerProfile
    }
    var confirmDeleteData by remember { mutableStateOf(false) }
    var showProfileEdit by rememberSaveable { mutableStateOf(false) }
    // 29 Nov 2026 (AI-report): in-app report for AI-generated content (Play).
    var showAiReportDialog by remember { mutableStateOf(false) }
    // 30 Nov 2026: progression reporting now has one home in Fortschritt.
    // Profile stays an identity, vocabulary and preferences archive; the
    // explicit progress link above opens the canonical report. The
    // collection and settings reveal in order and start closed, so
    // configuration never dominates the screen.
    // Open by default (3 Dec 2026, Instinct, Andrew: Profil's lower half was empty): the two library
    // rows are real navigation, not text. Settings stay closed (they are form fields).
    var libraryExpanded by remember { mutableStateOf(true) }
    var settingsExpanded by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onToggleRemindersEnabled(true)
    }
    val coroutineScope = rememberCoroutineScope()
    // Unlike an ordinary profile draft, an unsubmitted credential must never enter saved instance state.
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
            geminiKeyMessage = "Kein API-Key gespeichert."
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
            photo = com.example.ui.ds.DaylightPlaces.heidelberg,
            photoFocusY = 0.55f
            // 6 Dec 2026 (worker 3): the HaloScene overlay (dashed rings + violet/teal glow) is
            // removed; the reference spec allows no rings or glows. The photo leads alone.
        )

        // Editorial rebuild (12 Dec 2026, owner reference "Mockups v2" Profil): the learner's own numbers as
        // giant display numerals, outlined and solid, instead of a settings list opening the page. Only
        // real, local counts: days since the profile was created, saved words, the daily goal.
        ProfileNumeralsBand(
            daysSinceStart = if (localProfile.exists) {
                ((System.currentTimeMillis() - localProfile.createdAtMs) / 86_400_000L).toInt().coerceAtLeast(0) + 1
            } else null,
            savedWords = savedWords.size,
            dailyGoalMinutes = dailyGoalMinutes
        )

        // 7 Dec 2026: the local profile. No account behind it; the name lives on this device and in the backup.
        if (backupActions != null) {
            ProfileIdentityCard(profile = localProfile, onEdit = { showProfileEdit = true })
            if (showProfileEdit) {
                ProfileEditDialog(
                    profile = localProfile,
                    onSave = backupActions.onSaveProfile,
                    onDismiss = { showProfileEdit = false }
                )
            }
        }

        // 3 Dec 2026 (Instinct, lane I): the one action Profil offers up front is the
        // link to the progress report — as a plain ghost line it read as stray text in
        // the renders. It is now the screen's single daylight primary action.
        com.example.ui.ds.DsButton(
            text = "Fortschritt ansehen",
            onClick = onOpenProgress,
            tag = "profile_open_progress_btn"
        )

        // 3 Dec 2026 (Instinct, Andrew): the saved-words list lives in Bibliothek only; Profil no longer
        // repeats it. The Wortschatz row below is a count that opens the flashcards.

        // §47.10: My learning library — distinct from settings below.
        // 29 Nov 2026 (lane W6b): the 2×2 photo-tile grid is deleted (§1.6 — a
        // grid of equal cards with 64dp catalogue thumbnails is the composition
        // this directive removes). The library is a quiet list of four entries
        // on the quietest screen in the app; each entry opens its area.
        // 29 Nov 2026 (§09, move 11): the collection reveals on tap —
        // the whole header row is the toggle (48 dp min touch height,
        // like LibraryRow); the chevron shows the state. The rows below
        // are unchanged navigation, only gated on the toggle.
        ProfileHubRow(
            title = "Mein Mix",
            subtitle = "Felder und Gewichtung",
            accent = SkillAccent.Schreiben,
            tag = "profile_open_mix",
            onClick = onOpenMix,
            modifier = Modifier.padding(top = DsSpace.md),
            trailing = { Text("ÖFFNEN", style = com.example.ui.ds.DaylightLabel, color = Color.White.copy(alpha = 0.85f)) }
        )
        ProfileHubRow(
            title = "Meine Bibliothek",
            subtitle = "Wortschatz und Wiederholung",
            accent = SkillAccent.Lesen,
            tag = "archive_library_toggle",
            onClick = { libraryExpanded = !libraryExpanded },
            sectionExpanded = libraryExpanded,
            trailing = { ArchiveChevron(expanded = libraryExpanded) }
        )
        if (libraryExpanded) {
            listOf(
                LibraryArea("Wortschatz", if (savedWords.isEmpty()) "Tippe im Text auf ein Wort" else "${savedWords.size} gespeichert"),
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
                    text = "$pendingOfflineAssessmentCount Antwort(en) warten auf KI-Bewertung.",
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

        // 7 Dec 2026: Sicherung export/import (system file picker, optional passphrase). Outside the
        // collapsed Einstellungen on purpose: restoring on a new phone must be findable in one look.
        if (backupActions != null) {
            ProfileBackupGroup(state = backupState, actions = backupActions)
        }

        // Einstellungen: everything below configures, nothing here is an insight.
        // 29 Nov 2026 (§09, move 11): settings sit at the bottom, quiet —
        // they start closed and reveal on tap, so they never dominate the
        // screen. The conditional "Ausstehende KI-Bewertungen" card above
        // stays outside this toggle: it is an alert, not a setting.
        ProfileHubRow(
            title = "Einstellungen",
            subtitle = "Klang, Erinnerungen, Datenschutz",
            accent = SkillAccent.Hoeren,
            tag = "archive_settings_toggle",
            onClick = {
                if (settingsExpanded) geminiApiKeyDraft = ""
                settingsExpanded = !settingsExpanded
            },
            sectionExpanded = settingsExpanded,
            trailing = { ArchiveChevron(expanded = settingsExpanded) }
        )

        if (settingsExpanded) {
            // One daylight look (owner decision 2 Dec 2026): the four accent themes and the
            // themed app icon are retired, so Profil has no accent selection.
            SettingsGroup(title = "Optionaler Lernkontext", accent = SkillAccent.Schreiben) {
                Text(
                    text = "Bis zu 500 Zeichen, wird bei KI-Bewertungen an Gemini übermittelt.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                OutlinedTextField(
                    value = learnerProfileDraft,
                    onValueChange = { if (it.length <= 500) learnerProfileDraft = it },
                    modifier = Modifier.fillMaxWidth().testTag("settings_learner_context"),
                    colors = settingsFieldColors(),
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

            SettingsGroup(title = "Gemini API", accent = SkillAccent.Hoeren) {
                // 29 Nov 2026 (visual-first de-text): one short line — the
                // storage fact. The Firebase/billing sentences were cut here;
                // restore them if the key-cost note is wanted back.
                Text(
                    text = "Gespeicherte API-Keys bleiben verschlüsselt auf diesem Gerät.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                OutlinedTextField(
                    value = geminiApiKeyDraft,
                    onValueChange = { geminiApiKeyDraft = it.trim() },
                    modifier = Modifier.fillMaxWidth().testTag("settings_gemini_key_field"),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                    visualTransformation = PasswordVisualTransformation(),
                    colors = settingsFieldColors(SkillAccent.Hoeren),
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
                        val submitted = geminiApiKeyDraft
                        if (!geminiKeyBusy && submitted.length >= 20) {
                            geminiKeyBusy = true
                            geminiKeyMessage = null
                            coroutineScope.launch {
                                try {
                                    withContext(Dispatchers.IO) { GeminiApiKeyStore.saveApiKey(submitted) }
                                    hasGeminiApiKey = true
                                    geminiApiKeyDraft = ""
                                    geminiKeyMessage = "OK. API-Key sicher gespeichert."
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (error: Exception) {
                                    geminiKeyMessage = "API-Key nicht gespeichert. Bitte noch einmal versuchen."
                                } finally {
                                    geminiKeyBusy = false
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("settings_save_gemini_key"),
                    enabled = !geminiKeyBusy && geminiApiKeyDraft.length >= 20
                )
                com.example.ui.ds.ImmersiveMenuRow(label = "Verbindung testen", tag = "settings_row_verbindung_testen", onClick = {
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
                                    geminiKeyMessage = "Gemini ist gerade nicht erreichbar. Prüfe den Key und versuche es später erneut."
                                } finally {
                                    geminiKeyBusy = false
                                }
                            }
                        }
                    }
                )
                com.example.ui.ds.ImmersiveMenuRow(label = "Gespeicherten API-Key löschen", tag = "settings_row_gespeicherten_api_key_loeschen", onClick = {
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
                                    geminiKeyMessage = "API-Key noch gespeichert. Bitte noch einmal versuchen."
                                } finally {
                                    geminiKeyBusy = false
                                }
                            }
                        }
                    }
                )
                com.example.ui.ds.ImmersiveMenuRow(label = "Eigenen Gemini-Key bei Google erstellen", tag = "settings_row_eigenen_gemini_key_bei_google_erstellen", onClick = { uriHandler.openUri("https://aistudio.google.com/app/apikey") }
                )
            }

            SettingsGroup(title = "Klang der Bühne", accent = SkillAccent.Sprechen) {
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

            ProfileDailyGoal(dailyGoalMinutes, onSelectGoal)
            ProfilePrivateStagePhotos()

            SettingsGroup(title = "Lerneinstellungen", accent = SkillAccent.Schreiben) {
                Text(
                    text = "Passe Intensität, Rhythmus und Medienformate an.",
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

            SettingsGroup(title = "Lern-Erinnerungen", accent = SkillAccent.Hoeren) {
                Text(
                    text = "Eine tägliche Erinnerung, wenn sie aktiviert ist und nicht in die Ruhezeit fällt.",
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

            SettingsGroup(title = "Themenkontext", accent = SkillAccent.Sprechen) {
                Text(
                    text = "Wechselt automatisch oder folgt deinem Thema.",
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
                SettingsGroup(title = "Szenen: ${selectedTrack.shortLabel}", accent = SkillAccent.Lesen) {
                    Text(
                        text = "Hören, Wörter antippen, Schlusssatz nachsprechen.",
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

            SettingsGroup(title = "Deine Interessen", accent = SkillAccent.Schreiben) {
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

            SettingsGroup(title = "Rechtliches", accent = SkillAccent.Sprechen) {
                Text(
                    text = "Datenschutz, Bildnachweise, Inhalte melden.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                com.example.ui.ds.ImmersiveMenuRow(label = "Datenschutzerklärung", tag = "settings_row_datenschutzerklaerung", onClick = { onOpenLegal("privacy") })
                com.example.ui.ds.ImmersiveMenuRow(label = "Bildnachweise", tag = "settings_row_bildnachweise", onClick = { onOpenLegal("credits") })
                com.example.ui.ds.ImmersiveMenuRow(label = "KI-Inhalte melden", tag = "settings_row_ki_inhalte_melden", onClick = { showAiReportDialog = true })
            }

            if (showAiReportDialog) {
                AiContentReportDialog(onDismiss = { showAiReportDialog = false })
            }

            SettingsGroup(title = "Datenschutz", accent = SkillAccent.Lesen) {
                Text(
                    text = "Lokale Speicherung und Sprachaufnahmen.",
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
                            text = "Sprachaufnahme erlauben",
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

            onTargetRetentionChange?.let { RetentionSettingGroup(retention = targetRetention, onChange = it) }

            FsrsPersonalizerStatusGroup(
                status = fsrsStatus,
                onReset = onResetFsrs,
                onAllowFitting = onAllowFsrsFitting
            )

            WhisperModelGroup(voiceConsent = voiceRecordingConsent)

            SettingsGroup(title = "Daten auf diesem Gerät", accent = SkillAccent.Schreiben) {
                Text(
                    text = "Löscht alle Lerndaten auf diesem Gerät. Nicht rückgängig zu machen.",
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

            var diagnoseTaps by remember { mutableIntStateOf(0) }
            var hiddenUnlocked by remember { mutableStateOf(com.example.FeatureFlags.hiddenSectionUnlocked()) }
            DaylightCard(modifier = Modifier.testTag("settings_diagnostics")) {
                // Seven taps on the heading reveal "Versteckte Funktionen" (FeatureFlags); no visual change otherwise.
                DaylightSectionHeader(
                    title = "Diagnose",
                    modifier = Modifier
                        .testTag("settings_diagnose_header")
                        .pointerInput(Unit) {
                            detectTapGestures {
                                diagnoseTaps += 1
                                if (diagnoseTaps >= HIDDEN_SECTION_TAPS && !hiddenUnlocked) {
                                    com.example.FeatureFlags.unlockHiddenSection(context)
                                    hiddenUnlocked = true
                                }
                            }
                        }
                )
                Text(
                    text = "Nur auf diesem Gerät. Export erstellt eine Datei zum Teilen.",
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
                com.example.ui.ds.ImmersiveMenuRow(label = "Diagnose exportieren", tag = "settings_row_diagnose_exportieren", onClick = {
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
                        { "Export nicht abgeschlossen. Bitte noch einmal versuchen." }
                    )
                })
                exportMessage?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                com.example.ui.ds.ImmersiveMenuRow(label = "Berichte löschen", tag = "settings_row_berichte_loeschen", onClick = {
                    CrashCapture.clear(context)
                    FunnelLog.trim(File(context.filesDir, "diagnostics"))
                })
                FehlerMeldenEntry()
            }

            if (hiddenUnlocked) {
                HiddenFeaturesGroup(palette = palette)
            }
        }
        if (confirmDeleteData) {
            com.example.ui.ds.ImmersiveDialog(
                title = "Alle Lerndaten löschen?",
                onDismiss = { confirmDeleteData = false },
                tag = "delete_data_dialog",
                confirmText = "Löschen",
                onConfirm = {
                    confirmDeleteData = false
                    onDeleteAllLearnerData()
                },
                dismissText = "Abbrechen",
                accent = SkillAccent.Sprechen
            ) {
                com.example.ui.ds.DialogText("Bewertungen, Fortschritt, generierte Inhalte und gespeicherte Aufnahmen werden dauerhaft entfernt.")
            }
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
            // 11 Dec 2026: indented so the rows read as children of the expanded "Meine Bibliothek".
            .padding(start = DsSpace.md, end = DsSpace.xs)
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
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = com.example.ui.ds.SonareColor.AccentText.copy(alpha = 0.8f),
            modifier = Modifier.size(20.dp)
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
    // Premium pass (12 Dec 2026): one chevron that turns on a spring instead of swapping glyphs.
    val turn by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (com.example.ui.theme.renderAnimationsStatic || !com.example.ui.ds.LocalSonareReveal.current)
            androidx.compose.animation.core.snap() else androidx.compose.animation.core.spring(dampingRatio = 0.72f, stiffness = 380f),
        label = "archive_chevron"
    )
    Icon(
        imageVector = Icons.Rounded.KeyboardArrowDown,
        contentDescription = null,
        tint = Color.White.copy(alpha = 0.85f),
        modifier = Modifier.graphicsLayer { rotationZ = turn }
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
            // 2 Dec 2026, Instinct (lane E): no mascot on this screen.
            // Empty state = one line (outlined ghost-card illustration removed, 3 Dec 2026, Instinct).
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
            WortschatzExportRow(savedWords)
        }
    }
}

internal const val HIDDEN_SECTION_TAPS = 7

/**
 * "Versteckte Funktionen" (12 Dec 2026): one row per [com.example.Feature]. Shown only after seven taps on
 * the Diagnose heading, so features that ship switched off can be tried on the device without a new build.
 */
@Composable
internal fun HiddenFeaturesGroup(palette: VibePalette) {
    val context = LocalContext.current
    SettingsGroup(
        title = "Versteckte Funktionen",
        accent = SkillAccent.Schreiben,
        subtitle = "Noch ausgeschaltet. Nur auf diesem Gerät.",
        modifier = Modifier.testTag("settings_hidden_features")
    ) {
        com.example.Feature.entries.forEach { feature ->
            var on by remember(feature) { mutableStateOf(com.example.FeatureFlags.isEnabled(feature)) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = feature.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.textPrimary
                    )
                    Text(
                        text = feature.description,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
                Box(Modifier.testTag("feature_flag_${feature.key}")) {
                    SelectablePill(
                        label = if (on) "An" else "Aus",
                        selected = on,
                        palette = palette,
                        onClick = {
                            com.example.FeatureFlags.set(context, feature, !on)
                            on = !on
                        }
                    )
                }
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
        // 6 Dec 2026 (worker 3): the nested rings scene is removed (reference spec: no rings).
        // The divider-separated skill rows below carry the same real numbers and stay the
        // readable source; nothing here is invented.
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


/** Keep an uncommon saved goal visible instead of snapping to the first preset. */
@Composable
internal fun ProfileDailyGoal(dailyGoalMinutes: Int, onSelectGoal: (Int) -> Unit) {
    val palette = LocalVibePalette.current
    val initialGoal = remember { dailyGoalMinutes }
    val options = remember(initialGoal, dailyGoalMinutes) { (goalOptions + initialGoal + dailyGoalMinutes).distinct().sorted() }
    SettingsGroup(title = "Deine Zeit", accent = SkillAccent.Lesen) {
        Text("Dein Tagesziel hilft, die Länge der Übungen zu planen.", style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary)
        DsGoalKnob(options = options, selectedIndex = options.indexOf(dailyGoalMinutes), onSelect = onSelectGoal,
            modifier = Modifier.padding(top = DsSpace.sm))
    }
}

/**
 * Giant numerals band (editorial rebuild, 12 Dec 2026). The first number is drawn as an outline in
 * display serif, the second solid violet, the third a plain caption row: one magazine spread instead
 * of three equal stat tiles. Numbers are local facts only; nothing is estimated here.
 */
@Composable
internal fun ProfileNumeralsBand(daysSinceStart: Int?, savedWords: Int, dailyGoalMinutes: Int) {
    val outline = com.example.ui.ds.daylightSerif(132.sp, lineHeightEm = 0.92f).copy(
        drawStyle = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f)
    )
    Column(
        modifier = Modifier.fillMaxWidth().testTag("profile_numerals"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (daysSinceStart != null) {
            Text(
                text = daysSinceStart.toString(),
                style = outline,
                color = Color.White.copy(alpha = 0.92f),
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = if (daysSinceStart == 1) "TAG MIT SONARE" else "TAGE MIT SONARE",
                style = com.example.ui.ds.DaylightLabel,
                color = com.example.ui.ds.SonareColor.AccentText
            )
            Spacer(Modifier.height(10.dp))
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = savedWords.toString(),
                style = com.example.ui.ds.daylightSerif(96.sp, italic = true, lineHeightEm = 0.9f),
                color = com.example.ui.ds.SonareColor.Accent,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = if (savedWords == 1) "GESAMMELTES\nWORT" else "GESAMMELTE\nWÖRTER",
                style = com.example.ui.ds.DaylightLabel,
                color = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.padding(bottom = 14.dp)
            )
        }
        Box(
            Modifier.fillMaxWidth().height(1.dp).background(
                androidx.compose.ui.graphics.Brush.horizontalGradient(
                    listOf(com.example.ui.ds.SonareColor.Accent, Color.Transparent)
                )
            )
        )
        Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
            Text(
                text = "Tagesziel",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$dailyGoalMinutes Min",
                style = com.example.ui.ds.DaylightLabel.copy(fontSize = 14.sp),
                color = com.example.ui.ds.SonareColor.AccentText
            )
        }
    }
}
