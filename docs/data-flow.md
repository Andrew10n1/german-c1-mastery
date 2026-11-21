# Learner data flow

## Local storage

- Room stores mastery priors, scored learning observations, session logs, SRS state, mistakes, generated lessons, assessment results, decision records, and migration history in `german_c1_diagnostic.db`.
- Profile context and content interests are stored in the `german_c1_content_preferences` app preference file. The default profile is neutral and contains no name, employer, or location.
- Speaking recordings are written under `files/speaking-recordings/`. Temporary synthesized audio and RSS responses are placed in cache directories.
- The Profile screen's confirmed delete action clears the Room tables, speaking recordings, temporary audio/feed caches, profile context, and content interests. The controller then seeds only non-personal starting priors.

## AI and external services

- AI text, speech, pronunciation-audio, and Live requests are sent directly to the Gemini API when the corresponding feature is used.
- Each user supplies a personal Gemini API key in Profile. It is encrypted with Android Keystore and stored only on that device; the project does not bundle a shared provider key or Firebase configuration.
- The optional learner context is user-editable, capped at 500 characters, and is included in AI prompts as untrusted descriptive data. It is not required for scoring.
- Resource discovery requests public feeds and may send feed summaries/context with a generation request; source URLs and access notes are stored with generated content.
- The Gemini API key is sent to Google's Gemini API over HTTPS (or the authenticated Gemini Live WebSocket). Google account quota, billing, and data processing terms apply to the user's API key and Google AI project.

## Backup behavior

`allowBackup` remains `true` in `AndroidManifest.xml` because changing it requires an explicit product decision. The backup and data-extraction rules exclude Room databases, speaking recordings, learner preferences, and the encrypted Gemini key store. Android cache directories are not included in app-data backup.
