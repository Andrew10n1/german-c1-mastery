# Learner data flow

> **Update (5 Dec 2026 (Berlin), Instinct):** CI claims below about an unavailable or self-hosted runner are historical (GitHub-hosted CI is green on `40e2a3b`), the 750-entry collocation bank was removed on 4 Dec 2026, and Room is database version 26 (`AppDatabase.kt`), not 25. See [CURRENT-STATE-2026-12-05](../../docs/CURRENT-STATE-2026-12-05.md).



## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **Migrations are now 3 → 25** (Room version 25, `AppDatabase.kt:47`); the latest steps are
  23→24 (FK, `15f92e0f`) and 24→25 (`discussion_turns`).
- **FSRS rollout** (`3f9d18b7`): saved-vocabulary review branches to FSRS when the flag is on
  (0% at landing), results mapped onto existing `SrsCardStateEntity` fields — no schema
  change. `DiagnosticController` still scores with the legacy retrievability curve, so FSRS
  cards read slightly inconsistently in the diagnostic path until that path is scheduler-aware.
- **NOT verified in this pass:** no compile, no test run, no CI, no device.

> **Last status (27 Nov 2026):** storage layout and backup/deletion behaviour below are
> unchanged. New: the diagnostics export now includes the crash report text and a
> `session_screen_shown` checkpoint (`9659fd4`); database migrations 21→23 have a preservation
> regression test (`8be3e7c`); StrictMode is enabled in debug builds to catch main-thread I/O.

## Local storage

- Room stores mastery priors, scored learning observations, session logs, SRS state, mistakes, generated lessons, assessment results, decision records, and migration history in `german_c1_diagnostic.db`.
- Profile context, content interests, learner settings (speaking intensity, review frequency, formats), notification/quiet-hour preferences, explicit voice-recording consent, and the selected accent theme live in the `german_c1_content_preferences` app preference file; session navigation and commander config use their own pref files. The default profile is neutral and contains no name, employer, or location.
- Speaking recordings are written under `files/speaking-recordings/` only when the learner has granted explicit, revocable consent (Profile → Datenschutz) and the OS microphone permission; `saveRecordingsLocally` controls retention. Temporary synthesized audio and RSS responses are placed in cache directories.
- Article bookmarks and notes are stored per article URL in `german_c1_reader` preferences.
- The Profile screen's confirmed delete action clears the Room tables, speaking recordings, temporary audio/feed caches, profile context, and content interests. The controller then seeds only non-personal starting priors. Voice-recording consent is cleared with the content preference store; reader
bookmarks/notes live in `german_c1_reader` and are now cleared by
`Context.clearReaderData()` (called from `MainViewModel.deleteAllLearnerData()`,
28 Nov 2026, regression-tested by `ReaderDataDeletionTest`).

## AI and external services

- AI text, speech, pronunciation-audio, and Live requests are sent directly to the Gemini API when the corresponding feature is used.
- Each user supplies a personal Gemini API key in Profile. It is encrypted with Android Keystore and stored only on that device; the project does not bundle a shared provider key or Firebase configuration.
- The optional learner context is user-editable, capped at 500 characters, and is included in AI prompts as untrusted descriptive data. It is not required for scoring.
- Resource discovery requests public feeds and may send feed summaries/context with a generation request; source URLs and access notes are stored with generated content.
- The Gemini API key is sent to Google's Gemini API over HTTPS (or the authenticated Gemini Live WebSocket). Google account quota, billing, and data processing terms apply to the user's API key and Google AI project.

## Backup behavior

`allowBackup` remains `true` in `AndroidManifest.xml` because changing it requires an explicit product decision. The backup and data-extraction rules exclude Room databases, speaking recordings, learner preferences, and the encrypted Gemini key store. Android cache directories are not included in app-data backup.
