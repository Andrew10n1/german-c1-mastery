# WS09 — Final QA and release verification (23 Nov 2026)


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **The 929-test figure is frozen at 27 Nov 2026 evening** (`main` @ `291f323`). There is no
  full-suite run on `3ce0aa4` or later, and the unit-test suite does **not** compile at HEAD
  `373cb4f5` (lane F fixed 269/270 sites at `a7ac5317`; 1 error remains, `col_ges_095`). The
  "every failing group … is resolved on the current tree" sentence therefore describes the
  27 Nov tree, not the current one. This document remains a valid dated record of the 23 Nov
  verification.

> **Last status (27 Nov 2026):** historical verification of the 23 Nov tree. Since then the
> suite grew from 426 tests (63 failed) to 929 tests, 0 failures, 0 errors (27 Nov 2026 evening,
> `main` @ `291f323`), so every failing group listed below is resolved on the current tree;
> the per-failure analysis remains useful history. Do not cite the 63-failure figure as current.

Verification method: structural re-reads of every touched asset, greps, live HTTP checks of
external feed URLs, `./gradlew :app:testDebugUnitTest` (full suite), `./gradlew
:app:assembleDebug`. No prior completion report was trusted; everything below is from this
session's own runs.

## Build / release

| Check | Result |
|---|---|
| `:app:compileDebugKotlin` | PASS (after each WS03/04/05/08 change) |
| `:app:testDebugUnitTest` (full suite) | **426 tests, 63 failed, 38 skipped — identical on the pre-overhaul baseline tree** (verified by stashing all overhaul changes and re-running: same 63/426). The failures are pre-existing on `main` and untouched by WS02–WS08. |
| `:app:assembleDebug` | PASS after providing the missing `debug.keystore` (signing config expected it at repo root; copied the standard Android debug keystore). Output: `app/build/outputs/apk/debug/app-debug.apk` (28,791,278 bytes). |
| Largest failing groups (all pre-existing) | ExampleRobolectricTest 13, C1ContentExpansionIntegrityTest 9 (expects legacy `s2-data` bundle shape "nodes" — superseded by WS02; needs its fixture updated to the new 36-unit schema), AdaptiveLearningLoopTest 9, SavedWordSessionInjectionTest 8, VisualSource* 9. |

## Structural content checks (all PASS)

- Bundle: 36 units = 36 visual decks = 36 listening episodes; no duplicate ids; no orphan
  episodes; every episode URL https; no `c1x-*` listening stub <300 chars remains;
  `s2-data` gone, `s2-psy-attention` present.
- Reading: 8 standalone passages, 7 domains; `wordCount` matches actual text; every
  `correctIndex` in range.
- Speaking: 10 scenarios, no opener used more than 3×; structures/collocations complete.
- Writing: 26 prompts, zero "KI-generierter Musterabschnitt" boilerplate prefaces remain.
- Missions: every `podcastFeedId` either resolves to a live-verified feed (tagesschau 100s,
  SWR2 Wissen, DLF Der Tag — all HTTP 200 with audio enclosures) or is blank with an honest
  access note and a verified publisher landing page. Zero YouTube-search URLs remain.

## Honest limitations (documented, not fixed)

1. `C1ContentExpansionIntegrityTest` (9 failures) asserts the pre-WS02 bundle shape ("nodes"
   key). Its fixture is stale relative to the deliberate WS02 schema change — updating it is
   a test-fixture task, deferred so the overhaul commit stays reviewable.
2. The other ~54 failures exist on the unmodified baseline and were out of scope to fix
   here; they look environmental (Robolectric) rather than content-related, but that needs a
   dedicated pass to confirm.
3. Immersion-check UI (checkQuestionDe etc.) and segment-replay UI: documented in WS07/WS08
   as product decisions, still open.
4. Full 600–1000-word rewrites of the 8 REWRITE-disposition legacy readings: open (tracked).
5. Book bridges for `c1x-*` units: deliberately not invented (needs the physical books).
6. Real-device testing (§40): needs a physical device or Firebase Test Lab — unchanged.
7. The debug keystore was created locally for CI signing; for release builds the team's
   production keystore must be used.

## Workstream commit index (all on `main`)

- WS02 `cf389a20` · WS03 `fe93907f` · WS04 `d9bfce44` · WS05 `dab17802` · WS06 `ae0d1334` ·
  WS07 `2ca8f705` · WS08 `1b86f6b4` · WS09 this commit.
