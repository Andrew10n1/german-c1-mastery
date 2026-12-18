package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.backup.BackupPreview
import com.example.data.backup.LocalProfile
import com.example.ui.BackupUiState
import com.example.ui.ProfileBackupActions
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DialogText
import com.example.ui.ds.DsMood
import com.example.ui.ds.ImmersiveDialog
import com.example.ui.ds.Immersive
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.SonareColor
import com.example.ui.ds.accentFor
import com.example.ui.ds.daylightSerif
import com.example.ui.theme.LocalVibePalette

/*
 * Profil: local profile card and the "Sicherung" group (owner decision 7 Dec 2026, no account/cloud).
 * Written without an Android SDK: UNCOMPILED. Art direction: the shared violet accent only; the avatar is
 * a flat violet disc with initials, no photo. See docs/design/backup-format.md.
 */

/** Minimum passphrase length for an encrypted export. */
private const val MIN_PASSPHRASE = 8

// ---- profile card -----------------------------------------------------------------------------

@Composable
internal fun InitialsAvatar(initials: String, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Immersive.Violet)
            .semantics { contentDescription = if (initials.isBlank()) "Profilbild" else "Profilbild mit Initialen $initials" },
        contentAlignment = Alignment.Center
    ) {
        if (initials.isBlank()) {
            Icon(Icons.Rounded.Person, contentDescription = null, tint = Immersive.OnViolet, modifier = Modifier.size(size * 0.55f))
        } else {
            Text(initials, style = daylightSerif((size.value * 0.38f).sp), color = Immersive.OnViolet, maxLines = 1)
        }
    }
}

/** Name, initials avatar and creation date. One tap on the action edits; nothing leaves the device. */
@Composable
internal fun ProfileIdentityCard(profile: LocalProfile, onEdit: () -> Unit, modifier: Modifier = Modifier) {
    val named = profile.displayName.isNotBlank()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .testTag("profile_identity_card")
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        InitialsAvatar(initials = profile.initials, size = 56.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = if (named) profile.displayName else "Dein Name",
                style = daylightSerif(24.sp),
                color = Color.White.copy(alpha = if (named) 1f else 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("profile_display_name")
            )
            Text(
                text = if (profile.exists) "Profil erstellt am ${LocalProfile.formatDate(profile.createdAtMs)}" else "Nur auf diesem Gerät. Kein Konto nötig.",
                style = DaylightLabel,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        AppButton(
            text = if (named) "Ändern" else "Festlegen",
            onClick = onEdit,
            style = AppButtonStyle.Tertiary,
            fullWidth = false,
            tag = "profile_edit_btn"
        )
    }
}

@Composable
internal fun ProfileEditDialog(profile: LocalProfile, onSave: (String, String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(profile.displayName) }
    var initials by rememberSaveable { mutableStateOf(profile.avatarInitials) }
    ImmersiveDialog(
        title = "Profil bearbeiten",
        onDismiss = onDismiss,
        tag = "profile_edit_dialog",
        confirmText = "Speichern",
        onConfirm = {
            onSave(name, initials)
            onDismiss()
        },
        dismissText = "Abbrechen",
        accent = SkillAccent.Lesen
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DialogText("Dein Name bleibt auf diesem Gerät und in deiner Sicherung. Er wird nirgends hochgeladen.")
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= LocalProfile.MAX_NAME_LENGTH) name = it },
                singleLine = true,
                label = { Text("Name") },
                colors = settingsFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("profile_name_field")
            )
            OutlinedTextField(
                value = initials,
                onValueChange = { if (it.length <= LocalProfile.MAX_INITIALS) initials = it },
                singleLine = true,
                label = { Text("Kürzel für den Avatar (optional)") },
                supportingText = { Text("Leer lassen: Sonare nimmt die Anfangsbuchstaben deines Namens.", color = Color.White.copy(alpha = 0.7f)) },
                colors = settingsFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("profile_initials_field")
            )
        }
    }
}

// ---- Sicherung --------------------------------------------------------------------------------

/**
 * "Sicherung" group: export and import through the system file picker (SAF), no storage permission,
 * no network. Dialogs follow [state]; the screen only forwards taps to [actions].
 */
