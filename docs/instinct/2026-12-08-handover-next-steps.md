# Handover — next steps (8 Dec 2026)

Binding context: `CLAUDE.md`, `AGENTS.md`, `docs/quality/AGENT-STANDARD.md`, owner decisions in
`2026-12-07-owner-decisions.md`, running checklist in `2026-12-07-claude-code-checklist.md`.
Owner rules unchanged: no AI-written learner content unless labelled "modellgeschätzt" and approved; free only;
private distribution; never force-push main; every merge passes the gate on the exact commit; exams stay hidden
(`ExamFeature.enabled = false`); "done" means compiled, tested, emulator-verified.

## 1. Finish merge 6 (do first)
Branch `claude/brave-albattani-hqmrnd`, gated SHA `5945daae`.
1. RC smoke #66 (run 48003077428) must be green. If red, read the walk log; rerun once for runner flakes only.
2. Dispatch Android CI full on the branch (`-f 'inputs[full]=true'`) — do not dispatch anything else while it runs
   (dispatches cancel each other; #2730 was cancelled that way). Gate: unit shards + script checks + R8 green; lint log
   app warnings <= 68 (was 71, minus the 3 removed photos), errors only the allowed StreamingAsrService.kt:432
   (CoachHomeScreen.kt:176 is gone), audio-app 7/6; screenshot job red only on "Compare baselines".
3. Create the rollback branch at the PRE-merge main: `git push origin fea98dd1:refs/heads/rollback/pre-merge6`.
4. `git fetch origin main; git merge-base --is-ancestor origin/main 5945daae && git push origin 5945daae:refs/heads/main`.
   Merge the gated SHA exactly; never a head that moved (bot `preview[bot]` commits and docs commits move the head).
5. Report to the owner: tests, pass/fail, commit, next step.

## 2. Immediately after merge
- Studio odd-tile blank cell tidy (Studio grid has 7+ tiles incl. Podcasts).
- Update `rc_walk.py` only if a UI string/tag changed; keep smoke green.
- Merge docs (this file + checklist) with the next slice.

## 3. Remaining work, in owner priority order
1. Real listening / speaking: podcast ASR transcripts (owner said yes: Forschergeist, Logbuch; Uni Innsbruck dropped 8 Dec); wire
   Tier-2 link/embed cards; verify the remaining "needs verification" podcast sources (tagesschau, LNP aktuell; Uni Innsbruck, Bundestag Mediathek and
   media.ccc.de were dropped on 8 Dec, see 2026-12-08-premium-sources.md) — licences must be checked from a connected machine, owner approves.
2. FSRS: Profil visual acceptance; investigate `FsrsPersonalizerTest.mismatchedLearnerImprovesAtFullStage`.
3. Bug sweep follow-ups: resumable (range) Whisper download; offline/edge cases not yet covered by `audit-m4.md`.
4. Placement: Lesen/Hören integration, empirical calibration of the 176 items (see `docs/design/placement-cat.md`).
5. Design: adopt `SkillDot` and foundation primitives on remaining screens; true drop cap; B6 photo/perf; B7 tablet and
   large-font QA; German copy pass 2 (Drill/Session/Sitzung terminology, en dash, "Erneut versuchen", generic errors,
   honesty-label vocabulary at SpeakHomeScreen:713, DiagnosticDecisionNarrative jargon, Sie→du in curriculum data).
6. Lint baseline cleanup (counts must never grow).

## 4. Owner decisions / approvals pending
- Approve the 5 unverified podcast sources (above).
- Hören-üben: 364 questions are model-reviewed only, labelled "modellgeschätzt" — owner spot-check / approval.
- Backup + sign-in: implemented as local profile + one-file backup (optional AES-GCM), no cloud — confirm.
- Flashcards: "Leicht" (4th grade) needs a scheduler change — decide.
- Exam-formatted practice: "None for now" — nothing to do.

## 5. How the gate works from this sandbox
No Android SDK/KVM: Kotlin is compile-blind here; compile, tests, lint and emulator run on GitHub Actions only.
Workflow ids: Android CI 425561454, RC smoke 441941171, compile check 436170213. Dispatch with
`gh api -X POST repos/Andrew10n1/german-c1-mastery/actions/workflows/<id>/dispatches -f ref=<branch>`.
Tag pushes are blocked: rollback via `rollback/pre-<name>` branches. Known non-code reds: runner cancels, Maven 429,
config-cache failure (rerun-failed-jobs), lint job fails at baseline by design, screenshot compare job always red.
Visual check: edit `scripts/visual_preview_run.json` to render shots into `docs/preview/` (not a gate).
