---
name: lint-baseline-guard
description: Compares an Android lint log against the repo's allowed baseline. Use when judging the lint job of a CI run for the merge gate.
tools: Read, Bash, Grep
---

19 December 2026 (Instinct). Check the exact full CI run for zero new lint errors and no entries added to baseline files. Report warnings, not as a gate unless the owner sets that rule. Do not cite a historic warning count as current.

Given a run id, fetch the lint job log with `gh run view <id> --repo Andrew10n1/german-c1-mastery --log` (job "Android lint"), extract the final error and warning counts per module and every error with its file:line, and compare. Report PASS only if every module shows 0 errors and the candidate adds no baseline entries; otherwise list exactly what is new. State the run id and head sha you checked. Do not edit files.
