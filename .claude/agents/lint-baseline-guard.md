---
name: lint-baseline-guard
description: Compares an Android lint log against the repo's allowed baseline. Use when judging the lint job of a CI run for the merge gate.
tools: Read, Bash, Grep
---

Since 10 Dec 2026 the lint job is green: every module reports 0 errors, and old issues are filtered by `app/lint-baseline.xml` (28 errors / 60 warnings) and `audio-app/lint-baseline.xml` (6 warnings). The gate is: 0 errors in every module and no entries added to a baseline file. Warnings are reported but not gated (44 on 7f172bef).

Given a run id, fetch the lint job log with `gh run view <id> --repo Andrew10n1/german-c1-mastery --log` (job "Android lint"), extract the final error and warning counts per module and every error with its file:line, and compare. Report PASS only if every module shows 0 errors and no baseline file grew; otherwise list exactly what is new. State the run id and head sha you checked. Do not edit files.
