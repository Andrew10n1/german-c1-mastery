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
