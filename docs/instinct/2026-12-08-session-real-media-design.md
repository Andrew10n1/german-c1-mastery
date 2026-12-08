# Daily session: real media (Hörbuch, Originaltexte, video feeds) — design, not wired (8 Dec 2026)

Status: investigated on `claude/stoic-archimedes-vfgym2` @ dc991d7. No code was changed, because every route needs a change in the
trust gate, the beat renderer or the engine/data module boundary, and none of it can be compiled or emulator-verified in this
environment. Nothing below is verified by a run; it is read from source.

## How the session picks material today (exact places)
- `DiagnosticController.kt` ~1037-1077 builds the pools synchronously and passes `readingPassages = curriculum.getReadingPassages()`
  and `authenticListeningMissions = curriculum.getAuthenticListeningMissions()` plus `liveDiscoverPick = LiveResourcePool.pick(...)`
  to `StintSequenceOptimizer.buildOptimalStint`.
- `StintSequenceOptimizer.kt`: line ~101 `ContentTrustGate.gate(...)` filters both pools; ~132 `AuthenticLessonEngine.eligibleMissions`;
  ~148-157 `selectedPassage` / `selectedMission` / `listeningBeatMission` via `TopicInterestEngine.selectIndex`;
  reading beat built ~405-418 (`TEXTBOOK_VISUAL_BLUEPRINT` + `readingPassage`); listening beat ~420-435
  (`NATIVE_MEDIA_IMMERSION` + `authenticListeningMission`); legacy `mediaMission` beat ~561-596.
- Rendering: `VisualSessionBeat.kt` 364 -> `renderVisualMediaBeat` (1554). It plays only through `HybridC1AudioController` with an
  `audioUrl` / feed id (`authenticListeningMission` branch, `PodcastPlayerCard` for `mediaMission`). It has no video path.
  The only in-session video is the pilot unit step (`VisualSessionBeat.kt` ~993-1030, `pilotStageVideo`), keyed to curated
  `unit.video`, a different beat family.
- `ContentTrustGate.kt` (domain-engine) drops any mission without `authenticityVerified`, a vetted https audio host or a registered
  feed id (`PodcastFeedCatalog`), and `transcriptOrigin` PUBLISHER/NONE; drops any reading passage without non-empty
  `comprehensionTasks` and CEFR B2/C1. `AuthenticLessonEngine.eligibleMissions` (98-112) additionally needs >= 80 transcript words,
  non-empty `comprehensionProbes`, >= 2 collocation hits and a speaking prompt.

## Why each requested item is not a safe small change
1. Hörbuch clip for a Hören beat. `HoerbuchClip` lives in `data-app` (`HoerbuchLoader.kt`); domain-engine cannot see it. The audio is a
   bundled MP3 asset played by `HoerbuchPlayer.kt` (own `MediaPlayer` on an `AssetFileDescriptor`), not a URL. To enter the beat it must
   become an `AuthenticListeningMission`, which needs: a URL on a trusted host or feed id (an asset has neither, so the gate would drop
   it), `comprehensionProbes` (we may not write them: owner rule 1), collocations, a speaking prompt. Relaxing `ContentTrustGate` for
   asset audio, adding an asset playback path to `renderVisualMediaBeat`/`PodcastPlayerCard`, and deciding what the probe is
   (rule-made, e.g. dictation/key-word from `HoerbuchDiktatScreen`) are three separate changes. The gate change is high-risk
   (`ContentTrustGateTest`, `AuthenticMissionIntegrityTest`, `AuthenticLessonEngineTest`).
2. Originaltexte for a Lesen beat. `LeseText` (data-app `LesetexteLoader.kt`) has paragraphs and a `TextLevelEstimator` level but no
   `comprehensionTasks`, so mapped to `C1ReadingPassage` it is dropped by the gate (and `cefrLevel` would have to be set from a
   "Schätzung"). Adding tasks means either AI-written questions (needs the "modellgeschätzt" label and the free model path, not built)
   or the rule-made gap exercises (`ArticleExercisesSection`), which are a composable under the text, not `comprehensionTasks`.
3. Video beat from `VideoFeedLibrary`. Episodes are fetched over the network at open time (`PodcastsScreen`); the session is built
   synchronously and may only READ pools (see `LiveResourcePool` doc). A video pool plus a `VideoLearningPlayer` branch in
   `renderVisualMediaBeat` is feasible, but there is no data field on `DailySessionBeat` for a video URL (only `mediaMission`,
   `authenticListeningMission`, `readingPassage`, `repoUnit`), so a new field or a `MediaImmersionMission.videoUrl` is needed, and
   `SessionActivityDurationEstimator`, `SourceLinkage` (18-29), `WeeklyRhythm` (48-50), `StintSequenceOptimizer.kt` 1600-1603 and
   the `NATIVE_MEDIA_IMMERSION` sector label ("Echt-Podcast") all assume audio.

## What would change, if done (smallest viable order)
A. Pure selector in domain-engine (`RealMediaPreference`: given skill focus set, candidate ids, rotation -> pick, null when empty).
   Unit-testable without Android; no behaviour change until called. Not added now because nothing calls it yet.
B. Video: `LiveVideoPool` (domain-engine, same shape as `LiveResourcePool`, filled by Entdecken/PodcastsScreen after a successful
   episode fetch; empty offline), `DailySessionBeat.videoUrl/videoTitle` (nullable, default null), and in
   `StintSequenceOptimizer` only the listening beat's content swap when the pool is non-empty and the weekday focus is LISTENING.
   Beat count, order and ids unchanged (id keeps `beat_auth_listening_...` prefix is NOT possible without a new id; keep the mission
   id and add the video as an attachment on the same beat). Renderer: in `renderVisualMediaBeat` render `VideoLearningPlayer` above
   the existing audio section when `beat.videoUrl != null`; keep every existing tag/string.
C. Hörbuch/Originaltexte: only after owner decision on probes. Recommended: do NOT push them through `ContentTrustGate`; add a
   second, explicit "real media" candidate that renders the existing `HoerbuchPlayerView` / Originaltexte reader inside the
   `VisualMediaBeat` host, with rule-made tasks only.

## Tests that would break or need updating
- B changes `DailySessionBeat` (default-null fields: source compatible) and the listening beat content: `SessionJourneyAuditTest`,
  `SevenPhaseJourneyTest`, `LoopPhaseCoverageTest`, `PhaseBudgetOrderingTest`, `SourceConnectedSessionIntegrationTest`,
  `AuthenticContentSessionLoopTest` only if the pool is non-empty in them (it is empty by default, so expected unchanged).
- Any `ContentTrustGate` relaxation (C route 1): `ContentTrustGateTest`, `AuthenticMissionIntegrityTest`, `AuthenticLessonEngineTest`,
  `C1ContentExpansionIntegrityTest`.
- A new `DailyBeatType` (do not): `SessionInterruptionTest`, `EvpmCalibrationEngineTest` mappings, `LearnerPracticePreferences`,
  `rc_walk.py` / `session_walk.py` sector strings.
- rc_walk.py / session_walk.py: no edits needed for A or B if the beat keeps its title prefix "Authentisches Hören:" and the
  tags `media_beat_*`; verify on an emulator before merging.

## Recommendation
Do B only (video attached to the existing listening beat, offline falls back to today's audio), as its own slice with an emulator
check of one episode inside the session and a wifi-off run. Hold C until the owner picks the probe type for Hörbuch/Originaltexte;
until then they stay in Studio (Hörbuch, Originaltexte, Nacherzählen, Diktat), where they are verified. Not decided here: whether a
video beat should count toward the listening skill evidence (it has no comprehension check yet).
