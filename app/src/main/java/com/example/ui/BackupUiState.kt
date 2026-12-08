package com.example.ui

import android.net.Uri
import com.example.data.backup.BackupPreview

/** What the "Sicherung" group in Profil shows. Produced by [BackupController]; never holds learner content. */
sealed interface BackupUiState {
    data object Idle : BackupUiState

    /** A step is running (reading, deriving the key, writing). [labelDe] is shown next to a spinner. */
    data class Working(val labelDe: String) : BackupUiState

    /** Final outcome of an export, or a refusal of an import. [isError] picks the colour, not the wording. */
    data class Message(val textDe: String, val isError: Boolean) : BackupUiState

    /** The picked file is encrypted. [errorDe] is set after a wrong passphrase. */
    data class NeedsPassphrase(val errorDe: String? = null) : BackupUiState

    /** Dry run: what would be replaced. Nothing has been written yet. */
    data class Preview(val preview: BackupPreview) : BackupUiState

    /** The import is finished; the app restarts so every screen reads the restored data. */
    data object RestartRequired : BackupUiState
}

/** Everything the Profil screen can ask of the backup, as one bundle so ProfileScreen keeps a small signature. */
class ProfileBackupActions(
    /** (destination from ACTION_CREATE_DOCUMENT, passphrase or null for none). */
    val onExport: (Uri, String?) -> Unit,
    /** Source from ACTION_OPEN_DOCUMENT. */
    val onPickImport: (Uri) -> Unit,
    val onSubmitPassphrase: (String) -> Unit,
    val onConfirmImport: () -> Unit,
    /** Closes passphrase and preview dialogs and forgets the picked file. */
    val onCancelImport: () -> Unit,
    val onDismissMessage: () -> Unit,
    val onRestartApp: () -> Unit,
    /** (display name, optional initials). */
    val onSaveProfile: (String, String) -> Unit
) {
    companion object {
        /** No-op bundle for previews and tests. */
        val NONE = ProfileBackupActions({ _, _ -> }, {}, {}, {}, {}, {}, {}, { _, _ -> })
    }
}
