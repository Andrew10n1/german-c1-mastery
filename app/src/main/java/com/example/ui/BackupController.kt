package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.example.data.backup.AutoBackup
import com.example.data.backup.BackupErrorCode
import com.example.data.backup.BackupOutcome
import com.example.data.backup.BackupPreviewBuilder
import com.example.data.backup.BackupScope
import com.example.data.backup.LearnerDataBackup
import com.example.data.backup.LocalProfile
import com.example.data.backup.LocalProfileStore
import com.example.data.backup.OpenedBackup
import com.example.data.backup.SonareBackupFormat
import com.example.data.local.AppDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * Local profile and file backup (owner decision 7 Dec 2026: no cloud, no account).
 * Owns the UI state of the "Sicherung" group in Profil and the SAF file I/O; the data work is in
 * [LearnerDataBackup] and the format in [SonareBackupFormat] (docs/design/backup-format.md).
 *
 * The passphrase and the picked file's bytes live in memory only while a dialog is open, and are dropped
 * on cancel, error or success. Nothing is uploaded: the learner chooses where the file goes.
 */
class BackupController(
    private val app: Application,
    database: AppDatabase,
    private val scope: CoroutineScope
) {
    private val bridge = LearnerDataBackup(app, database)

    /** The profile, straight from the content DataStore: "Alle Lerndaten löschen" empties it too. */
    val profile: StateFlow<LocalProfile> =
        LocalProfileStore.flow(app).stateIn(scope, SharingStarted.Eagerly, LocalProfile.EMPTY)

    private val _state = MutableStateFlow<BackupUiState>(BackupUiState.Idle)
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    private val _autoRestoreOffer = MutableStateFlow(false)

    /** True on a fresh install that holds an auto snapshot (see [AutoBackup]); drives the first-launch dialog. */
    val autoRestoreOffer: StateFlow<Boolean> = _autoRestoreOffer.asStateFlow()

    private var pendingBytes: ByteArray? = null
    private var pendingOpened: OpenedBackup? = null

    val actions = ProfileBackupActions(
        onExport = ::exportTo,
        onPickImport = ::beginImport,
        onSubmitPassphrase = ::submitPassphrase,
        onConfirmImport = ::confirmImport,
        onCancelImport = ::cancelImport,
        onDismissMessage = ::dismissMessage,
        onRestartApp = ::restartApp,
        onSaveProfile = ::saveProfile
    )

    fun saveProfile(name: String, initials: String) {
        scope.launch {
            try {
                LocalProfileStore.save(app, name, initials)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = BackupUiState.Message("Das Speichern des Namens hat gerade nicht geklappt. Versuch es gleich nochmal.", true)
            }
        }
    }

    // ---- export -------------------------------------------------------------------------------

    /** [uri] comes from ACTION_CREATE_DOCUMENT; a blank [passphrase] means no encryption. */
    fun exportTo(uri: Uri, passphrase: String?) {
        if (_state.value is BackupUiState.Working) return
        val secret = passphrase?.takeIf { it.isNotEmpty() }
        _state.value = BackupUiState.Working(
            if (secret == null) "Sicherung wird erstellt …" else "Sicherung wird verschlüsselt …"
        )
        scope.launch {
            _state.value = try {
                val bytes = bridge.export(secret, deviceLabel(), versionName(), System.currentTimeMillis())
                val verified = withContext(Dispatchers.IO) { writeAndVerify(uri, bytes) }
                BackupUiState.Message(
                    (if (verified) "Sicherung gespeichert und geprüft." else "Sicherung gespeichert.") +
                        (if (secret == null) " Sie ist nicht verschlüsselt, bewahre die Datei sicher auf." else " Ohne deine Passphrase lässt sie sich nicht öffnen."),
                    false
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                BackupUiState.Message(
                    "Das Speichern der Sicherung hat gerade nicht geklappt. Wähle einen anderen Ort oder versuch es gleich nochmal.",
                    true
                )
            }
        }
    }

    /** Writes the whole file in one pass, then reads it back. Returns false only when read-back is impossible. */
    private fun writeAndVerify(uri: Uri, bytes: ByteArray): Boolean {
        val resolver = app.contentResolver
        val opened = try {
            resolver.openOutputStream(uri, "wt")
        } catch (_: Exception) {
            resolver.openOutputStream(uri, "w") // some providers know only "w"
        }
        val out = opened ?: throw IOException("Kein Ausgabestrom")
        out.use {
            it.write(bytes)
            it.flush()
        }
        val readBack = try {
            resolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (_: Exception) {
            null
        }
        val back = readBack ?: return false
        if (!back.contentEquals(bytes)) throw IOException("Die gespeicherte Datei weicht ab")
        return true
    }

    // ---- import -------------------------------------------------------------------------------

    /** [uri] comes from ACTION_OPEN_DOCUMENT. Reads and checks the header; nothing is changed. */
    fun beginImport(uri: Uri) {
        if (_state.value is BackupUiState.Working) return
        clearPending()
        _state.value = BackupUiState.Working("Datei wird gelesen …")
        scope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) { readLimited(uri) }
                    ?: return@launch fail(BackupErrorCode.TOO_LARGE)
                inspectAndPreview(bytes, allowEncrypted = true)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                fail(BackupErrorCode.IO)
            }
        }
    }

    /** Reads the header of [bytes], then goes to the passphrase step or straight to the preview. */
    private suspend fun inspectAndPreview(bytes: ByteArray, allowEncrypted: Boolean) {
        val roomVersion = withContext(Dispatchers.IO) { bridge.currentRoomVersion() }
        when (val header = SonareBackupFormat.inspect(bytes, roomVersion)) {
            is BackupOutcome.Fail -> _state.value = BackupUiState.Message(header.error.messageDe, true)
            is BackupOutcome.Ok -> {
                if (header.value.encrypted && !allowEncrypted) return fail(BackupErrorCode.IO)
                pendingBytes = bytes
                if (header.value.encrypted) {
                    _state.value = BackupUiState.NeedsPassphrase()
                } else {
                    openAndPreview(null)
                }
            }
        }
    }

    // ---- auto snapshot restore (first launch after a reinstall) ---------------------------------

    /** Sets [autoRestoreOffer]: an auto snapshot exists and the first-run flag says this install is new. */
    fun checkAutoRestoreOffer() {
        scope.launch {
            _autoRestoreOffer.value = withContext(Dispatchers.IO) { AutoBackup.hasRestorableSnapshot(app) }
        }
    }

    /** "Neu beginnen": hide the offer for this launch. The file is left alone. */
    fun declineAutoRestore() {
        _autoRestoreOffer.value = false
    }

    /** "Sicherung wiederherstellen": same preview and apply path as a picked file. */
    fun acceptAutoRestore() {
        if (_state.value is BackupUiState.Working) return
        _autoRestoreOffer.value = false
        clearPending()
        _state.value = BackupUiState.Working("Datei wird gelesen …")
        scope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) { AutoBackup.file(app).takeIf { it.isFile }?.readBytes() }
                    ?: return@launch fail(BackupErrorCode.IO)
                inspectAndPreview(bytes, allowEncrypted = false)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                fail(BackupErrorCode.IO)
            }
        }
    }

    fun submitPassphrase(passphrase: String) {
        if (pendingBytes == null || _state.value is BackupUiState.Working) return
        scope.launch {
            try {
                openAndPreview(passphrase)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                fail(BackupErrorCode.IO)
            }
        }
    }

    /** Decrypt, validate, then show what would be replaced. Still no write. */
    private suspend fun openAndPreview(passphrase: String?) {
        val bytes = pendingBytes ?: return
        _state.value = BackupUiState.Working(
            if (passphrase == null) "Sicherung wird geprüft …" else "Passphrase wird geprüft …"
        )
        val roomVersion = withContext(Dispatchers.IO) { bridge.currentRoomVersion() }
        when (val result = withContext(Dispatchers.Default) { SonareBackupFormat.open(bytes, passphrase, roomVersion) }) {
            is BackupOutcome.Fail -> {
                if (result.error.code == BackupErrorCode.WRONG_PASSPHRASE || result.error.code == BackupErrorCode.PASSPHRASE_REQUIRED) {
                    _state.value = BackupUiState.NeedsPassphrase(result.error.messageDe)
                } else {
                    clearPending()
                    _state.value = BackupUiState.Message(result.error.messageDe, true)
                }
            }
            is BackupOutcome.Ok -> {
                val current = bridge.collect()
                pendingOpened = result.value
                _state.value = BackupUiState.Preview(
                    BackupPreviewBuilder.build(result.value.header, current, result.value.payload)
                )
            }
        }
    }

    /** The learner confirmed the preview: replace, then ask for a restart. */
    fun confirmImport() {
        val opened = pendingOpened ?: return
        if (_state.value is BackupUiState.Working) return
        _state.value = BackupUiState.Working("Sicherung wird eingespielt …")
        scope.launch {
            try {
                when (val result = bridge.apply(opened.payload)) {
                    is BackupOutcome.Ok -> {
                        clearPending()
                        _state.value = BackupUiState.RestartRequired
                        // Give the learner a moment to read the notice, then restart on their behalf.
                        delay(RESTART_NOTICE_MS)
                        restartApp()
                    }
                    is BackupOutcome.Fail -> {
                        clearPending()
                        _state.value = BackupUiState.Message(result.error.messageDe, true)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                clearPending()
                fail(BackupErrorCode.APPLY_FAILED)
            }
        }
    }

    fun cancelImport() {
        clearPending()
        if (_state.value !is BackupUiState.Working) _state.value = BackupUiState.Idle
    }

    fun dismissMessage() {
        if (_state.value is BackupUiState.Message) _state.value = BackupUiState.Idle
    }

    /** Called after "Alle Lerndaten löschen": drop any half-finished import. The profile empties via its flow. */
    fun onLearnerDataDeleted() {
        clearPending()
        // The learner asked for the data to be gone: the local snapshot must not resurrect it.
        scope.launch(Dispatchers.IO) { AutoBackup.delete(app) }
        _state.value = BackupUiState.Idle
    }

    /**
     * Restarts the process so ViewModels, the flashcard store, the FSRS store and every screen read the
     * restored files fresh (see docs/design/backup-format.md, "Refresh"). Only called after the import
     * has fully finished.
     */
    fun restartApp() {
        val component = app.packageManager.getLaunchIntentForPackage(app.packageName)?.component ?: return
        val restart = Intent.makeRestartActivityTask(component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        app.startActivity(restart)
        // Let the system accept the start request before this process goes away.
        Handler(Looper.getMainLooper()).postDelayed({ Runtime.getRuntime().exit(0) }, 200L)
    }

    // ---- helpers ------------------------------------------------------------------------------

    private fun fail(code: BackupErrorCode) {
        clearPending()
        _state.value = BackupUiState.Message(com.example.data.backup.BackupError.messageFor(code), true)
    }

    private fun clearPending() {
        pendingBytes = null
        pendingOpened = null
    }

    /** Reads the picked file, giving up past the size cap. Null means too large. */
    private fun readLimited(uri: Uri): ByteArray? {
        val input: InputStream = app.contentResolver.openInputStream(uri) ?: throw IOException("Kein Eingabestrom")
        input.use { stream ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(64 * 1024)
            var total = 0L
            while (true) {
                val n = stream.read(buffer)
                if (n < 0) break
                total += n
                if (total > BackupScope.MAX_BACKUP_FILE_BYTES) return null
                out.write(buffer, 0, n)
            }
            return out.toByteArray()
        }
    }

    private fun deviceLabel(): String = Build.MODEL.orEmpty().take(60)

    @Suppress("DEPRECATION")
    private fun versionName(): String =
        runCatching { app.packageManager.getPackageInfo(app.packageName, 0).versionName }.getOrNull().orEmpty()

    private companion object {
        const val RESTART_NOTICE_MS = 2_500L
    }
}
