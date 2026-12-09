# CLAUDE.md — Sonare handover (updated 9 Dec 2026)

> 9 Dec 2026 update: main is at `dcbd9d92` (batches 5-8). The current-state section below is partly stale;
> read `docs/instinct/2026-12-09-handover.md` first (open branches, batch 9 gate, CI shard-3 hang, phone tests,
> owner decisions) and `docs/instinct/2026-12-09-app-audit-10-to-20.md` / `...-bug-audit.md`.

Handover package for taking Sonare over in Claude Code. Read `AGENTS.md` and
`docs/quality/AGENT-STANDARD.md` first; they are binding. This file is the
current-state snapshot: where main stands, what is open, which decisions only
the owner can make, and how the build/CI/emulator gate actually works today.

## Product
Sonare — a German C1 mastery app for Andrew (private distribution only).
- Android, Kotlin, Jetpack Compose. `applicationId = com.aistudio.germanc1.vxmqpl`,
  minSdk 24, targetSdk 36, versionName 1.2.6. API-24-safe code only
  (`java.time` costs NewApi lint errors; use the existing desugaring patterns).
- Modules: `app`, `domain-engine`, `data-app`, `core-diagnostics`, `ui-components`,
  `ui-media`, `ui-visual-learning` (module-scoped CI tasks in `.github/workflows/ci.yml`).
- Art direction: violet-only (Palette B). Accent themes are retired. Gold `#D2A452`
  is a semantic highlight only, never a theme.
- Tests: Robolectric unit shards + screenshot ("shot") tests. Compose `clickable`
  merges descendants' semantics — query with `useUnmergedTree`. In this Compose
  version `assertDoesNotExist()` is a member, not an import.

## Owner rules (binding, from Andrew)
1. No AI-written learner content presented as human-authored. Model-drafted items
   are allowed only when labelled "modellgeschätzt". Prefer real, sourced material
   with provenance. AI is for assessment/feedback features, not content.
2. Free only. No paid APIs, no spend.
3. Private distribution (since 3 Dec 2026): no Impressum/legal screens, no store
   listing, no public release.
4. Honest labels over polished pretense. Nothing is "done" until emulator-verified
   on the exact commit. No APK before RC smoke is green on the exact tip.
5. Never: force-push to main, do irreversible deletions, touch signing config.
6. Current content direction (7 Dec 2026): exam prep is dropped as a focus
   ("Fuck exam prep. Fix the real listening and speaking content."). Exams are
   hidden in the app (see below). Real listening and real speaking content is the
   top priority; free, legitimately usable sources only (link/embed/stream over
   copying where terms are unclear).
7. Licences (8 Dec 2026, Andrew): the app is personal use only, so licence gating is dropped. Any
   freely reachable German audio/video/article source may be used; licence chips and licence
   buttons are removed from the podcast screens (source credit stays). Free-only (rule 2) and
   no unlabelled AI-written learner content (rule 1) still apply.

## Build / CI / gate (as it actually operates)
- Workflows: `.github/workflows/ci.yml` ("Android CI", id 425561454) — dispatch
  with `inputs.full=true` to also run Android lint + the macrobenchmark R8 gate;
  `rc-smoke.yml` (id 441941171) — emulator RC walk on a built APK; plus syntax
  precheck and compile check on push.
- Merge gate used to date (every merge to main):
  1. CI green on the exact commit to be merged.
  2. Lint job fails at baseline — that is expected. Gate = counts at baseline in
     the lint job LOG: 41 app errors / 69 warnings, 7 audio errors / 6 warnings,
     with no new entries (the only allowed file:line entries today are
     `CoachHomeScreen.kt:176` and `StreamingAsrService.kt:432`).
  3. Screenshot job is red only on the "Compare baselines and enforce outcomes"
     job (always red; known non-code).
  4. Create rollback tag `rollback-pre-<name>` on pre-merge main BEFORE merging.
  5. Fast-forward merge to main only; one merge at a time.
