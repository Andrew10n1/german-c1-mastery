# Local profile and one-file backup (7 Dec 2026)

Owner request (decision 9): backup export/import and "a sign-in if possible, or something easier", with no
backend, no Firebase, no new cloud service. Built as a local profile plus a backup file saved through the
system file picker, optionally encrypted with a passphrase. Format, scope and import rules:
[design/backup-format.md](../design/backup-format.md).

Roles: data and persistence; Compose UI (Profil).

## What changed

- `data-app/.../data/backup/` (extends the existing package, old `BackupManager`/`BackupMerge` untouched):
  `BackupScope`, `BackupCrypto` (AES-256-GCM, PBKDF2-HMAC-SHA256 on `Mac`, own Base64), `BackupPayload`,
  `SonareBackupFormat`, `BackupPreview`, `BackupSchemaCheck`, `LocalProfile`, `LocalProfileStore`,
  `LearnerDataBackup` (Android bridge).
- `app/.../ui/BackupController.kt`, `BackupUiState.kt`; `MainViewModel` gets `val backup` and calls
  `backup.onLearnerDataDeleted()` in the wipe.
- `app/.../ui/screens/ProfileBackupSection.kt` (profile card, edit dialog, Sicherung group, passphrase
  dialogs, preview body); `ProfileScreen` gets three optional parameters; `MainActivity` passes them.
- **Fix found in the inventory:** "Alle Lerndaten löschen" did not clear the Fehler-Journal DataStore. It does now.

## Tests

`SonareBackupFormatTest` (26), `LocalProfileAndPreviewTest` (8), `BackupScopeDriftTest` (3) run on a plain JVM
(compiled with kotlinc 2.0.21, run with JUnit 4.13.2). `LearnerDataBackupTest`, `ProfileBackupSectionTest`,
`BackupProfilePreviewShotTest` need Robolectric and were not run.

## Not verified

Nothing in `app/` and nothing Android-specific in `data-app/` was compiled or run (no Android SDK in the
authoring environment). No emulator walk: SAF pickers, the restart and an import on a second install still
need a device. Wording of the Sicherung copy is unreviewed.

## Deliberate non-changes

`backup_rules.xml` and `data_extraction_rules.xml` (Android's own cloud backup stays off for all learner
data), the old `BackupManager`, `rc_walk.py` (it does not visit Profil), the exam flag.

## Auto snapshot and Android backup (8 Dec 2026, branch claude/backup-auto)

Owner decision: an unencrypted auto file inside Android's own cloud backup is acceptable (private use, own account).

- `AutoBackup` (data-app) + `AutoBackupWorker` (app, daily WorkManager, battery-not-low only, enqueued next to the FSRS worker):
  writes the existing `SonareBackupFormat` file, unencrypted, to `filesDir/backup/sonare-auto.json` (one file,
  atomic overwrite, at most every 20 h). The format is a JSON envelope, not a zip, hence `.json`. Scope is
  `BackupScope`: no Gemini key, no recordings. Nothing is written while `sonare_first_run.welcome_completed` is false,
  so the restored file survives a fresh install until the learner chooses. "Alle Lerndaten löschen" deletes it.
- `backup_rules.xml` and `data_extraction_rules.xml` (cloud-backup and device-transfer): `<include>` for that single
  file only; the old excludes stay as a second fence.
- First launch: `BackupController.autoRestoreOffer` (file exists AND first-run flag false) drives `AutoRestorePrompt`
  over the welcome screen: "Sicherung wiederherstellen" (reuses inspect, preview, apply, restart) or "Neu beginnen".
  Tags: `backup_auto_restore_dialog`, `backup_auto_message_dialog`; existing tags and strings untouched.
- Reader review: no zip, so no zip-slip; instead flat file names are validated (`BackupScope.isSafeFileName`), foreign
  dirs/stores/tables/columns are refused, and size caps exist (128 MB file, 256 MB inflated, 16 MB per file). Added
  tests: unsafe file names, oversize file, Gemini/recordings not in scope. `AutoRestorePromptTest` (Compose).
- `rc_walk.py` does not visit Profil and the prompt only appears on a fresh install with a snapshot, so the walk is unaffected
  (a fresh emulator has no snapshot unless a previous run's backup is restored; not checked).

Not verified: nothing compiled or run (new tests included), no emulator. Android's Auto Backup / device-transfer
path cannot be exercised in CI; restore on a real fresh install is untested; `<include>` semantics per Android docs only.
