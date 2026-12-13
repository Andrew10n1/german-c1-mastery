# Sicherung: format, scope and import rules

Owner decision, 7 Dec 2026 (`docs/instinct/` decisions, row 9): no sign-in server, no Firebase, no
cloud service. Instead a local profile plus one backup file the learner keeps wherever they like
(Drive, Dateien, USB) and restores on a new phone. UI promise, verbatim:

> Kein Konto nötig. Deine Sicherung liegt in einer Datei, die du selbst aufbewahrst.

Nothing is ever uploaded by the app. The file is written through the Storage Access Framework
(`ACTION_CREATE_DOCUMENT`) and read through `ACTION_OPEN_DOCUMENT`, so Sonare needs no storage permission
and no network permission for this feature.

Roles: data and persistence (backup), Compose UI (Profil). Status of everything below: written
without an Android SDK; the pure layer is compiled and unit-tested on a plain JVM, the Android bridge and
the UI are **not compiled and not run** (see "Verification status").

## 1. Inventory: every piece of learner data

Source of truth: `MainViewModel.deleteAllLearnerData`, `DiagnosticDao.deleteAllLearnerData`,
`app/src/main/res/xml/backup_rules.xml`, `data_extraction_rules.xml`, plus a repository-wide grep for
`getSharedPreferences`, `preferencesDataStoreFile`, `filesDir`, `cacheDir`.
`BackupScopeDriftTest` re-reads both wipe functions and fails if this table and the code diverge.

### 1.1 In the backup

| Area | Where it lives | Backup scope name |
|---|---|---|
| Learning state (mastery, errors, SRS cards, config/streak/XP, daily activity, session logs, mistakes, assessments, observations, mastery events, adaptive tasks, writing, saved words, AI vocab/slides/quiz, story arcs, discussion turns, lessons, content assets ...) | Room `german_c1_diagnostic.db`, 32 tables (list in `BackupScope.ROOM_TABLES`) | `roomTables` |
| Settings, interests, Fachgebiete, learner context, saved resources, coach history, stint offset, **local profile** | DataStore `german_c1_content` | `dataStores` |
| Commander (audio speed etc.) | DataStore `german_c1_commander` | `dataStores` |
| Today's session progress | DataStore `german_c1_session_progress` | `dataStores` |
| Reader bookmarks, notes, scroll positions | DataStore `german_c1_reader` | `dataStores` |
| Video positions | DataStore `german_c1_video_playback` | `dataStores` |
| Podcast moments and resume positions | DataStore `german_c1_podcast` | `dataStores` |
| Vocabulary production drafts | DataStore `vocabulary_production_drafts` | `dataStores` |
| Fehler-Journal | DataStore `german_c1_error_journal` | `dataStores` |
| Leitner flashcard boxes | SharedPreferences `flashcards_v1` | `sharedPrefs` |
| Saved collections | SharedPreferences `sonare_library` | `sharedPrefs` |
| SRS rollout cohort (decides FSRS vs. legacy scheduling) | SharedPreferences `vocab_srs_rollout` | `sharedPrefs` |
| FSRS review log, fitted weights, fit history, paused marker | `filesDir/fsrs/` (flat) | `files.fsrs` |

### 1.2 Wiped by "Alle Lerndaten löschen" but deliberately NOT in the backup

| Item | Why |
|---|---|
| Room `speaking_recordings` + `filesDir/speaking-recordings/` | Rows point at WAV files that stay on the old phone. Already excluded from Android's own backup. |
| Room `cached_article_bodies` | Re-fetchable offline cache. |
| `cacheDir/gemini_studio_wav`, `rss_feeds`, `learning_resource_feeds` | Caches. |
| `filesDir/content-drops`, `cacheDir/content-drops` | Installed content packs, reproducible. |
| `filesDir/diagnostics` | Funnel/diagnostic telemetry, not learning progress. |

Import leaves all of these untouched. `learning_observations.recordingUri` can therefore point at audio
that does not exist on the new phone; that field was already allowed to dangle after a recording is deleted.

### 1.3 Never in the backup

* `gemini_credentials` (SharedPreferences, Keystore-backed Gemini API key), signing material, anything
  matching `api_key|secret|token|password|passwort|credential|bearer|private_key` as a key name. The
  filter runs on export **and** again on import (`BackupScope.isSensitiveKey`), so a hand-edited file
  cannot put such a key back.
