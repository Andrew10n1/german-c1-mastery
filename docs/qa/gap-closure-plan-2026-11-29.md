# Gap-closure plan — German C1 Mastery (29 Nov 2026)

## Current reconciliation — 30 Nov 2026

This plan is a historical work-order snapshot and must not be used as the current navigation or implementation summary. The shell is now Heute / Entdecken / Studio / Bibliothek. See [current product truth](../CURRENT-STATE-2026-11-30.md) for current responsibilities and acceptance criteria.

### 30 Nov source work and limits

- Source edits on `main` were made to Heute cover, Explore masthead, Studio, Bibliothek, Article Reader, Session Player and the app-shell dock predicate.
- The dock fix `467ff19` adds Article Reader overlay-state detection and immersive route checks in `MainActivity.kt`. The updated file was fetched after commit and the expected conditions were confirmed. This is source verification, not compile, test or device verification.
- The current visual work is incremental and **not a complete redesign**. Copy/layout adjustments do not satisfy the premium editorial experience acceptance criteria by themselves.
- No Kotlin compile, current Android unit/instrumented run or current device screenshot review is recorded for these commits. Earlier test counts are historical only.

### Immediate exit criteria

1. Run Kotlin compile and unit tests against current `main` on a functioning Android toolchain; report exact commit and results.
2. Add route/overlay regression coverage for dock hidden/visible states and back-stack restoration.
3. Device verify Article Reader and player dock behavior; confirm no overlap with system bars, gesture navigation, dialogs or keyboard.
4. Capture current screenshots for Heute, Entdecken, Studio, Bibliothek, Reader, Listening and Session; compare with the governing references.
5. Continue full experience redesign only after the actual rendered baseline is visible. Do not mark visual work complete from source diffs.


Built from the gap report the user sent 29 Nov 2026 14:14 CET (inventory + traceability + code audits) and the phased finish analysis that came with it. This is the tracked plan: owner, exit criteria and status per item. Nothing here is verified on a device unless it says so.

## Updates since 14:14 CET (29 Nov 2026, ~14:30 CET, HEAD `c3ea05e6`)

- **D1 DECIDED** ~14:26 CET — Antique Gold `#D2A452` on Obsidian `#111214`; amber `#E8A33D` superseded as the accent, lime `#D5FF55` out. The change is not yet in code (7-item coordinator applying it). Phase 2 styling is unblocked on palette; D2 (serif scope) is still open.
- **D7 DECIDED** ~14:29 CET — add ADJEKTIV_NOMEN + VERB_ADVERB to `C1Pillar`; user said yes. The fix is with the 7-item coordinator as an added item; G3 / Phase 0 is unblocked.
- **Deadline (fast plan, agreed ~14:24 CET): publishable on the Play Store by 20 Jan 2027** — lanes run in parallel; hard floor is Google's 14-day closed test, which cannot be shortened. The DaF reviewer is OFF the launch path: launch at content 9/15 with automated checks, the reviewer lifts it in the first update.
- **Fux mascot:** redrawn in the soft fluffy 3D-plush style of the reference image the user sent; user approved the plush style ~14:30 CET; video + Compose rebuild in progress, staged, lands with the experience-direction staging.
- **Experience-direction implementation COMPLETE** ~14:27 CET — all 10 sections + design system staged (52 files: 20 code + 9 test + 10 lane notes + 10 traceability items + governing doc + 2 base copies), NOT pushed. Landing held until the docs push lands, to avoid parallel-push clobbers. Antique Gold was NOT adopted in that staging (amber stays) — follow-up with the 7-item coordinator.
- **Build:** Codemagic build from `fe65fe90` started 14:09 CET; sign-in stuck at the emailed authentication-key step (automatic code entry failed its destination check every time, no approval card appeared); the user is completing sign-in in the browser; no result yet.
- **Traceability:** §27 dark-palette row moved VERIFIED → PARTIAL 29 Nov 2026 — its "lime system in use" claim was wrong (live code: amber `#E8A33D` at `ui/theme/Color.kt:127`); recount is now 39/64/0/16.
- **G1 fix LANDED as `c3ea05e6`** — transcript word-tap: the up is now observed in the `Main` pass in `WordTapComponents.kt`; new `WordTapGestureTest` unrun; the device re-run of `PodcastTranscriptPlayerDeviceTest` decides G1. That commit also added the visual-first "STAGED ONLY" correction to the traceability doc, so the docs push does not duplicate it.

## Corrections to the report (checked against live code/docs, 29 Nov 2026)

