# Device QA checklist

**Status: PARTIAL-DEVICE.** A bounded automated run was completed on one physical phone on 25 Nov 2026. Manual checks below remain pending unless explicitly noted.

> **Reconciliation (28 Nov 2026):** the "Latest full suite" figure below (929 tests, 0 failures @ `291f323`) is frozen at 27 Nov 2026 evening. On `main` @ `2f05ad5` (28 Nov) the suite was uncompilable until the `ConnectivityMonitorTest` fix, then ran 926 completed, 5 failed, 1 skipped. No full-suite run on `3ce0aa4` or later is recorded yet. Current `main` is `2da12646` (28 Nov 2026, `3ce0aa4` plus the 1.2.6 version bump and doc corrections, no code changes since `3ce0aa4`).
>
> **Update (29 Nov 2026, HEAD `373cb4f5`, 130 commits since audit HEAD `3ce0aa4`):** the reconciliation above is frozen at 28 Nov (`main` @ `2da12646`) and `main` has moved on — 12 commits since `e1b7023f` (finish-lane redesigns `9af42af7`/`dc6a3b9f`/`0e3227c1`/`887a70a0`/`74ddf89a`/`12639652`/`373cb4f5`, photos `eaca91c0`). The unit-test suite does **not** compile at this HEAD (lane F fixed 269/270 sites at `a7ac5317`; 1 error remains, `VocabularySourcesTest.kt:48/53` `col_ges_095`). No full-suite run on `3ce0aa4` or later is recorded. CI is not running (minutes used up). Device verification remains pending.
>
> **SUPERSEDED 29 Nov 2026 — ":macrobenchmark:assembleBenchmark still fails at R8":** the R8 *build* gate is fixed locally (`60d6c1f`, `:macrobenchmark:assembleBenchmark` + `:app:assembleDebug` BUILD SUCCESSFUL); what is still missing is physical-device baselines (battery 7% + NOT-SELF-INSTRUMENTING blocked the runs).
>
> **The 25 Nov run table is a snapshot, not current state.** The `PodcastTranscriptPlayerDeviceTest` PASS row predates the word-tap failure found in the 28–29 Nov automated pass (tapping a transcript cue did not invoke `onWordTapped`); the fix landed at `b33b785d` (G1) and is UNVERIFIED on device — the unchanged device test re-run decides it. An automated pass ran 28–29 Nov 2026 ([summary](device-pass-summary-2026-11-28.md), 5/22 interrupted, no device row done).

## Workspace verification status — 27 Nov 2026

- Latest full suite: `:app:testDebugUnitTest` = 159 classes, 929 tests, 0 failures, 0 errors,
  79 skipped (27 Nov 2026 evening, `main` @ `291f323`, `--rerun-tasks`). The older 769- and
  915-test figures below are earlier states.
- Releases **v1.2.4** and **v1.2.5** are published on GitHub Releases with a signed, R8-minified
  `app-release.apk` (12.8 MB, upload keystore generated 27 Nov 2026). **v1.2.5 contains the fix
  for the session-start crash** the user hit on v1.2.4 (`d8aa421`: `onReady` runs on every path;
  8 s overall warm-up timeout; `9659fd4`: diagnostics export includes the crash report text and
  a `session_screen_shown` checkpoint).
- The device rows below were last exercised on build 1.2.3 on 25 Nov and therefore predate the
  entire 27 Nov engine/visual work. A new device pass on the v1.2.5 build — especially
  Start-session, the new photography surfaces (Heute cover, Entdecken heroes, Üben artwork) and
  the rebuilt Coach hub — is still outstanding. No row was marked done.
- `:macrobenchmark:assembleBenchmark` still fails at R8; baseline benchmark collection still
  needs hardware.
- **Evening of 27 Nov:** the workspace rows below still hold, but the build under test moved on
  again — the visual/UX mission (`a60263c`, `3f8ba4b`, `291f323`) changed the Heute cover, Üben
  opener, Entdecken fallback covers, media page header and session skip label. The device pass
  owed for v1.2.5 must now also cover the in-cover start action on a 320 dp phone (does the CTA
  stay reachable next to the path?) and the Üben expander with TalkBack. Still no emulator or
  phone here; nothing device-side was re-marked.

## Workspace verification status — 26 Nov 2026

This repo's QA gates were executed in a headless Linux workspace (no display, no physical or
emulated device): SDK 36, build-tools 36.0.0, NDK, CMake 3.22.1 installed from scratch;
Gradle 9.3.1 wrapper; JVM toolchain provisioned. In this environment:

