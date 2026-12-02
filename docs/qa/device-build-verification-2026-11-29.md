# Build, R8 and device verification record — 29 Nov 2026

> **Update 2 Dec 2026 (Berlin), Instinct:** the reduced-motion feature (setting, `LocalReducedMotion`, all code paths and tests) was removed app-wide on the owner's directive. Mentions below are historical. See `docs/changes/2026-12-02-reduced-motion-removal.md`.

## Current status addendum — 30 Nov 2026

The records above are dated evidence and do not verify the subsequent Sonare redesign commits.

- Dock visibility fix: `467ff19` in `MainActivity.kt` handles Article Reader overlay state and additional immersive routes. The file was re-fetched after the update to confirm the source. **No build or device run after this change is recorded.**
- Current shell and screens have changed from older five-tab snapshots to Heute / Entdecken / Studio / Bibliothek. Older route screenshots and test snapshots are not automatically representative of the current UI.
- Current UI acceptance is still blocked on a fresh successful Android build and device screenshot pass. A setup failure before Gradle starts is not evidence that the source compiles or fails to compile.
- Required next verification: compile current `main`; run relevant unit tests; test article overlay state transitions (Idle → Loading → Ready/Failed → Idle) and immersive route dock hiding; navigate/back from Reader and Session; capture screenshots on a physical device.



## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **SUPERSEDED 29 Nov 2026 — §3 "11 pre-existing errors".** Lane F (worker B, 28–29 Nov)
  re-ran the compile locally and found **270 unresolved-reference sites in 32 files**, not 11;
  269 were fixed at `a7ac5317` and exactly 1 error remains (`VocabularySourcesTest.kt:48/53`,
  `col_ges_095`), whose fix is a `C1Pillar` taxonomy change needing owner approval + a
  JDK/compile check. The "11 errors" figure was the count from an earlier, partial compile
  attempt and is superseded.
- The R8 build gate recorded here is fixed locally (`60d6c1f`, `:macrobenchmark:assembleBenchmark`
  + `:app:assembleDebug` BUILD SUCCESSFUL); physical-device baselines are still missing
  (battery 7% + NOT-SELF-INSTRUMENTING).
- **NOT verified in this pass:** no compile, no test run, no CI, no device.

Scope: everything executed between the 28 Nov completion run and 29 Nov 2026,
on a Windows workstation (JDK 17.0.20.1, Gradle 9.3.1) with a connected physical
phone. This is a source-and-execution record: results are what the commands
actually returned, not claims of product completion. Dated QA documents it
supersedes are left intact as snapshots.

## 1. Environment

- Branch `main`; commits produced during this work: `53160dd` (visual-learning
  compile fixes) and `60d6c1f` (Macrobenchmark R8 gate + benchmark class).
- Physical device: Samsung Galaxy S23 Ultra `SM-S918B`, serial `R5CW12RVEDL`,
  Android 17 / API 37, arm64-v8a, 1440×3088, font scale 1.0, build fingerprint
  `samsung/dm3qxxx/dm3q:17/CP2A.260605.016/S918BXXUAGZIF:user/release-keys`.
  Battery was **7%** (`mIsBatteryLevelHighEnough:false`) throughout the benchmark
  attempts — Macrobenchmark refuses to record numbers at that level.
- A second device, `emulator-5554` (API 35 AVD), was also attached. All device
  commands were pinned with `ANDROID_SERIAL=R5CW12RVEDL`; adb lives at
  `C:\Users\Andrew\AppData\Local\Android\Sdk\platform-tools`.
- `adb` and `python` (not `python3`) were used; the repo scripts call `adb`, so
  platform-tools must be on PATH.

## 2. Build gates — commands and real results

