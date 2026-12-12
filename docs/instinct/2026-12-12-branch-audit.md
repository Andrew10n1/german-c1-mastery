# Branch audit, 12 Dec 2026

Read-only audit of all 613 remote branches against main `7f172bef`. **Nothing was deleted.** Per-branch data
(tip, last commit, commits ahead, unique patches, merge result, reason): `2026-12-12-branches.csv`.

## Method
On a full (unshallowed) clone:
- **merged**: branch tip is an ancestor of main.
- **unique patches**: `git cherry origin/main <branch>` lines starting `+` (commits whose patch is not on main).
- **merge into main**: `git merge-tree --write-tree origin/main <branch>`: `noop` (merging changes nothing),
  `adds:N` (clean, touches N files) or `conflict:N`.
- **subsumed**: the tip is an ancestor of another unmerged branch, so that branch carries all its commits.

Note: main's history is intact (3,623 commits). Older notes saying the old branches "share no merge-base with
main" came from a shallow clone; they do share one.

## Summary
| Verdict | Count | Meaning |
|---|---|---|
| D1 dead: merged | 379 | tip already in main |
| D2 dead: content on main | 26 | every commit patch-equivalent on main, or merge is a no-op (squash-merged) |
| D3 dead: scratch | 22 | `scratch/`, `render/`, `probe/`, `shots/`, diagnostics, "never merge", `master` (workspace stub) |
| D4 dead as a branch | 65 | all commits live in a descendant branch (mostly the `qa/phase2-*` stack and the 3 Dec `fix/*-r6x` lanes inside `feat/reminder-policy`) |
| S stale | 55 | unique commits, last touched 6 Dec or earlier, conflict with today's main; superseded by later work |
| K keep: rollback | 41 | `rollback/*`, `rollback-pre-premium-redesign`; never delete |
| L live / decide | 24 | see below |

So about 492 are dead outright (D1-D4), 55 more are very likely dead (S), and 24 need a look.

## Live or needs a decision (L)
| Branch | Last | Ahead | What | Suggestion |
|---|---|---|---|---|
| `claude/heute-step-consistency` | 12 Dec | 3 | Heute kicker matches the path rail; Bildergalerie ring fix | live, CI + RC running |
| `claude/heute-review-render` | 12 Dec | 3 | preview renders only | dead once looked at |
| `claude/video-poster-preview` | 12 Dec | 1 | preview renders only | dead |
| `qa/phase2-nacht-release-gate` | 11 Dec | 32 | tip of the `qa/phase2-*` stack: Nacht theme, session window, editorial shelves, placement walk | owner: rebase onto main or retire (conflicts in 9 files) |
| `qa/phase2-responsive-session` | 11 Dec | 21 | second tip of the same stack | same decision |
| `qa/phase2-audio-intake` | 11 Dec | 1 | podcast browsing scannable | small, merges clean |
| `qa/settled-screen-evidence`, `qa/personal-apk-install-smoke`, `qa/personal-build-no-upload` | 11 Dec | 1-2 | QA evidence / CI APK smoke | decide with the phase2 stack |
| `claude/redesign-session-player` | 11 Dec | 2 | session slice 1 (lit tiles) | probably superseded by the merged session redesign; 47 conflicts |
| `claude/content-audit-500479` | 11 Dec | 1 | content/fetching audit doc | merge (doc only, clean) |
| `claude/engine-audit-42d665` | 11 Dec | 2 | engine audit doc (its failing test is on main) | merge the doc |
| `work/freeze-watchdogs` | 10 Dec | 6 | HangWatchdogRule (+ already-squashed planner/placement/watch commits) | likely superseded by the 4-shard split; check |
| `candidate/unlock-words` (+ `candidate/reading-mode`) | 10 Dec | 3 | "Wörter, die dir zum Lesen noch fehlen", reading mode | never gated; decide |
| `candidate/error-taxonomy` | 10 Dec | 1 | Fehlertyp-Übersicht im Fehler-Journal | never gated; decide |
| `claude/youtube-channels`, `test/youtube-on-main` | 9 Dec | 10 / 3 | in-app YouTube | blocked: embed error 150, needs a phone test |
| `claude/app-audit`, `claude/bug-audit`, `claude/grammar-sources` | 9 Dec | 1-3 | docs | merge or drop |
| `claude/grammar-passiv-dativ` | 9 Dec | 2 | build-output cleanup commits | dead (9 Dec note: content already squashed in, never merge) |
| `claude/exercise-types` | 8 Dec | 3 | exercise-kind generators (2 unique patches) | check against main, likely superseded |
| `claude/session-real-media` | 8 Dec | 1 | design note doc | merge or drop |
| `feat/track-a3-item-lift-5` | 7 Dec | 6 | exam item lift 14/46 | KEEP (owner, 7 Dec) |