- `:app:testDebugUnitTest` is runnable and green (769 tests, 0 failures).
  `:macrobenchmark:assembleBenchmark` is runnable but still fails at R8 (missing classes in
  the minified benchmark variant; see `docs/changes/2026-11-26-qa-roadmap-execution.md` §5).
- `connectedDebugAndroidTest`, `:app:connectedBenchmarkAndroidTest` (the macrobenchmark
  measurement itself) and every `PENDING-DEVICE` row below require hardware/emulator and
  remain pending. No device row above was silently marked done.
- Baseline benchmark collection (`docs/qa/benchmark-baselines/`) still needs a real device run
  of the macrobenchmark module, which first needs its R8 gate fixed.

Run on at least one current Android phone and one smaller-screen device. Record the device model, Android version, app build, date, and pass/fail notes for every row.

| Screen / flow | Checks to perform | Result |
|---|---|---|
| First-run experience | No wizard per revised §41; verify the first session starts directly and theme/settings persist after relaunch. | PENDING-DEVICE |
| Learn / Hub | Start a session at each offered duration; verify the primary action starts a non-empty controller-selected session and rationale is readable. | PENDING-DEVICE |
| Session | Complete a scored quiz and a production task; verify only validated scores update evidence and completion alone does not. | PENDING-DEVICE |
| Explore | Refresh on Wi-Fi and offline; verify live-feed loading, empty/error states, source title/attribution, and that source links open the intended publisher. | PENDING-DEVICE |
| Speak | Grant and deny microphone permission; test live voice start/stop, interruption, reconnect, timing, and graceful offline/error handling. | PARTIAL-DEVICE — speaking surfaces rendered; microphone and live voice flow not tested. |
| Learning Outcomes | Verify only observed skills appear, hypotheses are labeled, baselines compare like-for-like tasks, and no score is described as certification. | PENDING-DEVICE |
| Profile | Change settings and optional learner context; verify persistence and visible disclosure that context is sent with AI evaluations. | PARTIAL-DEVICE — Lagune accent switch rendered and settled; persistence after relaunch not tested. |
| Offline assessments | Submit a response while AI evaluation is unavailable; verify the response is queued, does not update mastery, then retries and disappears only after a valid scored result is saved. | PENDING-DEVICE |
| Delete learner data | Confirm deletion; verify progress, queued responses, recordings, caches, profile, and interests are removed after app relaunch. | PENDING-DEVICE |
| Accessibility | Test TalkBack labels/order, font scaling to 200%, contrast, touch targets, and system animation-scale behavior across screens. | PENDING-DEVICE |
| Backup / restore | Verify the configured backup behavior on supported Android versions. `android:allowBackup` is still `true`; product owner decision is pending. | PENDING-HUMAN / PENDING-DEVICE |

## Automated physical-device run — 25 Nov 2026

Device: Samsung Galaxy S23 Ultra (`SM-S918B`), Android 17 (API 37). Build: `debug`, version
`1.2.3`. Command: `connectedDebugAndroidTest -PallAbis=true`. Result: **9 tests, 0 failures,
0 errors, 0 skipped**.

| Test | Requirement mapping | Observed result and boundary |
|---|---|---|
| `AppDatabaseInstrumentedTest` | §32, §35, §40 | PASS — daily-activity DAO write/read in an in-memory Room database; not an on-disk migration or user-database test. |
| `GeneratedAudioCacheProbeTest` | §16, §36, §40 | PASS — cached synthetic WAV decoded and playback position advanced; not live TTS generation or audible-output verification. |
| `PodcastPlaybackProbeTest` | §11, §40 | PASS — live Moove RSS episode streamed and position advanced; device audio output was not captured. |
| `PodcastTranscriptPlayerDeviceTest` | §11, §14 | PASS — local cached-transcript provenance rendered; tapping a transcript word forwarded the expected word, sentence, title, and source; quiz first-answer reporting and summary mode rendered. A live Moove stream also passed +10-second seek, speed cycling, and 6-second segment pause/resume. Uses a synthetic test cache, not a publisher transcript or a Whisper run. |
| `SpeakingSurfacesDeviceTest` | §16, §19, §20, §47.6 | PASS — Üben → spontaneous speaking route rendered discussion, simulation, and naturalness-coach surfaces; no microphone input or live conversation was exercised. |
| `ThemeSwitchDeviceTest` | §28, §39 | PASS — Lagune accent switch recomposed and settled under the test's 5-second ceiling; persistence after app relaunch and frame-level performance remain unverified. |
| `WeaknessReviewRouteInstrumentedTest` | §23, §40 | PASS — due-task DAO query, ordered prompts/evidence, and completion behavior in an in-memory database. |
| `WeaknessReviewUiRouteTest` | §23, §40, §47.6 | PASS — seeded remediation objective appeared on the Üben speaking surface. **Data effect:** test clears all rows in `adaptive_learning_tasks` and `adaptive_task_prompts` before seeding `task-ui-review-1`; pre-existing rows are not preserved by the test. |

