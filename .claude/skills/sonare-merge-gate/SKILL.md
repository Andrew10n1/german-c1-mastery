---
name: sonare-merge-gate
description: Run the Sonare merge gate before merging a branch to main. Use when the user asks to merge, ship, or fast-forward main, or when a slice is ready to land. Encodes the gate from CLAUDE.md so no step is skipped.
---

# Sonare merge gate

Only the exact tip being merged counts. Any new commit after a check invalidates that check.

1. **Pin the tip.** `git rev-parse HEAD` and `git ls-remote --heads origin <branch>` must match. Note the sha.
2. **Android CI green on that sha.** Dispatch workflow `425561454` on the branch (see the `ci-dispatch` skill) and confirm `headSha` equals the pinned sha. All unit-test shards must pass. Known non-code reds (config-cache 21s BUILD FAILED, Maven 429, Robolectric android-all 429, runner cancels, TouchTargetAuditTest welcome-wait timeout) clear with rerun-failed-jobs; anything else is a real failure.
3. **RC smoke green on that sha.** Dispatch `441941171` (emulator walk, about 35 min). Confirm `headSha` equals the pinned sha. If `tools/emulator/rc_walk.py` string expectations are affected by the UI change, it must already be updated in the same slice.
4. **Lint.** Dispatch CI with `full=true` for the lint job. Since 10 Dec the lint job is green: every module reports 0 errors (old issues stay filtered by `app/lint-baseline.xml` and `audio-app/lint-baseline.xml`). Gate = lint job green and no entries added to a baseline file.
5. **Screenshot job**: the "Beat card screenshots" workflow is no longer part of the gate (last run 8 Dec). Use the `visual-preview` skill to look at UI changes.
6. **Rollback point BEFORE merging:** tag pushes return HTTP 403 from cloud sessions, so push a branch: `git push origin <current main sha>:refs/heads/rollback-pre-<name>`. Never delete rollback tags or branches.
7. **Fast-forward only, one merge at a time:** confirm `git merge-base --is-ancestor origin/main <tip>`, then push the tip to main. Never force-push main.
8. Report each step with its run id and sha. If a step was skipped or failed, say so plainly.
