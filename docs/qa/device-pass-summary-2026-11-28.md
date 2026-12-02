# Automated device pass — 28–29 Nov 2026


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **G2a and G2b fixes landed.** The two Run A failure modes now have fixes: play-button move
  G2a (`b95dbf21`) and video buffering fix G2b (`04702715`). Both are UNVERIFIED on device —
  the unchanged device test re-run decides them. G1 (word-tap) fix `b33b785d` is likewise
  UNVERIFIED on device. Run B's crash is still unverified.
- **"Not fixed here"** was already superseded by the G5 summary update in `6ece95a3`.
- This document remains the dated record of the 28–29 Nov automated pass (5/22 interrupted,
  no device row done). No new device evidence was produced in this pass.

`scripts/device_pass.py` booted `german-c1-api35` and connected to a physical
`SM-S918B` (Android 17). Raw evidence is in `docs/qa/device-pass-evidence/`.

## Findings fixed (committed and pushed)
1. `assertDoesNotExist` was imported as a top-level function; it is a member of
   `SemanticsNodeInteraction` — androidTest compile fixed (`195e197`).
2. KSP 2.3.6 broke Hilt's generated `Hilt_GermanC1App` (APK referenced but did
   not define it; app crashed on startup on emulator and phone). Reverted to
   KSP 2.3.5 and verified via `apkanalyzer dex packages` (`8d013cb`,
   root-cause note `docs/qa/hilt-ksp-235-regression-2026-11-29.md`).

## Open finding (media lane)
`PodcastTranscriptPlayerDeviceTest.localTranscriptProvenanceAndWordLookupRenderOnDevice`
fails on **both** devices at the `Hörweg – frei wählbar / Zusammenfassen`
workflow assertions: the node exists but is not displayed, and
`performScrollTo()` reports no parent with a Scroll SemanticsAction. That
indicates the workflow controls are rendered outside the visible viewport with
no scrollable ancestor in `PodcastPlayerCard`. Not fixed here — the component
belongs to the visual/media lane. The test file was left unmodified.

## Update — 29 Nov 2026 (G5; the record above is left intact)

- **Scroll fix LANDED (`2396fd8f`, 29 Nov 2026).** The "Not fixed here"
  finding above is superseded: `PodcastPlayerCard` now has a scrollable root
  and the nested transcript `LazyColumn` is bounded in height, so the workflow
  controls below the player header are reachable. A Robolectric regression
  test (`PodcastPlayerCardScrollTest.kt`) landed at `37a7a6f7`. Device
  verification of the fix is still pending — the unchanged device test re-run
  decides it.
- **Word-tap defect (G1) — fix LANDED, UNVERIFIED on device.** This summary
  did not record it: tapping a transcript cue did not invoke `onWordTapped`
  on either device — after the scroll fix the same device test progressed
  past the scroll failure and failed later at the word-tap assertion. The fix
  landed at `b33b785d` in `WordTapComponents.kt` at the time; the component
  moved on 2 Dec 2026 to `ui-components/.../TappableGermanText.kt`. The test file was left
  unmodified. Device verification pending — the unchanged device test re-run
  decides it.
- **Instrumented-suite status** (per
  `docs/qa/device-build-verification-2026-11-29.md`, verified live 29 Nov
  2026): Run A — 13 tests, 3 failures
  (`PodcastTranscriptPlayerDeviceTest.localTranscriptProvenanceAndWordLookupRenderOnDevice`,
  `assertIsDisplayed` at line 137; two `VideoNativePlaybackDeviceTest` tests,
  no node with test tag `video_play_pause`). Run B crashed during
  `PodcastPlaybackProbeTest` (`INSTRUMENTATION_CODE: 0`, no stack retained) —
  unverified, no fix assigned.

## Coverage
The full 22-test instrumented suite did not complete: a concurrent Gradle
daemon stop from the parallel agent interrupted the run at 5/22. Re-run after
that lane is idle. No device row in `device-checklist.md` was marked done.
