# Change log, 30 November 2026: AI quiz validation, audio/scoring guards and CI evidence

## Implemented

- `GeminiC1Service`: the three places that validate AI-generated quiz items now share one helper,
  `requireDistinctOptions`, and one named constant, `QUIZ_OPTION_COUNT = 4`, instead of repeating
  the literal four. The helper rejects a list whose size differs from the constant, contains a blank
  option, or repeats an option (case- and whitespace-insensitive), and names the caller in the
  message (`"AI remediation probe must contain exactly 4 distinct non-empty options."`). The
  correct-answer index is bounded by `options.lastIndex` (probe) and `items[index].options.lastIndex`
  (drill review) instead of a literal `3`, so the bound follows the list it indexes.
- An earlier draft of this change relaxed the helper to "at least two distinct options". That was
  reverted: four layers downstream require exactly four — `ContentGate`'s `exactly_four_options`
  check, the four `option0`–`option3` columns of the persisted quiz entity, the `options[0]…options[3]`
  mapping in `DiagnosticController.toAiGeneratedQuizEntity`, and the drill review's own gate call,
  which throws for the whole batch. A two- or three-option item that passed a relaxed boundary would
  therefore not survive generation; it would either be rejected later by the gate (losing the batch
  with a gate message) or crash the four-column mapping. The named constant keeps the number in one
  place without weakening the contract.
- `.github/workflows/ai-repair.yml`: the "Collect upstream failure logs" step no longer ends its
  `gh run view --log` call with `|| true`, so a failed log capture fails the step instead of leaving
  an empty or partial log; it then asserts the log is non-empty with
  `test -s build/ci-diagnostics/upstream.log`. The repair helper's own rule is unchanged and
  deliberate: `scripts/ai_repair.py` exits 0 (`patched=false`) when the log is shorter than 250
  characters or contains no failure signal, which is a considered skip, not a masked failure. The
  guard covers missing or empty logs only; thin-but-non-empty logs still take the helper's skip path.
  The "Generate one bounded repair patch" step builds `combined.log` line by line and checks it is
  non-empty before invoking the helper.
- `.github/workflows/device-smoke.yml`: the smoke test's exit code is captured and re-raised
  (`TEST_EXIT`), so a failing instrumentation run can no longer be overwritten by the logcat capture;
  a failed `adb logcat -d` is reported as a `::warning::` and leaves that exit code authoritative.
  The `dumpsys activity top` capture drops its trailing `|| true`, writes the full dump to
  `$RUNNER_TEMP` and copies the first 80 lines into the evidence folder, so a failed capture fails
  the step and no longer truncates the evidence through a pipe.
- `audio/PodcastPcmDecoder.kt`: the sample width and the sample interpretation are now read from the
  same `when (encoding)` — `floats = encoding == ENCODING_PCM_FLOAT` — instead of inferring float
  from a 4-byte width. Every other encoding already falls into the `else -> error(...)` branch, so
  decoded output is unchanged; the edit removes the implicit coupling that would have mis-read a
  future 4-byte integer format as float.
- `audio/PodcastTranscriptRepository.kt`: hours are taken from the field in front of the minute and
  second pair (`fields.dropLast(2).firstOrNull()`) rather than by an explicit `size == 3` test.
  Behaviour is unchanged for the accepted forms (`HH:MM:SS`, `MM:SS`; the existing
  `require(fields.size in 2..3)` still rejects a bare `SS`), and the parse no longer hard-codes the
  field count a second time.
- `domain/engine/PsychometricMathEngine.kt`: per-tier discrimination is taken when
  `tier - 1 in discriminations.indices` instead of only when the vector has exactly four entries, so
  a fitted vector of another length is used within its own bounds. Production behaviour is unchanged
  today: `PrecisionCalibration.fitDiscriminations` returns a four-entry `FloatArray`, and callers
  that pass no fitted values pass an empty array, which both versions treat as "use the defaults".
- `scripts/repo_consistency_check.py`: a new check, `check_quiz_option_contract`, reads the AI quiz
  constant, the option-count comparison in the AI service and the `option0…optionN` columns of the
  quiz entity, and warns when the validator accepts a range or a different count than storage has
  room for. This is the machine check that would have caught the relaxed boundary above.
- Repository checks: `package.json` adds `npm run lint` (parses every workflow), `npm test` (the
  `scripts/` helper suite) and `npm run build` (`scripts/docs_link_check.py`), the three checks that
  need no Android toolchain. The script and the commands are described in `docs/README.md`; none of
  them compiles the app.

## Verification

- `npm run lint`: workflow YAML parses, exit 0.
- `npm test`: `python3 -m pytest scripts` — 119 passed, including four new tests in
  `scripts/test_repo_consistency_check.py` (exact count accepted; a range guard is flagged; a
  storage-column mismatch is flagged; the real tree has no drift). Against the pre-fix Kotlin text
  the new check reports a warning, so the test fails on the old code.
- `npm run build`: `scripts/docs_link_check.py` — 97 relative links checked, 0 broken.
- `shellcheck -s bash -S warning` over every `run:` body of the two changed workflows: no issues
  in the steps this change touches. The only finding is pre-existing and in an untouched step
  (`SC2034`, unused `SDKMAN` assignment in "Install Android SDK packages").
- Kotlin frontend: `:app:kspDebugKotlin` completed on the modified sources after the final edit, so
  `GeminiC1Service.kt` and the three other changed Kotlin files resolve at the frontend (KSP fails on
  unresolved references). The full `:app:compileDebugKotlin`/`:app:compileDebugUnitTestKotlin` tasks
  did not complete on this 8 GB workspace (details below).

## Not verified

- Full Kotlin compile and unit tests. Three attempts on this workspace stopped without a verdict:
  a run at `-Xmx8g` filled the machine; runs at `-Xmx5g` and at `-Xmx6g` with
  `-XX:SoftRefLRUPolicyMSPerMB=0` both ended in full-GC thrash (45 and 31 full collections, old
  generation ~100%, metaspace 92–97% of its cap, no task progress) because the module's live
  compiler state exceeds the heap the machine can back. No `error:` line was produced, so nothing
  points at the changed sources; `:app:lintDebug`, `:app:testDebugUnitTest` and
  `:app:assembleDebug` therefore did not run here. CI (16 GB runners) is the venue for them.
- No Android device or emulator run in this change; the app was not rendered on screen.
- No Kotlin unit test covers `requireDistinctOptions` directly: it is private to `GeminiC1Service`
  and the drill parser is only reachable through a live AI client. The option-count contract is
  pinned by the repository consistency check instead.
