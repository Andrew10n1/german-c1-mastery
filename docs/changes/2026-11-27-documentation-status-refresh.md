# 2026-11-27 — Documentation status refresh (all docs)

Deep status pass over every document. No product code changed in this pass; the docs now carry
a dated status block reflecting the repo as of 27 Nov 2026.

> **Superseded later the same day** by
> [2026-11-27-premium-visual-ux-mission](2026-11-27-premium-visual-ux-mission.md): the §47.7
> batch and the visual/UX mission that followed are committed, and the suite is now 159 classes /
> 929 tests / 0 failures (`main` @ `291f323`). Figures below are this pass's snapshot.

## Current repo state recorded in the docs

- `main` @ `9659fd4` (as recorded by that pass), the §47.7 Coach-hub + photography batch
  uncommitted on top — both have since been committed.
- Suite: `:app:testDebugUnitTest` = 157 classes, 915 tests, 0 failures, 0 errors, 79 skipped.
- Releases v1.2.4 and v1.2.5 on GitHub Releases with signed R8 `app-release.apk` (12.8 MB);
  upload keystore generated 27 Nov 2026, stored outside the repo.
- Session-start crash root-caused and fixed (`d8aa421`, `9659fd4`), shipped in v1.2.5.

## What each doc got

- `docs/README.md` — "Current state" rewritten for 27 Nov (engine precision batch, tier gate,
  reliability pass, diagnostics, Focus Stage visuals, photography, §47.7, still-open items).
- `README.md` — new "Status (27 Nov 2026)" section; the 26 Nov build line updated to the real
  current counts with the old figure kept as the dated original.
- `RELEASE_NOTES.md` — release-status header: what is actually published (v1.2.4/v1.2.5),
  what "Unreleased" covers, versionName/versionCode still 1.2.3/7.
- `docs/MASTER-SPEC.md` — pointer note: the spec is a baseline; status lives in traceability.
- `docs/qa/master-spec-traceability.md` — header updated: current baseline 915 tests on
  `9659fd4`; §47.7 section marked as describing the uncommitted batch.
- `docs/qa/device-checklist.md` — new 27 Nov workspace section: v1.2.5 carries the crash fix,
  device rows last exercised on 1.2.3 (25 Nov), a fresh device pass is outstanding.
- `docs/qa/QA_PROGRAM.md`, `docs/qa/performance-measurement.md`, `docs/qa/RELIABILITY_SYSTEM.md`,
  `docs/qa/offline-capability-map.md`, `docs/qa/theme-accessibility-audit.md`,
  `docs/qa/theme-regression-matrix.md`, `docs/qa/ws09-final-verification.md`,
  `docs/qa/pilot-reconciliation.md`, `docs/qa/lessons-2026-11-23-device-smoke.md` — dated
  last-status blocks separating historical evidence from the current tree.
- `docs/engine/adaptive-engine.md`, `docs/ui/ui-and-navigation.md`,
  `docs/visuals/themes-and-visuals.md`, `docs/data/data-flow.md`,
  `docs/architecture/app-architecture.md`, `docs/design/visual-and-daily-session-spec.md` —
  status blocks naming what was added on top of each guide (PrecisionCalibration,
  SessionPriorityPlanner, tier gate, Focus Stage, DomainHeroes, diagnostics export).
- `docs/CONTENT_MAP.md`, `docs/content/content-audit.md`, `docs/content/content-overhaul-audit.md`,
  `docs/content/media-linked-vocabulary-audit.md`, `docs/content/content-pipeline.md`,
  `docs/content/overhaul-tracker.md` — content marked unchanged by the 27 Nov work; tracker got
  a 27 Nov reconciliation section.

## Verification

- Documentation-only change; no build or test run required. The 915/0 figure cited throughout is
  the recorded `:app:testDebugUnitTest` result of 27 Nov 2026 on this tree's committed head.
