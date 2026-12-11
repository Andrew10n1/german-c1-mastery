---
name: ci-dispatch
description: Dispatch and watch GitHub Actions workflows for this repo (compile check, full CI, RC smoke, previews). Use when asked to run CI, check compile, run the emulator smoke, or confirm a branch is green.
---

# CI dispatch

Repo: `Andrew10n1/german-c1-mastery`. Always dispatch against the branch and confirm the run's `headSha` before trusting a result.

| Workflow | id | Use | Typical time |
|---|---|---|---|
| Compile check (GitHub-hosted) | `436170213` | fast "does it build" after any Kotlin change | ~5 min |
| Android CI | `425561454` | unit tests in 4 shards; `-f full=true` adds lint and the macrobenchmark gate | ~10 min |
| RC smoke (emulator) | `441941171` | emulator walk on a built APK; the merge-gate evidence | ~35 min |
| Visual preview | `444192096` | push-triggered by `scripts/visual_preview_run.json` (see `visual-preview`) | ~5-7 min |
| Android device smoke (emulator) | `427235399` | broader emulator smoke | ~17 min |

```bash
gh workflow run <id> --repo Andrew10n1/german-c1-mastery --ref <branch>
gh run list --repo Andrew10n1/german-c1-mastery --branch <branch> --workflow <id> --limit 1 --json databaseId,headSha,status,conclusion
```

Wait with an until-loop in a background command, not chained sleeps. Cancelling a stale run on an old tip and re-dispatching on the new tip saves time. Known non-code reds (config-cache 21s BUILD FAILED, Maven 429, Robolectric android-all 429, runner cancels, TouchTargetAuditTest welcome-wait timeout) clear with rerun-failed-jobs. Never report a result for a sha other than the one under test.