## Dead and stale branches
D1 (379 merged) is only summarised by prefix at the end; the CSV lists every one.

### D2 (26)

- `candidate/robolectric-harness-clean` 2026-12-10, 0 unique patches
- `ci/rc-walk-6` 2026-12-05, 1 unique patches
- `ci/vm-root` 2026-12-05, 0 unique patches
- `claude/a11y` 2026-12-09, 0 unique patches
- `claude/bug-fixes` 2026-12-09, 0 unique patches
- `claude/podcast-clips` 2026-12-09, 0 unique patches
- `claude/real-listening` 2026-12-09, 0 unique patches
- `feat/lane-l-stability` 2026-12-03, 0 unique patches
- `feat/tail` 2026-12-06, 0 unique patches
- `feat/v33` 2026-12-06, 0 unique patches
- `integ/r16` 2026-12-03, 0 unique patches
- `integ/r21` 2026-12-03, 0 unique patches
- `integ/r24` 2026-12-03, 0 unique patches
- `integ/r28` 2026-12-03, 0 unique patches
- `integ/r49` 2026-12-03, 0 unique patches
- `integ/r52` 2026-12-03, 0 unique patches
- `integ/r54` 2026-12-03, 0 unique patches
- `qa/discovery-and-debrief-verified` 2026-12-11, 0 unique patches
- `qa/discovery-navigation` 2026-12-11, 0 unique patches
- `qa/discovery-navigation-verified` 2026-12-11, 0 unique patches
- `qa/discovery-walk-verified` 2026-12-11, 0 unique patches
- `qa/heute-editorial` 2026-12-11, 0 unique patches
- `tool/walk-7` 2026-12-06, 0 unique patches
- `work/batch2-copy` 2026-12-08, 0 unique patches
- `work/ds-consolidation` 2026-12-10, 1 unique patches
- `work/robolectric-harness-guard` 2026-12-10, 0 unique patches

### D3 (22)

- `experiment/10-learner-simulation` 2026-12-03, 2 unique patches
- `fix/colour-options-r67` 2026-12-03, 15 unique patches
- `fix/fox-coach-r68` 2026-12-03, 16 unique patches
- `fix/fox-flat-r64` 2026-12-03, 15 unique patches
- `fix/reader-deck-r65` 2026-12-03, 15 unique patches
- `master` 2026-11-29, 1 unique patches
- `probe/fontscale-audit` 2026-12-03, 1 unique patches
- `render/heute-after` 2026-12-04, 3 unique patches
- `render/heute-before` 2026-12-04, 2 unique patches
- `scratch/diag-bounded-fork20` 2026-12-10, 3 unique patches
- `scratch/diag-bounded-fork30` 2026-12-10, 3 unique patches
- `scratch/diag-fork-bisect-1` 2026-12-10, 3 unique patches
- `scratch/diag-fork-bisect-2` 2026-12-10, 3 unique patches
- `scratch/diag-fork-bisect-3` 2026-12-10, 3 unique patches
- `scratch/diag-fork-bisect-4` 2026-12-10, 3 unique patches
- `scratch/diag-fork-bisect-5` 2026-12-10, 3 unique patches
- `scratch/diag-fork-bisect-6` 2026-12-10, 3 unique patches
- `scratch/diag-fork-bisect-7` 2026-12-10, 3 unique patches
- `scratch/diag-heutecover` 2026-12-10, 1 unique patches
- `scratch/diag-pass7` 2026-12-10, 1 unique patches
- `scratch/diag-replay-fresh-fork` 2026-12-10, 1 unique patches
- `shots/s4-renders` 2026-12-05, 23 unique patches

