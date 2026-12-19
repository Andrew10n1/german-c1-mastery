---
name: ci-dispatch
description: Check or dispatch an authorized Sonare CI or RC run against its exact candidate.
---

# CI dispatch

19 December 2026 (Instinct). Follow [Landing and CI](../../../docs/quality/MAIN-LANDING.md). Verify the current ref, approved capacity and access; do not require a fresh PAT if an authorized route is already available.

- Use Android CI `425561454` with `full=true` once on the pinned candidate. Artifact upload is off by default. Use RC `441941171` on the same candidate for changes that affect the app, with personal APK output off. A manual compile check `436170213` is optional screening, never the gate.
- Match run ID, workflow, `headSha`, inputs, required jobs and conclusion. For RC, read actual `emulator-smoke/rc_verdict.txt`, require `RESULT: PASS`, and read every NOTE. Do not dispatch RC against pre-merge main unless it is exactly the candidate being verified.
- Check a bounded status on the explicit run, not a tight polling loop or the latest branch result. Cancel only known superseded work. Retry a confirmed transient once before reassessing; missing, skipped or unknown evidence is not green.