This run does not complete the manual checklist above, the #18 vocabulary walk, the first-run →
session → interruption → resume journey, offline recovery, permission denial/grant, accessibility,
data deletion, backup/restore, or real-device performance targets. Keep those items pending.

## In-session vocabulary device-test checklist (#18)

Execute this sequence end-to-end on a physical Android device for the FUNino pilot (`s4-argument`) and record pass/fail per step below:

| Step | Action the tester performs | What must be true (pass criteria) | Result |
|---|---|---|---|
| 1 | Start an `s4-argument` session and advance to the `VisualMemoryCard` vocabulary card. | Card shows C1 expression, German `exampleDe` with crisp contrast on `#171A1D` surface, 5-segment stability bar, and `"KI-generiert"` pill if `isAiGenerated == true`; `"Bedeutung & Hinweis zeigen"` starts collapsed. | PENDING-DEVICE |
| 2 | Tap `"Anhören"`. | TTS speaks the German expression cleanly with no crash or UI freeze; button touch target >= 48dp. | PENDING-DEVICE |
| 3 | Tap `"Bedeutung & Hinweis zeigen"`. | Card expands inline showing C1 meaning (`meaningEn`), `visualHint`, and `Hinweis:` trap warning without clipping or overlapping buttons; tapping again collapses it. | PENDING-DEVICE |
| 4 | Tap `"Nochmal"` or `"Gewusst"`. | Session records SRS review (`quality = 1` or `3`), updates stability state, and advances cleanly without freezing. | PENDING-DEVICE |
| 5 | Advance to the `s4-argument` reading passage (`ReadingContext`) and tap a highlighted term (e.g., `Geltungsbedingung` or `Plädoyer`). | Inline curated gloss expands below the passage (`pilot_gloss_explanation_*`) with accurate C1 definition while `WordMeaningSheet` also opens cleanly when triggered. | PENDING-DEVICE |
| 6 | Single-tap an unmarked German word (e.g., `Trainingspläne`), then close and **long-press** a multi-word phrase (e.g., `Kleinfeldspiele ohne Struktur`). | Single tap resolves the word; long press resolves the collocation phrase via `GermanWordTapTargets.phraseAround`. In `WordMeaningSheet`, `"WORTERKLÄRUNG"`, lemma, register pill, `"KI-generiert"` gold pill (when `provenance` is set), `meaningDe`, `"BEISPIELSATZ"`, `"AUS DEINEM TEXT"` pull-quote + `sourceTitle`, and `"Zu meinem Wortschatz"` scroll cleanly without clipping even at 200% font scale. | PENDING-DEVICE |
| 7 | Wait for AI lookup while offline (airplane mode). | `WordLookupUiState.Failed` renders the word and a clear German error message without saving a placeholder entry or crashing. | PENDING-DEVICE |
| 8 | Reconnect, look up a word, and tap `"Zu meinem Wortschatz"`. Force-stop the app in Android Settings and relaunch. | Pill changes immediately to `"In deinem Wortschatz ✓"`; word was NOT auto-saved before tap. After cold relaunch, the word remains in `Du` (`ProfileScreen`) → `Mein Wortschatz` and counts toward `dueCount` (`"1 fällig"`). | PENDING-DEVICE |
| 9 | On `Du` → `Mein Wortschatz`, inspect the saved card and tap `"Beispiel & Kontext zeigen"`. | Entry shows lemma, C1 `translation`, `registerDe` + `"KI-generiert"` (if `provenance` non-blank), `meaningDe`, and expands `Beispiel:`, `Fundstelle: „…“`, and `Quelle:`. Touch target height >= 48dp. | PENDING-DEVICE |
| 10 | Tap one of the 4 SRS rating buttons (`Nochmal`, `Schwer`, `Gut`, `Leicht`) or complete a subsequent session where the due saved word resurfaces as `"Eigenes Wort"`. | Buttons wrap cleanly in `FlowRow` (>= 48dp each) with zero overlap; rating persists to shared `srs_card_state` and updates `dueCount`. | PENDING-DEVICE |
| 11 | Tap `"Entfernen"` on the saved word in `Mein Wortschatz`. | Entry disappears immediately and stays absent after cold relaunch; touch target >= 48dp. | PENDING-DEVICE |

## Run record

Do not mark a row complete without recording the device/build and observed outcome here or in the release QA record.