| # | Command | Result |
|---|---|---|
| 1 | `./gradlew -PskipWhisperClone :macrobenchmark:assembleBenchmark --stacktrace --no-daemon` (initial HEAD) | exit 1 — `:app:compileBenchmarkKotlin` failed: `drawIntoCanvas` unresolved in `ReadingStructure.kt`/`VocabularyMaps.kt`, `val` reassigned in `SentenceBuilder.kt` |
| 2 | `./gradlew -PskipWhisperClone :app:compileDebugKotlin --no-daemon` after fix | **BUILD SUCCESSFUL, exit 0** |
| 3 | same assembleBenchmark after fix | exit 1 — `:macrobenchmark:checkTestedAppObfuscationBenchmark`: tested app minified, test APK not |
| 4 | same, after enabling test-APK minify | exit 1 — `:macrobenchmark:minifyBenchmarkWithR8`: 28 missing classes |
| 5 | same, after adding runtime-only dependencies | exit 1 — one missing class: `javax.lang.model.element.Modifier` |
| 6 | same, after adding the JDK shim | **BUILD SUCCESSFUL, exit 0** |
| 7 | `./gradlew -PskipWhisperClone :app:assemblePersonal --no-daemon` | **BUILD SUCCESSFUL, exit 0** (R8-minified, debug-signed app) |
| 8 | assembleBenchmark on final pushed HEAD `60d6c1f` | **BUILD SUCCESSFUL, exit 0** (7 s) |
| 9 | `:macrobenchmark:assembleBenchmark :app:assembleDebug` after side-by-side IDs | **BUILD SUCCESSFUL, exit 0** |
| 10 | `:app:assembleDebug :app:assembleDebugAndroidTest` before final smoke run | **BUILD SUCCESSFUL, exit 0** |

Key diagnostic: AGP 9's `com.android.test` plugin **ignores `proguardFiles`** —
the R8 config contained only library `proguard.txt` files plus hard-coded
`[-keep class * {*;}, -keep interface * {*;}, -keep enum * {*;}, -keepattributes *]`.
The generated `-dontwarn` rules therefore could not be applied. Also,
`macrobenchmark/src/androidTest/java` was `NO-SOURCE`; the benchmark class was
never compiled until it moved to `src/main/java` and its import was corrected to
`androidx.benchmark.macro.junit4.MacrobenchmarkRule`.

## 3. Unit tests

