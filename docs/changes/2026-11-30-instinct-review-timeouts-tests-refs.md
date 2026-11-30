# Review: timeout ownership, a no-op assertion, commit references (30 Nov 2026, Instinct)

Status: **not compiled, not run.** Code-level review only. No Android build or test run backs any line below; the Codemagic build for this tree had not finished when this was written.

## Timeouts (the three outer `withTimeout` removals)

Read in `ai/AIProvider.kt` and the three call sites.

- The provider wraps every attempt in `withTimeout(request.timeoutMillis)` (60 s default), retries up to `maxRetries` (2), and turns a timeout exhaustion into an `IOException`. So the removed outer caps were redundant for the cancel-the-second-attempt case, and intended per-attempt behaviour is unchanged.
- Existing coverage: `AIProviderTest` pins "timeout is retried, not propagated as caller cancellation" (1 attempt + 1 retry).
- Edge, worst case: one call can now take up to 3 x 60 s plus backoff (about 3 min). `ReviewedAuthenticLessonGenerator` makes two sequential calls (assembly, review), so about 6 min before it fails. The old outer 60 s cap made failure faster but cancelled retries. This is a deliberate trade (D-01), not a bug, but the UI must keep showing a cancellable loading state for that long. Not checked on a device.
- The `catch (TimeoutCancellationException)` branches in the three files are now unreachable from the provider path (it already converts to `IOException`). Left in place: harmless, and removing them is a separate change.

## No-op assertion

`PhaseBudgetOrderingTest` ended a test with `assertTrue(true)`. The test already asserts real behaviour above it (unphased beats stay, zero budgets leave the queue untouched), so the line only looked like a check. Removed it. No assertion that could fail was removed or loosened. A search of `app/src` and `macrobenchmark` found no other constant-true assertion.

## Commit references

`docs/qa/ws09-final-verification.md` listed workstream hashes that do not exist in the repository. Replaced by the commits whose subjects name each workstream: WS02 `cf389a20`, WS03 `fe93907f`, WS04 `d9bfce44`, WS05 `dab17802`, WS06 `ae0d1334`, WS07 `2ca8f705`, WS08 `1b86f6b4`. Every hash in `RELEASE_NOTES.md`, `docs/qa/device-checklist.md`, `docs/qa/device-pass-*`, `docs/qa/device-build-verification-2026-11-29.md` and `docs/qa/gap-closure-plan-2026-11-29.md` was checked against the full history and resolves. Older dated notes (for example `docs/qa/editorial-triage-2026-11-28.md`, `docs/qa/master-spec-traceability.md`, `docs/changes/2026-11-23-instinct.md`) cite hashes that do not resolve; they are frozen history and were not rewritten.
