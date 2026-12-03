# Tests and quality standards (2 Dec 2026, Instinct)

## Suite
About 266 test classes under `app/src/test` and `app/src/androidTest` on the redesign branch. Android CI runs unit tests in 3 shards plus androidTest compile, script checks, and (on demand) lint and a Macrobenchmark R8 gate. A device-smoke emulator workflow (`device-smoke.yml`) walks the app and keeps screenshots as evidence only.

## Standards
- CI exit codes are the only proof. Work is labelled UNCOMPILED until a CI run on that head is green.
- Pre-push gate: cross-check every symbol and import, re-read the diff, no diagnostics in code.
- Existing test tags and texts stay stable unless a change is intentional and reported (start_session_btn, studio_start_*, studio_tool_*, session_cover_*, "Wo du gerade stehst.", "Karten fällig · gesammelt").
- Frozen-clock Compose tests: `mainClock.autoAdvance = false`, `advanceTimeBy` after every click, finite animations only.
- One CI dispatch per head; a new dispatch cancels the previous run on that ref.
- No secrets or signing config changes from automated work.

## Open tests
NavigationBackStackTest, lesson content validator, ViewModel persistence-failure test, dock test.