- **G3 "11 test errors" is SUPERSEDED.** `docs/qa/device-build-verification-2026-11-29.md` §3 says so itself: Lane F re-ran the compile and found 270 unresolved-reference sites in 32 files; 269 were fixed at `a7ac5317` and exactly 1 error remains (`VocabularySourcesTest.kt:48/53`, `col_ges_095`), whose fix is a `C1Pillar` taxonomy change needing owner approval + a JDK/compile check. The "11 errors" figure was an earlier partial-compile count.
- **G1 is the TRANSCRIPT tap, not the article reader.** Tapping a transcript cue does not invoke `onWordTapped` (`tappedWord` stays null) on both devices; wiring exists at `PodcastTranscriptPlayer.kt:1277–1290`. The article-reader tap-word panel (traceability L461) is a separate, working surface. Correction forwarded to the 7-item coordinator 14:14 CET.
- **README "out of date" is stale.** README was rewritten and pushed 29 Nov 2026 as `fe65fe90` (Sonare brand, experience direction as the goal, Room 3→26, current status). The report's README complaints predate that push.
- **Stale traceability rows to fix:** L537 (lime `#D5FF55` "verified in use" — code uses amber `#E8A33D`, `ui/theme/Color.kt:127`), L604 (unit tests 654 passing, 25 Nov), L393/L409/L433/L446–449 (rely on 23–25 Nov device runs; the 29 Nov instrumented run has 3 failures + 1 crash).

## Decisions the owner has to make

| # | Decision | Options | Status |
|---|---|---|---|
| D1 | Palette / accent | Amber `#E8A33D` on ink `#0E1116` (code + redesign directive §1.4) vs Antique Gold `#D2A452` on Obsidian `#111214` (experience direction) vs lime `#D5FF55` (old spec — ruled out by the directive) | DECIDED 29 Nov 2026 ~14:26 CET — Antique Gold `#D2A452` on Obsidian `#111214`; amber superseded, lime out. Change not yet in code (7-item coordinator applying it). |
| D2 | Serif scope | Serif headlines throughout (art direction) vs serif reserved for stories and insights (experience direction) | OPEN |
| D3 | Percentages in progress copy | Whether percentages may appear at all, given "never invent proficiency percentages" | OPEN — audit against the rule first (Phase 1) |
| D4 | Onboarding | Delete (directive §4.3 default; user ordered delete 29 Nov 2026) vs wire in | DECIDED — delete (7-item coordinator, item 7) |
| D5 | Backend for API keys | Spec §: "secure backend for keys" — needs owner approval; not started | OPEN |
| D6 | Photo licences + second hero set | G6/G7 — 8 more photos + credits, sourced/licensed by the owner | OPEN — needs owner (7-item coordinator, item 5, does the verification) |
| D7 | C1Pillar taxonomy | Add ADJEKTIV_NOMEN + VERB_ADVERB (fixes the last unit-test compile error) | DECIDED 29 Nov 2026 ~14:29 CET — user said yes; fix with the 7-item coordinator as an added item. |

## Phase 0 — Make the build trustworthy (first: nothing else can be verified without it)

| Item | Owner | Exit criteria | Status |
|---|---|---|---|
| Fix last unit-test compile error (G3) | 7-item coordinator | `VocabularySourcesTest.kt:48/53` compiles; D7 DECIDED 29 Nov 2026 ~14:29 CET | IN PROGRESS — D7 decided; fix added to the 7-item coordinator's batch; still needs a JDK/compile check |
| Restore CI or a local gate that runs the unit suite and records the result (G12) | owner (desktop) + agent | A green suite run recorded with commit SHA | BLOCKED — CI minutes used up; self-hosted runner + workflows live, results not yet readable |
| Re-run instrumented suite on device; fix word-tap + video failures (G1, G2) and the crash (G18) | 7-item coordinator | G1 fixed in code + test green; G2 video tests pass; G18 re-run before any fix is assigned | IN PROGRESS — G1 fix landed as `c3ea05e6` (device re-run decides G1); G2/G18 need a device run |
| Correct the stale traceability rows (L537, L604, L393/L409/L433/L446–449) | 7-item coordinator | Dated correction notes, recount re-proved | IN PROGRESS — visual-first note correction is in the coordinator's first traceability update |
| Codemagic build from current HEAD | agent (running) | Green build + APK to the user | IN PROGRESS — build started 14:09 CET from `fe65fe90`; sign-in stuck at the emailed authentication-key step (automatic code entry failed its destination check every time, no approval card appeared); the user is completing sign-in in the browser; no result yet |

## Phase 1 — Make the learning signals honest (highest leverage for the coach)

| Item | Exit criteria | Status |
|---|---|---|
| Exclude SRS self-ratings (0/45/75/95) from pillar mastery (DiagnosticController.kt ~3672, ~3340) + test | Self-ratings no longer move pillar mastery; test proves it | DONE (29 Nov 2026) |
| Audit percentage figures in progress copy vs "never invent proficiency percentages" (D3) | Every % either evidence-backed or removed | NOT STARTED |
| Make content review independent of the generator, or record its limits honestly (AiOutputGuard + ContentGate) | Review independence documented or the limit stated in the docs | NOT STARTED |
| Generate the missing Room schema exports (migrations 3–14, 17, 24, 26); un-ignore migration tests | Schema exports committed; @Ignored migration tests (MigrationChainTest.kt 51, 103, 247–288) running | NOT STARTED |
| Move release signing off the debug keystore (password "android" hard-coded in app/build.gradle.kts:61–66, 79–82) | Release signed with a dedicated key + real password; hard-coded password gone | NOT STARTED |
| Fix applicationId `com.aistudio.germanc1.vxmqpl` (leftover template ID) before release | New application ID; changing it after release breaks updates, so this is now-or-never | NOT STARTED |
| ai-repair.yml: stop committing LLM-written patches to main with no human review | Human review gate on the workflow, or the workflow disabled | NOT STARTED |
| NonBinaryEvidence.fromRawEvidence: stop swallowing all exceptions into empty evidence | Corrupt records surface instead of failing silently | DONE (29 Nov 2026) |