### D4 (65)

- `candidate/reading-mode` 2026-12-10, 2 unique patches (inside `candidate/unlock-words`)
- `feat/business-hero-commons` 2026-12-04, 2 unique patches (inside `shots/s4-renders`)
- `feat/collocation-deck` 2026-12-04, 1 unique patches (inside `feat/collocation-cleanup`)
- `feat/cum42` 2026-12-06, 1 unique patches (inside `feat/cum43`)
- `feat/lane-i-setup` 2026-12-03, 5 unique patches (inside `feat/lane-i-fonts`)
- `feat/lane-i-tokens` 2026-12-03, 8 unique patches (inside `feat/lane-i-fonts`)
- `feat/lane-l-buttons` 2026-12-03, 12 unique patches (inside `feat/reminder-policy`)
- `feat/lane-m-fachgebiet-shots` 2026-12-03, 1 unique patches (inside `integ/r51`)
- `feat/lane-m-heute` 2026-12-03, 4 unique patches (inside `feat/lane-m-scene`)
- `feat/lane-m-scene` 2026-12-03, 17 unique patches (inside `feat/reminder-policy`)
- `feat/lane-m-sprechen` 2026-12-03, 1 unique patches (inside `feat/lane-m-heute`)
- `feat/lane-n-heute-progress` 2026-12-03, 16 unique patches (inside `prep/lane-n-heute-progress-onto-r76`)
- `feat/phoneme-enum-extension` 2026-12-04, 10 unique patches (inside `shots/s4-renders`)
- `feat/placement-skill-profile` 2026-12-04, 11 unique patches (inside `shots/s4-renders`)
- `feat/pronunciation-bank` 2026-12-04, 7 unique patches (inside `feat/phoneme-enum-extension`)
- `feat/vocab-ext-C001` 2026-12-04, 3 unique patches (inside `feat/cloze-verb-matcher`)
- `fix/app-id-sonare-r73` 2026-12-03, 1 unique patches (inside `feat/reminder-policy`)
- `fix/colours-r69` 2026-12-03, 17 unique patches (inside `feat/reminder-policy`)
- `fix/decisions-r62` 2026-12-03, 14 unique patches (inside `feat/reminder-policy`)
- `fix/flatten-r61` 2026-12-03, 9 unique patches (inside `feat/reminder-policy`)
- `fix/fontscale-large-text` 2026-12-03, 8 unique patches (inside `feat/reminder-policy`)
- `fix/heute-empty-redesign-r71` 2026-12-03, 5 unique patches (inside `feat/reminder-policy`)
- `fix/heute-lesen-band` 2026-12-04, 2 unique patches (inside `render/heute-after`)
- `fix/legal-minimal-r74` 2026-12-03, 1 unique patches (inside `feat/reminder-policy`)
- `fix/no-key-ux-r75` 2026-12-03, 1 unique patches (inside `feat/reminder-policy`)
- `fix/paper-cream-r66` 2026-12-03, 15 unique patches (inside `feat/reminder-policy`)
- `fix/release-polish-r72` 2026-12-03, 1 unique patches (inside `feat/reminder-policy`)
- `fix/remove-fox-r68` 2026-12-03, 2 unique patches (inside `feat/reminder-policy`)
- `fix/sweep-r60` 2026-12-03, 8 unique patches (inside `feat/reminder-policy`)
- `integ/r76` 2026-12-03, 46 unique patches (inside `feat/reminder-policy`)
- `integ/s1` 2026-12-04, 16 unique patches (inside `integ/s2`)
- `integ/s2` 2026-12-04, 19 unique patches (inside `integ/s3`)
- `integ/s3` 2026-12-04, 20 unique patches (inside `integ/s3-wiring`)
- `prep/lane-m-scene-onto-r76` 2026-12-03, 63 unique patches (inside `feat/reminder-policy`)
- `prep/reader-deck-r65-onto-r76` 2026-12-03, 47 unique patches (inside `feat/reminder-policy`)
- `qa/phase2-coach-close` 2026-12-11, 17 unique patches (inside `qa/phase2-editorial-shelves`)
- `qa/phase2-complete-evidence` 2026-12-11, 24 unique patches (inside `qa/phase2-honest-debrief`)
- `qa/phase2-editorial-discovery` 2026-12-11, 8 unique patches (inside `qa/phase2-coach-close`)
- `qa/phase2-editorial-shelves` 2026-12-11, 18 unique patches (inside `qa/phase2-feedback-test`)
- `qa/phase2-feedback-test` 2026-12-11, 19 unique patches (inside `qa/phase2-responsive-session`)
- `qa/phase2-honest-debrief` 2026-12-11, 26 unique patches (inside `qa/phase2-nacht`)
- `qa/phase2-library-settings-journey` 2026-12-11, 16 unique patches (inside `qa/phase2-coach-close`)
- `qa/phase2-nacht` 2026-12-11, 28 unique patches (inside `qa/phase2-nacht-cover-fit`)
- `qa/phase2-nacht-cover-fit` 2026-12-11, 30 unique patches (inside `qa/phase2-nacht-placement`)
- `qa/phase2-nacht-gated` 2026-12-11, 29 unique patches (inside `qa/phase2-nacht-cover-fit`)
- `qa/phase2-nacht-placement` 2026-12-11, 31 unique patches (inside `qa/phase2-nacht-release-gate`)
- `qa/phase2-narrow-device` 2026-12-11, 22 unique patches (inside `qa/phase2-complete-evidence`)
- `qa/phase2-prediction-opening` 2026-12-11, 13 unique patches (inside `qa/phase2-coach-close`)
- `qa/phase2-progress-walk` 2026-12-11, 14 unique patches (inside `qa/phase2-coach-close`)
- `qa/phase2-readable-dock` 2026-12-11, 27 unique patches (inside `qa/phase2-nacht`)
- `qa/phase2-return-to-caller` 2026-12-11, 25 unique patches (inside `qa/phase2-honest-debrief`)
- `qa/phase2-session-editorial` 2026-12-11, 5 unique patches (inside `qa/phase2-coach-close`)
- `qa/phase2-session-journey` 2026-12-11, 15 unique patches (inside `qa/phase2-coach-close`)
- `qa/phase2-session-opening` 2026-12-11, 1 unique patches (inside `qa/phase2-coach-close`)
- `qa/phase2-session-response` 2026-12-11, 3 unique patches (inside `qa/phase2-coach-close`)
- `qa/phase2-session-window` 2026-12-11, 4 unique patches (inside `qa/phase2-coach-close`)
- `qa/phase2-single-lead` 2026-12-11, 23 unique patches (inside `qa/phase2-complete-evidence`)
- `qa/phase2-speaking-scene` 2026-12-11, 6 unique patches (inside `qa/phase2-coach-close`)
- `qa/phase2-studio-index` 2026-12-11, 11 unique patches (inside `qa/phase2-coach-close`)
- `qa/phase2-task-first-scene` 2026-12-11, 9 unique patches (inside `qa/phase2-coach-close`)
- `qa/phase2-user-journey` 2026-12-11, 12 unique patches (inside `qa/phase2-coach-close`)
- `work/feeds` 2026-12-09, 4 unique patches (inside `claude/youtube-channels`)
- `work/placement-four-skill` 2026-12-10, 1 unique patches (inside `work/freeze-watchdogs`)
- `work/planner-review` 2026-12-10, 2 unique patches (inside `work/freeze-watchdogs`)
- `work/watch-mode` 2026-12-10, 1 unique patches (inside `work/freeze-watchdogs`)

