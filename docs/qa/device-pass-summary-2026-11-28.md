# Automated device pass — 28–29 Nov 2026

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

## Coverage
The full 22-test instrumented suite did not complete: a concurrent Gradle
daemon stop from the parallel agent interrupted the run at 5/22. Re-run after
that lane is idle. No device row in `device-checklist.md` was marked done.