* `german_c1_sound` (mute switch), `sonare_first_run`, `german_c1_onboarding`: device or UI state, not
  learner data, and none of them is deleted by the wipe.
* Crash reports (`filesDir/crash-reports`), `funnel-events.jsonl`, `podcast-local-asr/` (excluded by
  `backup_rules.xml` already).

### 1.4 Gap found while taking the inventory (fixed in this change)

`MainViewModel.deleteAllLearnerData` did **not** clear the Fehler-Journal (`german_c1_error_journal`),
although it is plainly learner data (the learner's recurring mistakes). It survived "Alle Lerndaten
löschen". The wipe now clears it, and the backup covers it. `BackupScopeDriftTest` guards this.

### 1.5 Relation to the older `BackupManager` / `BackupMerge`

`data-app/.../backup/BackupManager.kt` (29 Nov 2026) exports six Room tables as plain JSON with a
newer-stamp-wins merge. It has no UI, no encryption, no checksum, covers a fraction of the data and has
a schema number that makes any later change a hard refusal. It stays untouched (its tests still run);
the user-facing flow is the new `SonareBackupFormat` + `LearnerDataBackup` in the same package, which
**replaces** instead of merging, because the learner's expectation on a new phone is "I am back", and
a merge across two devices' independent SRS histories has no correct answer.

## 2. File format (`schemaVersion` 1)

One UTF-8 JSON document, so the file can be opened in any text editor and is never confused with a binary:

```
{
  "format": "sonare-backup",
  "schemaVersion": 1,
  "createdAt": 1796600000000,
  "appVersion": "1.2.6",
  "roomVersion": 26,
  "deviceLabel": "Pixel 7",
  "encryption": null | { "cipher": "AES-256-GCM", "kdf": "PBKDF2-HMAC-SHA256",
                         "iterations": 200000, "salt": "<b64 16 B>", "iv": "<b64 12 B>" },
  "payloadEncoding": "gzip+json",
  "sha256": "<hex digest of the stored payload bytes>",
  "payload": "<base64>"
}
```

* The header is readable without a passphrase and contains no learner content (date, app version,
  Room version, device model).
* `payload` = Base64 of `gzip(JSON)`, or of `AES-GCM(gzip(JSON))` when a passphrase is set.
* `sha256` is computed over the stored bytes, so truncation and bit rot are reported as "beschädigt"
  before any passphrase prompt. It is an integrity check, not a signature: with no passphrase, anyone
  can edit the file and recompute it. The passphrase is the only protection against editing.
* With a passphrase, `schemaVersion`, `createdAt` and `roomVersion` are bound into the GCM tag as
  associated data (`sonare-backup|1|<createdAt>|<roomVersion>`); editing them makes the file fail to
  open.
* The header is written by hand in a fixed order, payload last: a file cut off in transit still shows
  `"format": "sonare-backup"` and is reported as incomplete, not as a stranger's file.

### 2.1 Payload

```
{ "roomTables": { "<table>": { "columns": [..], "rows": [[..], ..] } },
  "dataStores": { "<store>": { "<key>": { "t": "bool|int|long|float|double|str|set", "v": .. } } },
  "sharedPrefs": { same shape },
  "files": { "fsrs": { "<name>": "<base64>" } } }
```

Room rows are raw SQLite cells (`null`, integer, `{"r":"1.5"}` for REAL, string, `{"b":"<b64>"}` for BLOB), so
the dump needs no entity classes and tolerates added columns. Every store in the scope must be present.

### 2.2 Cryptography

`javax.crypto` only. PBKDF2-HMAC-SHA256 is implemented on `Mac` (not `SecretKeyFactory`): the factory name
needs API 26, minSdk is 24, and providers differ in how passphrase characters become bytes. The passphrase is
NFC-normalised UTF-8 (composed and decomposed "ä" are the same passphrase). 200 000 iterations by
default, stored in the header (accepted range 1 to 5 000 000 on import). Key 256 bit, 16-byte random salt,
12-byte random IV, 128-bit tag. A wrong passphrase and a tampered ciphertext are indistinguishable by design
and share one message; a damaged file is caught earlier by the checksum.

## 3. Versioning and refusal rules

| Condition | Result | Message (German) |
|---|---|---|
| not JSON, other `format`, no usable `schemaVersion` | `NOT_A_BACKUP` | Das ist keine Sonare-Sicherung ... |
| JSON cut off but still ours, or header without payload | `INCOMPLETE` | Die Datei ist unvollständig ... |
| `sha256` mismatch, Base64 broken | `CORRUPT` | Die Datei ist beschädigt ... |
| `schemaVersion` > app's, or `roomVersion` > app's database | `NEWER_SCHEMA` | ... aus einer neueren Version von Sonare ... |
| encrypted, no passphrase given | `PASSPHRASE_REQUIRED` | ... mit einer Passphrase geschützt ... |
| GCM tag fails | `WRONG_PASSPHRASE` | Die Passphrase stimmt nicht, oder die Datei wurde verändert. |
| payload misses a store, unknown table/store/dir, bad column or file name, ragged rows | `INVALID_CONTENT` | ... unvollständig oder passt nicht zu dieser App-Version ... |
| unreasonable size (file > 128 MB, inflated > 256 MB) | `TOO_LARGE` | ... ungewöhnlich groß ... |

Every refusal says "Es wurde nichts verändert." Older `roomVersion` is accepted; tables that did not exist
then may be absent (they are cleared), columns the live table has but the file lacks must be nullable or
have a default (`BackupSchemaCheck`, checked before anything is deleted).

Schema 2 (9 Dec 2026): `filesDir/progress` (listening seconds per day, level history) and `filesDir/my-sources`
(Meine Quellen) are now backed up as OPTIONAL directories (`BackupScope.OPTIONAL_FILE_DIRS`). A schema-1 file
lacks them; restoring it is accepted and leaves those two directories on the device untouched (it never wipes them).
A schema-2 file that carries them replaces the local ones atomically like `fsrs`.
12 Dec 2026: `progress/` also holds `checkin_skills.tsv` (per-skill check-in estimates) and `mistake_weeks.tsv`
(weekly running totals per error pattern for the Fehlermuster screen); no schema change, they travel with the folder. A schema-1 app opening a
schema-2 file refuses it as a newer schema. Own-text feedback (`own_text_feedback`) is a cache and stays out.

Future schema bumps: add a `migrate(from -> to)` step on the decoded payload before `validateComplete`,
and keep reading every released `schemaVersion`.

## 4. Import: preview, atomic apply, refresh

1. **Read** the picked file fully into memory (cap 128 MB) through `ContentResolver`.
2. **Inspect** the header (no passphrase needed); refuse newer schema; ask for the passphrase if encrypted.
3. **Open**: checksum, decrypt, inflate, decode, validate (nothing on disk touched so far).
4. **Vorschau** (dry run): compare the device's current state with the file, per area
   (`BackupPreviewBuilder`): "Gespeicherte Wörter 24 -> 31". States plainly that everything listed is
   **replaced**, which areas have no count, and the profile names. Nothing is written until the learner
   confirms with "Jetzt ersetzen".
5. **Apply** (`LearnerDataBackup.apply`), replace semantics, all-or-nothing:
   1. Snapshot the device's current state in memory (the same collector the export uses).
   2. Check every Room table against the live schema (`PRAGMA table_info`). Any mismatch aborts here.
   3. Stage the files: `fsrs` is written to `fsrs.import-tmp` and read back.
   4. One Room transaction: delete all backed-up tables (children first), insert all rows (parents first).
      A failure rolls the whole transaction back.
   5. Swap `fsrs`: current -> `fsrs.import-old`, staged -> `fsrs`, then delete the old one.
   6. Rewrite each DataStore (`edit { clear(); put ... }`) and SharedPreferences file (`clear(); put...; commit()`)
      through the same instances the app uses, so no stale cached copy survives.
   7. Mark welcome/personalisation/onboarding as done (the backup is the proof the learner has used the app).
   If any step after 2 throws, step 1's snapshot is applied the same way and the learner sees
   `APPLY_FAILED` ("Dein bisheriger Stand wurde zurückgesetzt"). This is a best-effort rollback across
   storage engines that cannot share one transaction; the Room part is truly transactional.
6. **Refresh**: ViewModels, `FlashcardStore`, the FSRS store, WorkManager state and half of the screens read
   their stores once at start-up, and `StateFlow`s are not rebuilt from disk. A partial in-process refresh
   would show half-old, half-new state, so the app **restarts**. After a successful apply the UI shows a
   dialog ("Die App startet jetzt neu, damit alles aus der Sicherung geladen wird.") with a
   "Jetzt neu starten" button, and `BackupController` restarts on its own after 2.5 s: it starts the launcher
   activity with `Intent.makeRestartActivityTask` and exits the process 200 ms later
   (`Runtime.exit(0)`). The restart happens only after the apply finished, never during. A failed import
   never restarts.

## 5. Export

"Sicherung exportieren" opens a dialog (optional passphrase, entered twice, hint that a forgotten passphrase
cannot be recovered), then the system "Datei speichern" dialog with the name
`sonare-sicherung-YYYY-MM-DD.json`. The file is built fully in memory, written in one pass, then read back
and opened again to prove it is intact ("Sicherung geprüft"). The key derivation runs on a background
dispatcher; the dialog shows "Wird gesichert ...".

## 6. Local profile

Display name (max. 40 characters), optional initials (max. 2, otherwise derived from the name) and the
creation date ("Profil erstellt am 7. Dezember 2026"); shown at the top of Profil as an initials avatar (one accent colour, no photo, no upload).
Stored as `profile_display_name`, `profile_avatar_initials`, `profile_created_at` in the content DataStore,
so the backup carries it and "Alle Lerndaten löschen" removes it (that wipe clears the whole store, and the
ViewModel also resets its in-memory profile). A profile exists once the learner has saved a name; before that
the card invites them to add one.

## 7. Tests

| Test | Where | Covers |
|---|---|---|
| `SonareBackupFormatTest` | `data-app/src/test` (JVM) | round trip plain and encrypted, umlaut/NFC passphrase, wrong or missing passphrase, tampered payload, edited header, newer schema and database, truncated, stranger files, partial payload, hostile payload (SQL-looking names, `../`), secret keys filtered, PBKDF2 RFC vectors and JDK cross-check, Base64 |
| `LocalProfileAndPreviewTest` | `data-app/src/test` | name/initials rules, creation date, German date, file name, preview before/after, schema check |
| `BackupScopeDriftTest` | `data-app/src/test` | backup scope equals the wipe in `DiagnosticDao` and `MainViewModel` |
| `LearnerDataBackupTest` | `app/src/test` (Robolectric) | Room + DataStore + SharedPreferences + files round trip, replace semantics, rollback |
| `ProfileBackupSectionTest` | `app/src/test` (Robolectric Compose) | profile card, edit dialog, passphrase rules (empty / too short / mismatch / match), preview needs an explicit confirm, restart notice, error message dismiss |
| `BackupProfilePreviewShotTest` | `app/src/test` | preview renders (profile card, Sicherung group states, preview body, Profil top); gated by `BEAT_SCREENSHOTS` like the other preview shots |

## 8. Verification status

* Pure layer (`BackupScope`, `BackupCrypto`, `BackupPayload`, `SonareBackupFormat`, `LocalProfile`,
  `BackupPreview`, `BackupSchemaCheck`) and its three test classes: compiled with the Kotlin 2.0.21 compiler
  and run with JUnit 4.13.2 and org.json 20240303 on a JVM. Not run through Gradle.
* Android bridge, ViewModel additions, Compose UI, Robolectric tests, shot test: written blind, never
  compiled. CI (`:data-app:testDebugUnitTest`, `:app:testDebugUnitTest`) is the first real check.
* No emulator walk was done: nothing here is "done" in the owner's sense until the SAF pickers, the restart and
  an import on a second install are verified on the exact commit.

## Schema 3 (12 Dec 2026)

Adds learner progress that lived outside the backup, so a phone change loses nothing:
optional SharedPreferences `sonare_level_calibration`, `sonare_exercise_kind_stats`, `sonare_reading_state`,
`sonare_exercise_feedback`, `hoerbuch_recency` (`BackupScope.OPTIONAL_SHARED_PREFS`) and the optional folder
`sentence_cards` (card text `*.json` only; `.m4a` clips stay on the device). A schema 1 or 2 file is still accepted;
restoring it leaves these items as they are on the device. "Alle Lerndaten löschen" clears all of them.