@Composable
internal fun ProfileBackupGroup(state: BackupUiState, actions: ProfileBackupActions, modifier: Modifier = Modifier) {
    val palette = daylightNightPalette(LocalVibePalette.current)
    var showExportDialog by rememberSaveable { mutableStateOf(false) }
    // The passphrase is deliberately not saveable: it must never be written to the saved-state bundle.
    var pendingPassphrase by remember { mutableStateOf<String?>(null) }
    var encryptionRequested by rememberSaveable { mutableStateOf(false) }
    var localMessage by remember { mutableStateOf<String?>(null) }

    val createLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val secret = pendingPassphrase
        pendingPassphrase = null
        when {
            uri == null -> Unit
            // The picker outlived the process and the passphrase is gone: never fall back to a plain file.
            encryptionRequested && secret == null ->
                localMessage = "Die Passphrase ist verloren gegangen, weil die App im Hintergrund beendet wurde. Starte den Export bitte noch einmal. Die leere Datei kannst du löschen."
            else -> actions.onExport(uri, secret)
        }
        encryptionRequested = false
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) actions.onPickImport(uri)
    }
    val busy = state is BackupUiState.Working

    SettingsGroup(
        title = "Sicherung",
        accent = SkillAccent.Lesen,
        modifier = modifier.testTag("backup_group"),
        subtitle = "Kein Konto. Eine Datei, die du selbst aufbewahrst."
    ) {
        Text(
            text = "Ablegen, wo du willst (Dateien, Drive oder USB). Auf dem neuen Handy importieren. Sonare lädt nichts hoch.",
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
            color = SonareColor.TextSecondary
        )
        AppButton(
            text = "Sicherung exportieren",
            onClick = {
                localMessage = null
                showExportDialog = true
            },
            style = AppButtonStyle.Primary,
            enabled = !busy,
            tag = "backup_export_btn"
        )
        AppButton(
            text = "Sicherung importieren",
            onClick = {
                localMessage = null
                openLauncher.launch(arrayOf("*/*"))
            },
            style = AppButtonStyle.Secondary,
            enabled = !busy,
            tag = "backup_import_btn"
        )
        when (state) {
            is BackupUiState.Working -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("backup_working")
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Immersive.Violet, strokeWidth = 2.dp)
                Text(state.labelDe, style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
            }
            is BackupUiState.Message -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = state.textDe,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = if (state.isError) palette.accentFor(DsMood.DANGER) else Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("backup_message")
                )
                AppButton(
                    text = "Schließen",
                    onClick = actions.onDismissMessage,
                    style = AppButtonStyle.Tertiary,
                    fullWidth = false,
                    tag = "backup_message_dismiss"
                )
            }
            else -> Unit
        }
        localMessage?.let {
            Text(
                text = it,
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                color = palette.accentFor(DsMood.DANGER),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("backup_local_message")
            )
        }
    }

    if (showExportDialog) {
        ExportPassphraseDialog(
            onDismiss = { showExportDialog = false },
            onContinue = { passphrase ->
                pendingPassphrase = passphrase
                encryptionRequested = passphrase != null
                showExportDialog = false
                createLauncher.launch(LocalProfile.backupFileName(System.currentTimeMillis()))
            }
        )
    }
    when (state) {
        is BackupUiState.NeedsPassphrase -> ImportPassphraseDialog(
            errorDe = state.errorDe,
            onSubmit = actions.onSubmitPassphrase,
            onCancel = actions.onCancelImport
        )
        is BackupUiState.Preview -> ImmersiveDialog(
            title = "Vorschau: Das wird ersetzt",
            onDismiss = actions.onCancelImport,
            tag = "backup_preview_dialog",
            confirmText = "Jetzt ersetzen",
            onConfirm = actions.onConfirmImport,
            dismissText = "Abbrechen",
            accent = SkillAccent.Lesen,
            scrollBody = true
        ) {
            BackupPreviewBody(state.preview)
        }
        is BackupUiState.RestartRequired -> ImmersiveDialog(
            title = "Sicherung eingespielt",
            onDismiss = {},
            tag = "backup_restart_dialog",
            confirmText = "Jetzt neu starten",
            onConfirm = actions.onRestartApp,
            accent = SkillAccent.Lesen
        ) {
            DialogText("Die App startet jetzt neu, damit alles aus der Sicherung geladen wird.")
        }
        else -> Unit
    }
}

