package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.BackupController
import com.example.ui.BackupUiState
import com.example.ui.ds.DialogText
import com.example.ui.ds.ImmersiveDialog
import com.example.ui.ds.SkillAccent

/*
 * First launch after a reinstall: if Android's backup brought back filesDir/backup/sonare-auto.json
 * and the first-run flag says this install is new, offer the restore. Preview, apply and restart reuse
 * the BackupController flow of the Profil "Sicherung" group. UNCOMPILED (no Android SDK here).
 */
@Composable
internal fun AutoRestorePrompt(controller: BackupController) {
    val offer by controller.autoRestoreOffer.collectAsStateWithLifecycle()
    val state by controller.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { controller.checkAutoRestoreOffer() }
    AutoRestorePromptContent(
        offer = offer,
        state = state,
        onRestore = controller::acceptAutoRestore,
        onFresh = controller::declineAutoRestore,
        onConfirm = controller::confirmImport,
        onCancel = controller::cancelImport,
        onDismissMessage = controller::dismissMessage,
        onRestart = controller::restartApp
    )
}

@Composable
internal fun AutoRestorePromptContent(
    offer: Boolean,
    state: BackupUiState,
    onRestore: () -> Unit,
    onFresh: () -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onDismissMessage: () -> Unit,
    onRestart: () -> Unit
) {
    if (offer) {
        ImmersiveDialog(
            title = "Sicherung gefunden",
            onDismiss = onFresh,
            tag = "backup_auto_restore_dialog",
            confirmText = "Sicherung wiederherstellen",
            onConfirm = onRestore,
            dismissText = "Neu beginnen",
            accent = SkillAccent.Lesen
        ) {
            DialogText("Android hat eine Sonare-Sicherung auf dieses Gerät übertragen. Sie kann neben Lernfortschritt auch dein Profil, eigene Texte, Schreibabgaben und Diskussionen enthalten. Möchtest du sie wiederherstellen oder neu beginnen?")
        }
        return
    }
    when (state) {
        is BackupUiState.Preview -> ImmersiveDialog(
            title = "Vorschau: Das wird ersetzt",
            onDismiss = onCancel,
            tag = "backup_preview_dialog",
            confirmText = "Jetzt ersetzen",
            onConfirm = onConfirm,
            dismissText = "Abbrechen",
            accent = SkillAccent.Lesen
        ) {
            BackupPreviewBody(state.preview)
        }
        is BackupUiState.Message -> ImmersiveDialog(
            title = if (state.isError) "Wiederherstellen nicht möglich" else "Sicherung",
            onDismiss = onDismissMessage,
            tag = "backup_auto_message_dialog",
            confirmText = "Schließen",
            onConfirm = onDismissMessage,
            accent = SkillAccent.Lesen
        ) {
            DialogText(state.textDe)
        }
        is BackupUiState.RestartRequired -> ImmersiveDialog(
            title = "Sicherung eingespielt",
            onDismiss = {},
            tag = "backup_restart_dialog",
            confirmText = "Jetzt neu starten",
            onConfirm = onRestart,
            accent = SkillAccent.Lesen
        ) {
            DialogText("Die App startet jetzt neu, damit alles aus der Sicherung geladen wird.")
        }
        else -> Unit
    }
}