- Known non-code reds, all clear via rerun-failed-jobs: config-cache 21s
  BUILD FAILED, Maven 429, Robolectric android-all 429, runner cancels (often
  unit shard 3/3), TouchTargetAuditTest welcome-wait timeout, occasional single
  shots lane flake.
- Emulator smoke harness: `tools/emulator/rc_walk.py` (+ siblings in
  `tools/emulator/`). It depends on literal UI strings/tags (dock labels, Studio
  tile labels, "Prüfung starten", "Weiter"). Any UI change must update it in the
  same slice or smoke goes red.
- APK: GitHub artifact zip from the `personal-apk` job; extract fully.

## Current state (7 Dec 2026)
- main contains: 4-tab dock (Heute/Entdecken/Studio/Bibliothek), tiles slice,
  audit docs, FSRS personalizer slices 1+2 (file-backed log + weights in
  filesDir/fsrs, staged fit at 100/200/400 reviews with held-out acceptance,
  charging+idle 24h worker; live, no UI), rc_walk harness fix, item lift 10/46.
  RC smoke green on b76115b4 (run 47744170353).
- Exams are hidden behind one reversible flag: `ExamFeature.enabled = false`
  (`app/src/main/java/com/example/ExamFeature.kt`). Studio shows 5 tool tiles
  (no "Prüfung"), Fortschritt > Werkzeuge has no "Prüfungstraining" row. No exam
  route is reachable; all code/content/routes remain. Flip the flag to restore.
  See `docs/instinct/2026-12-07-exams-hidden.md`.
- Rollback tags: rollback-pre-tiles, -pre-audit, -pre-fsrsp, -pre-fsrsp2,
  -pre-rcwalk, -pre-lift10, -pre-exams-hidden.

## Open items and owner decisions
- STOPPED per owner (7 Dec): item lift at 14/46 on branch
  `feat/track-a3-item-lift-5` @ a41bf0b7 — pushed, NOT merged, keep it. Goethe
  Lesen Teil 4 and Sprachbausteine: blocked on real sources; owner decision
  needed (which legitimate licensed source may be used) before any exam work
  resumes. Exam mocks unchanged.
- TOP PRIORITY: real listening + real speaking content. Audit + starter source
  catalogue: `docs/instinct/2026-12-07-listening-speaking-audit.md`. Wiring is
  NOT started. Owner rule: no AI-written content; where a source cannot be
  legitimately used it is marked "needs source" with the exact decision to make.
- FSRS personalizer follow-ups: learner-visible status + rollback UI; log
  pronunciation cards into the same observation stream.
- Bug sweep (error handling, offline, persistence, edge cases): not started.
- Placement / listening / writing gap audit: not started.
- Lint baseline cleanup (41/69 + 7/6): not scheduled; counts must not grow.

## How to run things
- Real reading pipeline: `python3 scripts/fetch_real_readings.py` (see
  `docs/instinct/track-a2-pipeline.md`); offline tests
  `python3 scripts/test_fetch_real_readings.py`.
- Unit tests: `./gradlew :app:testDebugUnitTest` (sharded in CI 1-3/3).
- Full CI dispatch (needs a repo PAT): POST
  `repos/Andrew10n1/german-c1-mastery/actions/workflows/425561454/dispatches`
  `{"ref":"<branch>","inputs":{"full":"true"}}`; RC smoke:
  `workflows/441941171/dispatches {"ref":"main"}`.
- Untracked by design: `c1_exam_mocks.json`, `c1_exam_model_answers.json`
  (kept out of git). Do not add.

## Pause note (7 Dec 2026)
All Instinct workstreams are paused at this handover (content, design, FSRS,
bug sweep, lane workers). When you (Claude Code) take over, you are the only
writer to main; resume items from "Open items" one at a time under the gate
above. If Instinct work resumes in parallel later, agree branch ownership
first — the collisions to avoid are shared screens (Studio/Fortschritt grids),
`rc_walk.py` string/tag expectations, and the exam flag.