## Phase 2 — Make practice visual (work in order of use)

| Item | Exit criteria | Status |
|---|---|---|
| Daily session beats (`InteractiveExercise`, 6 call sites) + Üben hub | Sentence at the centre; learner taps the word/slot; explanation inside the sentence, per the direction | NOT STARTED — needs D1/D2 settled first |
| Placement + transfer cards | Same treatment as the session beats | NOT STARTED |
| Ratify palette + serif (D1, D2) before styling | Owner decision recorded with date | D1 DECIDED 29 Nov 2026 ~14:26 CET (Antique Gold); D2 serif scope still OPEN |

## Phase 3 — Finish the experience surfaces

| Item | Exit criteria | Status |
|---|---|---|
| Rebuild Entdecken as per-format editorial layouts, not tabs (G20) | Entdecken matches direction §02 | IN PROGRESS — 7-item coordinator, item 3 (with the experience-direction run) |
| Redesign exercise surfaces vs the direction | Matches direction §05–§07 | IN PROGRESS — 7-item coordinator, item 3 |
| Onboarding: delete (D4) | `OnboardingIntroScreen` gone, no dead references | IN PROGRESS — 7-item coordinator, item 7 |
| Redesign AI training, exam simulation, paywall | Each matches the direction; radar chart kept only if it changes the next action | NOT STARTED |
| Replace placeholder artwork (G19, RepoModels.kt, 2 sites) | Real licensed teaching visuals, no "placeholder" copy | IN PROGRESS — 7-item coordinator, item 7 |

## Phase 4 — Media quality

| Item | Exit criteria | Status |
|---|---|---|
| Video native playback wherever the source allows; label embed fallbacks (G8) | Native where resolvable; WebView/static-cover fallbacks labelled | NOT STARTED |
| Clear photo licences + credit lines (G6, G7); source second hero set | Every photo/font licence verified; credits correct; 8 more heroes + credits | IN PROGRESS — 7-item coordinator, item 5 |
| Contrast over photos (G17) + scrims | Real-device screenshots checked; scrims where contrast fails | IN PROGRESS — 7-item coordinator, item 2 (needs user screenshots) |
| Session-stage backdrop + story dialogue contrast decision (G9) | Design decision recorded, then applied | OPEN |

## Phase 5 — Broaden coach adaptation

| Item | Exit criteria | Status |
|---|---|---|
| Cross-activity learner model (traceability L379, L518 "NOT ASSESSED") | Model built and assessed | NOT STARTED |
| Decide whether the coach may read fuller article text (currently only feed summaries reach Gemini) | Owner decision + licence check, documented | NOT STARTED |
| Document the source allowlist; scheduled discovery only if needed | Allowlist doc exists | NOT STARTED |
| Measure whether adaptation helps (G15 Discussion rich-session effect, G16 FSRS diagnostic-path caveat) | Measured, not predicted | NOT STARTED |

## Phase 6 — Gates

| Item | Exit criteria | Status |
|---|---|---|
| Device screenshots per screen, checked against the five tests, approved as baselines (G14) | First baseline set approved by the user | IN PROGRESS — 7-item coordinator, item 6 (prepares; user approves) |
| Performance baseline (G4) | Real-device baseline collected and labelled (unminified vs release) | NOT STARTED — macrobenchmark blocked on battery + self-instrumentation |
| Human review of content (G13) | Teacher/DaF review — out of scope for the agent, left alone per user instruction | DEFERRED to the first update — OFF the launch path (decided 29 Nov 2026): launch at content 9/15 with automated checks; the reviewer lifts it in the first update |

## Standing limits (unchanged)

No compile, no unit-test run, no CI, no device run, no screenshots, no approved visual baselines, no performance baseline in this pass. Every item above is a reading of the source and the trackers, not a test result. Teacher review stays untouched. Scores stay out of 15, target 15/15, 10 is the floor. Progress is one % number when asked — last stated 65% (13:57 CET). Deadline (fast plan, agreed 29 Nov 2026 ~14:24 CET): publishable on the Play Store by 20 Jan 2027 — lanes run in parallel; hard floor is Google's 14-day closed test. Fux mascot: redrawn in the soft fluffy 3D-plush style of the reference image the user sent; user approved the plush style ~14:30 CET; video + Compose rebuild in progress, staged, lands with the experience-direction staging. Experience-direction implementation COMPLETE 29 Nov 2026 ~14:27 CET (52 files staged, NOT pushed; landing held until the docs push lands).