/** Passphrase is optional: leaving both fields empty writes an unencrypted file, and says so. */
@Composable
internal fun ExportPassphraseDialog(onDismiss: () -> Unit, onContinue: (String?) -> Unit) {
    var passphrase by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    ImmersiveDialog(
        title = "Mit Passphrase schützen?",
        onDismiss = onDismiss,
        tag = "backup_export_dialog",
        confirmText = "Weiter",
        onConfirm = {
            when {
                passphrase.isEmpty() && repeat.isEmpty() -> onContinue(null)
                passphrase.length < MIN_PASSPHRASE -> error = "Die Passphrase braucht mindestens $MIN_PASSPHRASE Zeichen."
                passphrase != repeat -> error = "Die beiden Eingaben stimmen nicht überein."
                else -> onContinue(passphrase)
            }
        },
        dismissText = "Abbrechen",
        accent = SkillAccent.Lesen
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DialogText("Mit Passphrase kann nur öffnen, wer sie kennt. Ohne Passphrase kann jeder die Datei lesen, der sie in die Hände bekommt. Leer lassen heißt: keine Passphrase.")
            OutlinedTextField(
                value = passphrase,
                onValueChange = { passphrase = it; error = null },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                label = { Text("Passphrase (optional)") },
                colors = settingsFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("backup_passphrase_field")
            )
            OutlinedTextField(
                value = repeat,
                onValueChange = { repeat = it; error = null },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                label = { Text("Passphrase wiederholen") },
                colors = settingsFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("backup_passphrase_repeat_field")
            )
            DialogText("Vergisst du die Passphrase, lässt sich die Sicherung nicht mehr öffnen. Dafür gibt es keinen Ausweg.")
            error?.let {
                Text(it, color = SonareColor.ErrorText, style = androidx.compose.material3.MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("backup_passphrase_error"))
            }
        }
    }
}

@Composable
internal fun ImportPassphraseDialog(errorDe: String?, onSubmit: (String) -> Unit, onCancel: () -> Unit) {
    var passphrase by remember { mutableStateOf("") }
    ImmersiveDialog(
        title = "Passphrase eingeben",
        onDismiss = onCancel,
        tag = "backup_import_passphrase_dialog",
        confirmText = "Öffnen",
        onConfirm = { if (passphrase.isNotEmpty()) onSubmit(passphrase) },
        dismissText = "Abbrechen",
        accent = SkillAccent.Lesen
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DialogText("Diese Sicherung ist geschützt.")
            OutlinedTextField(
                value = passphrase,
                onValueChange = { passphrase = it },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                label = { Text("Passphrase") },
                colors = settingsFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("backup_import_passphrase_field")
            )
            errorDe?.let {
                Text(it, color = SonareColor.ErrorText, style = androidx.compose.material3.MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("backup_import_passphrase_error"))
            }
        }
    }
}

/** The dry run: before/after per area, what else is replaced, and what stays. */
@Composable
internal fun BackupPreviewBody(preview: BackupPreview) {
    val camera = LocalEditorialCityFrame.current
    val largeType = LocalDensity.current.fontScale > 1.20f
    Column(
        modifier = Modifier.fillMaxWidth().testTag("backup_preview_body"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val header = preview.header
        val origin = buildList {
            add("Sicherung vom ${LocalProfile.formatDate(header.createdAtMs)}")
            if (header.deviceLabel.isNotBlank()) add(header.deviceLabel)
            if (header.appVersion.isNotBlank()) add("Sonare ${header.appVersion}")
        }.joinToString(" · ")
        Box(Modifier.fillMaxWidth()) {
            if (camera != null) {
                EditorialCityWindow(camera, Modifier.fillMaxWidth().height(44.dp), ink = Immersive.Surface2,
                    grade = .88f, exposeWitnessTag = false)
            }
            DialogText(origin, Modifier.padding(vertical = 6.dp))
        }
        if (preview.incomingProfileName.isNotBlank()) {
            DialogText("Profil in der Sicherung: ${preview.incomingProfileName}")
        }
        DialogText("Alles Folgende wird ersetzt, nichts wird zusammengeführt. Das lässt sich nicht rückgängig machen. Willst du deinen jetzigen Stand behalten, exportiere vorher eine Sicherung.")
        preview.lines.forEach { line ->
            val row = Modifier.fillMaxWidth().testTag("backup_preview_line")
            if (largeType) {
                Column(row, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DialogText(line.labelDe)
                    Text("Aktuell: ${line.current} · Sicherung: ${line.incoming}",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = SonareColor.AccentText)
                }
            } else {
                Row(row, horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(line.labelDe, style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                        color = Color.White, modifier = Modifier.weight(1f))
                    Text("${line.current} → ${line.incoming}",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = SonareColor.AccentText)
                }
            }
        }
        DialogText("Außerdem ersetzt: " + preview.otherAreasDe.joinToString(", ") + ".")
        DialogText("Bleibt unverändert: dein Gemini-Key, Sprachaufnahmen und zwischengespeicherte Artikel.")
    }
}