### S (55)

- `ci/aincond` 2026-12-05, 1 unique patches
- `ci/flaky-tests` 2026-12-05, 1 unique patches
- `ci/vm-shutdown` 2026-12-05, 1 unique patches
- `commute/mode-v1` 2026-12-04, 2 unique patches
- `coord/session-skip-reconciliation` 2026-11-27, 1 unique patches
- `feat/audit-24` 2026-12-05, 1 unique patches
- `feat/audit-5` 2026-12-05, 1 unique patches
- `feat/cloze-verb-matcher` 2026-12-04, 5 unique patches
- `feat/collocation-cleanup` 2026-12-04, 3 unique patches
- `feat/comeback-mode` 2026-12-04, 4 unique patches
- `feat/content-hoeren-2` 2026-12-05, 1 unique patches
- `feat/coverage-targeting` 2026-12-04, 6 unique patches
- `feat/cum43` 2026-12-06, 1 unique patches
- `feat/exam-mocks` 2026-12-04, 1 unique patches
- `feat/fsrs-fitting` 2026-12-04, 2 unique patches
- `feat/heute-reader-player-redesign` 2026-12-01, 4 unique patches
- `feat/lane-a-bankloader` 2026-12-03, 12 unique patches
- `feat/lane-i-fonts` 2026-12-03, 9 unique patches
- `feat/lane-j-sessions` 2026-12-03, 2 unique patches
- `feat/lane-l-buttons-before` 2026-12-03, 2 unique patches
- `feat/lane-m-bankloader-proof` 2026-12-03, 1 unique patches
- `feat/lane-p-hardening` 2026-12-03, 1 unique patches
- `feat/lowtime-onboarding` 2026-12-04, 2 unique patches
- `feat/milestone-engine` 2026-12-04, 1 unique patches
- `feat/narrow-reading` 2026-12-04, 2 unique patches
- `feat/placement-matching` 2026-12-04, 2 unique patches
- `feat/production-dose-planner` 2026-12-04, 2 unique patches
- `feat/production-share` 2026-12-04, 1 unique patches
- `feat/reminder-policy` 2026-12-04, 71 unique patches
- `feat/session-dead-time` 2026-12-04, 1 unique patches
- `feat/session-variety` 2026-12-04, 75 unique patches
- `feat/skill-mastery` 2026-12-03, 1 unique patches
- `feat/speaking-dose` 2026-12-04, 1 unique patches
- `feat/speaking-partner` 2026-12-04, 5 unique patches
- `feat/teaching-fixes` 2026-12-04, 8 unique patches
- `feat/text-no-crop` 2026-12-03, 3 unique patches
- `feat/text-no-crop-before` 2026-12-03, 1 unique patches
- `feat/varied-examples` 2026-12-04, 2 unique patches
- `feat/vocab-block` 2026-12-04, 4 unique patches
- `feat/writing-rewrite-loop` 2026-12-04, 1 unique patches
- `fix/arc-label-contrast-r77` 2026-12-03, 71 unique patches
- `fix/audio-app-lint` 2026-12-04, 4 unique patches
- `fix/exam-anr` 2026-12-05, 1 unique patches
- `fix/fox-r63` 2026-12-03, 15 unique patches
- `fix/legal-credits-text` 2026-12-04, 1 unique patches
- `integ/r51` 2026-12-03, 1 unique patches
- `integ/s3-wiring` 2026-12-04, 21 unique patches
- `integ/s4` 2026-12-04, 20 unique patches
- `mini-code/ci-split-heaps` 2026-12-01, 3 unique patches
- `prep/lane-n-heute-progress-onto-r76` 2026-12-03, 62 unique patches
- `qa/multi-agent-safety-and-benchmarks` 2026-11-26, 5 unique patches
- `qa/testing-program-2026-11` 2026-11-26, 2 unique patches
- `redesign/tagesplan` 2026-11-21, 2 unique patches
- `review/ai-studio-funino-fixes` 2026-11-22, 1 unique patches
- `sim-lab` 2026-12-04, 6 unique patches

### D1 by prefix
 feat 172, claude 58, integ 45, work 23, content 13, qa 10, candidate 9, fix 9, ci 7, integration 3, measure 3, merge 2, mini-code 2, perf 2, redesign 2, agent 1, agent3 1, app-transformation 1, chore 1, codex 1, docs 1, exp-batch-01-10 1, feature 1, overhaul 1, p1 1, p2 1, qa-vocab-placement-cloze 1, recovery 1, release-v1.2.2 1, review 1, sonare-continuous-overhaul 1, sonare 1, ui-redesign 1, ui 1