`:app:testDebugUnitTest` could **not compile** at HEAD: 11 pre-existing errors (see the 29 Nov dated note above) in
test sources (`assertExists`, `assertDoesNotExist`, `assertCountEquals`,
`compositeOver`, `ADJEKTIV_NOMEN`/`VERB_ADVERB` used as `C1Pillar` values). The new
`chipsExposeButtonRoleAndSpokenLabel` test in `SentenceBuilderTest` is therefore
**unrun / unverified**. One attempt also hit a Windows file-lock
(`transformDebugClassesWithAsm`: "Unable to delete directory … after 10 attempts")
and a corrupted Gradle cache entry (`mergeExtDexDebug`: "Entry … closed before the
specified bytes were written"); both were environment failures, retried with
`--no-build-cache` and after `./gradlew --stop`.

## 4. Physical-device runs

### 4.1 Metadata
`python scripts/benchmark_device_metadata.py` → exit 0; wrote
`benchmark-evidence/device.json` with physical-device fields above.

### 4.2 Instrumented suite
Gradle `connectedDebugAndroidTest` attempts failed in sequence:
1. `INSTALL_FAILED_UPDATE_INCOMPATIBLE` — an existing `com.aistudio.germanc1.vxmqpl`
   on the phone was signed with a different key. The app was **not uninstalled**
   (would delete learner data); instead debug/benchmark/personal variants got
   `applicationIdSuffix` so they install side-by-side.
2. Gradle cache `IOException` on `:app:mergeExtDexDebug` (environment).
3. `INSTALL_FAILED_INVALID_APK` / `DELETE_FAILED_INTERNAL_ERROR` (stale device
   install session). Direct `adb install -r` of the same APKs succeeded, proving
   the APKs were valid.
4. `FileSystemException` on a locked logcat result file (two devices enumerated).

Bypassing Gradle UTP, the APKs were installed manually and the suite run with
`adb shell am instrument -w com.aistudio.germanc1.vxmqpl.debug.test/androidx.test.runner.AndroidJUnitRunner`:

- **Run A: 13 tests run, 3 failures, 43.5 s.**
  - `PodcastTranscriptPlayerDeviceTest.localTranscriptProvenanceAndWordLookupRenderOnDevice`
    — `assertIsDisplayed` failed at `PodcastTranscriptPlayerDeviceTest.kt:137`.
  - `VideoNativePlaybackDeviceTest.realPublisherStreamReachesNativePlayerAndPlays`
    — no node with test tag `video_play_pause`.
  - `VideoNativePlaybackDeviceTest.overlayAutoHidesDuringPlaybackAndReturnsOnTap`
    — same missing `video_play_pause` node.
  - Passing: `AppDatabaseInstrumentedTest`, `GeneratedAudioCacheProbeTest`,
    `SpeakingSurfacesDeviceTest` (earlier 25 Nov evidence),
    `WeaknessReviewRouteInstrumentedTest`, `WeaknessReviewUiRouteTest`,
    `MigrationChainTest`, plus other tests in the 13.
- **Run B (after parallel edits to `PodcastTranscriptPlayer*`):** process crashed
  during `PodcastPlaybackProbeTest` (`INSTRUMENTATION_CODE: 0`); no detailed
  stack was retained. This is unverified and may reflect concurrent edits.

### 4.3 Macrobenchmark
- `connectedCheck` ran the **debug** variant and failed with a signature mismatch:
  `:app` signs with the repo `debug.keystore`, the macrobenchmark module with the
  SDK default key. Fixed by giving macrobenchmark a `repoDebug` signingConfig.
- `connectedBenchmarkAndroidTest` then failed with runtime `NoClassDefFoundError`
  for `androidx.tracing.Trace`, then `kotlin.LazyKt`, then
  `kotlin.jvm.internal.Intrinsics` — R8 on the minified APKs strips AndroidX Test
  / Kotlin runtime classes, and AGP ignores project ProGuard rules here.
- After unshrinking both benchmark APKs and excluding
  `:macrobenchmark:checkTestedAppObfuscationBenchmark` for the run, **both
  benchmarks executed** but were rejected by Macrobenchmark validity checks:
  `LOW-BATTERY (7%)` and `NOT-SELF-INSTRUMENTING`.
- A self-targeting `<instrumentation>` entry was added to
  `macrobenchmark/src/main/AndroidManifest.xml`; **not yet re-run**.

## 5. Honest status of the score upgrades

| Area | Status |
|---|---|
| Performance | R8 build gate green; **no physical-device baseline collected** — battery and benchmark validity checks blocked the runs, and the benchmark variants are currently unshrunk so any future numbers must be labelled unminified |
| Visual / Consistency | device-pass checklist still unexecuted; no approved screenshot baselines |
| Pedagogy / Interactive | no device-observed visual stamps or Discussion session; no outcome validation |
| Media | licences still UNVERIFIED; no second hero set |
| Accessibility | TalkBack / 200% font / touch targets / reduced motion not run |

## 6. Risks and open decisions

- To make instrumentation run, `:app`'s **benchmark** build type and the
  macrobenchmark test APK are now unshrunk. Release and `personal` remain
  R8-minified and buildable. This relaxes the previously pushed "R8 fixed"
  state for the benchmark variant only; it needs an owner decision on whether
  to accept unminified performance baselines or invest in proper keep rules.
- The device-pass evidence directory contains logcat captures from parallel
  work; it is included at the owner's explicit "push everything" instruction.
- Parallel/unrelated edits (`GeminiApiClient.kt`, `PodcastTranscriptPlayer*`,
  `editorial-review-report.json`, Room schema `25.json`) are included in this
  push at the same instruction; they were not authored or verified here.
