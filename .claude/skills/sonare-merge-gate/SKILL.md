---
name: sonare-merge-gate
description: Run the Sonare merge gate before merging a branch to main. Use when the user asks to merge, ship, or fast-forward main, or when a slice is ready to land. Encodes the gate from CLAUDE.md so no step is skipped.
---

# Sonare merge gate

Only the exact tip being merged counts. Any new commit after a check invalidates that check.

1. **Pin the tip.** `git rev-parse HEAD` and `git ls-remote --heads origin <branch>` must match. Note the sha.
2. **Android CI green on that sha.** Dispatch workflow `425561454` on the branch (see the `ci-dispatch` skill) and confirm `headSha` equals the pinned sha. All unit-test shards must pass. Known non-code reds (config-cache 21s BUILD FAILED, Maven 429, Robolectric android-all 429, runner cancels, TouchTargetAuditTest welcome-wait timeout) clear with rerun-failed-jobs; anything else is a real failure.
3. **RC smoke green on that sha.** Dispatch `441941171` (emulator walk, about 35 min). Confirm `headSha` equals the pinned sha. If `tools/emulator/rc_walk.py` string expectations are affected by the UI change, it must already be updated in the same slice.
4. **Lint baseline.** The lint job fails at baseline; that is expected. Gate = counts in the lint log stay at 41 app errors / 69 warnings and 7 audio errors / 6 warnings, with no new entries (the only allowed file:line entries are `CoachHomeScreen.kt:176` and `StreamingAsrService.kt:432`). Dispatch CI with `full=true` for the lint job.
5. **Screenshot job** is red only on "Compare baselines and enforce outcomes" (always red, known non-code). Any other screenshot failure is real.
6. **Rollback tag BEFORE merging:** `git tag rollback-pre-<name> <current main sha>` and push the tag. Never delete tags.
7. **Fast-forward only, one merge at a time:** confirm `git merge-base --is-ancestor origin/main <tip>`, then push the tip to main. Never force-push main.
8. Report each step with its run id and sha. If a step was skipped or failed, say so plainly.
