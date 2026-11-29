# Bug prevention — German C1 Mastery (29 Nov 2026)

**Date:** 29 Nov 2026
**Status:** SET UP — sweep script + tests pushed (see §7); weekly scan scheduled;
CI gates and device-evidence gate still OPEN (see §6).
**Trigger:** the whole-app bug scan of 29 Nov 2026 found **177 findings
(P0 3, P1 52, P2 122)** that no earlier run had flagged. Baseline report:
`~/workspace/goals/german-c1-mastery-audit/files/bug-scan/report-2026-11-29.md`
(scan 08:42–09:16 CET, task HEAD `eaca91c0`, synthesis HEAD `a785e9b0`).

## 1. Why the 177 were missed

Three causes, all structural — not any one agent's negligence. Every run
before 29 Nov 2026 was scoped to something else, and the checks that find
these bugs were never run:

1. **No prior run was scoped to find bugs.** The Phase 1 audit checked
   whether requirements were covered in the docs. The implementation runs
   built specific things (visual redesign, design system, content checks,
   the G1–G20 gap list). A bug hunt is a different method — systematic
   pattern sweeps across the whole tree plus reading code for correctness —
   and it only happened because the user ordered it on 29 Nov 2026.
2. **Nothing ever ran.** The Kotlin unit suite does not compile (1 error
   left, `VocabularySourcesTest` `col_ges_095`), CI is out of minutes
   (GitHub Actions free-tier minutes exhausted, reported by the user
   28 Nov 2026), and no device/emulator run existed here. A crash like
   `repeat(lineCount - 1)` is invisible to someone skimming a file; it
   only explodes when code with `lineCount = 0` executes. Static reading
   alone misses runtime bugs, and reading was all any agent here could do.
3. **The checks that find these were never run.** Nobody cross-checked all
   34 Room tables against every migration (that is how the data-loss P0
   was found — worker C did it programmatically). Nobody swept the whole
   tree for force unwraps, unguarded `.first()`, `GlobalScope` /
   `runBlocking`, or swallowed exceptions. Each lane read only its own
   files, so anything cross-cutting fell between lanes. A couple of
   findings were half-known (the unreachable exam/placement routes were
   already an open question from the visual pass) and just never closed
   with evidence.

Honest caveat, recorded here because the number deserves it: 177 is
findings from static reading, not 177 confirmed bugs. Two findings were
dropped on re-verification during the scan itself, and the P0s still need
a real test to confirm (unit test for `repeat(-1)`, Room
`runMigrationsAndValidate`). The pattern is real even so.

## 2. The sweep script (the memory of every bug class)

**Files:** `scripts/bug_pattern_sweep.py` (stdlib only, no new dependencies)
+ `scripts/test_bug_pattern_sweep.py` (40 tests, all passing — run
29 Nov 2026 with `python3 -m unittest test_bug_pattern_sweep` in
`scripts/`).

The script encodes the scan's patterns so no bug class is ever found only
once. Every check is derived from a real finding in the baseline report;
no pattern was invented:

| Check | Bug class (baseline IDs) |
|---|---|
| `force_unwrap` | `!!` (A-13, P2-9, E-P2-14) |
| `repeat_negative` | `repeat(x - 1)` with no guard (P0-1) |
| `division_by_subtraction` | divisor `(x - 1)` (P2-26) |
| `unstructured_concurrency` | `GlobalScope` / `runBlocking` / `MainScope` (D-37) |
| `swallowed_exception` | empty / comment-only `catch` blocks |
| `unsafe_first` | `.first()` on possibly-empty collections (S-05, E-P1-6, A-17, D21) |
| `unsafe_valueof` | `.valueOf()` on model/JSON strings (D-06, C-D5) |
| `map_getvalue` | `Map.getValue(key)` (E-P2-10, B P2-15) |
| `todo_marker` | `TODO` / `FIXME` in shipped code |
| `room_migration` | schema-vs-migration cross-check (P0-2/C-D1, P0-3/C-D2, D9) |

The Room check is the highest-value one: it parses the `Migration(a, b)`
objects in `AppDatabase.kt` and the Room schema JSONs under
`app/schemas/`, then verifies (a) the migration chain is contiguous from
its first version to the declared database version, (b) every entity table
in the latest schema has a `CREATE TABLE` in some migration, (c) every
entity column in the latest schema is created by some migration
(`CREATE TABLE` column list or `ALTER TABLE ... ADD COLUMN`), and
(d) the `@Database version` matches the latest schema export. Only
migration SQL counts — a table Room creates from the entity on a fresh
install has no upgrade path. A chain starting above v1 is accepted only
when `AppDatabase.kt` records why (e.g. "chain starts at 3 by design" /
"v1/v2 never shipped"); otherwise it is flagged, because an undocumented
start is how P0-3 happened.

**Contract (fail-closed, like the visual-regression gate):** exit 0 when
clean, exit 1 when any check finds anything, exit 2 only when the script
cannot run (repo root / `AppDatabase.kt` / schema directory missing).
Human-readable counts go to stdout; `--json <path>` writes the
machine-readable report (per-check counts + every finding with
file:line + matched text).

```
python3 scripts/bug_pattern_sweep.py [--root <repo root>] [--json <path>]
```

**Triage workflow:** a finding is either fixed, or reviewed as safe and
added to the `ALLOWLIST` in the script as
`(check, path-substring, snippet-substring)` with a dated reason. The
allowlist is empty at setup (29 Nov 2026): nothing has been reviewed yet.
Never add an entry to hide a real gap.

**Known limits (static only, stated plainly):** no JDK/SDK exists here,
so the Kotlin-side checks are static pattern matches — no compile, no
test run, no device run. Code inside `${...}` string templates is not
scanned. Guarded code (e.g. `.first()` after an `isNotEmpty()` check on
the previous line) is still flagged for human triage. During development
three false-positive classes were found on real repo code and removed,
each with a regression test: `Flow.first()` (DataStore `.data.first()`,
DAO `observe*().first()` — suspends, never throws), the word TODO inside
string literals (placeholder lists, prompt text), and `repeat` /
division guarded by `.coerceAtLeast(<non-negative literal>)`.

**When a new bug class is found:** extend the script + its tests in the
same push as the fix. The script is the memory of every bug class.

## 3. First live run (29 Nov 2026) — observed result

Mirror of `main` fetched file-by-file via the GitHub connector while the
bug-fix run was landing commits: manifest walked with HEAD `8936389b`
observed mid-walk; HEAD at sweep time `b88a1b6c` ("Bug-scan fix P0-2/C-D1,
P0-3/C-D2, D9, D12, D14 — Room v26"). The mirror is therefore "main as
fetched", not a single commit — re-run the sweep at a pinned HEAD for a
clean baseline comparison. Run:

- **283 files scanned** under `app/src/main` (+ 9 schema JSONs).
- **154 findings, exit 1** (fail-closed, as designed):
  `force_unwrap` 40, `unsafe_first` 41, `map_getvalue` 22,
  `unsafe_valueof` 16, `division_by_subtraction` 12, `room_migration` 12,
  `swallowed_exception` 7, `repeat_negative` 2,
  `unstructured_concurrency` 2, `todo_marker` 0.
- **Room:** 23 migrations, latest schema v25, `@Database` version 26,
  34 tables, 346 columns checked, chain starts at v3 (justified — see below).

What the run confirms as already fixed by the fix run (evidence, not
assumption): the P0-1 `DsSkeleton` site is guarded
(`repeat((lineCount - 1).coerceAtLeast(0))` — no finding); the P0-2
`controller_decision_records` columns are added by `MIGRATION_25_26`
(no column finding); the 1→2 / 2→3 chain gap is not flagged because the
fix run recorded the decision in `AppDatabase.kt` ("chain starts at 3 by
design", v1/v2 never shipped).

What it still flags (open, for the fix run): 11 tables with no
`CREATE TABLE` in any migration — `ai_generated_quiz`,
`ai_generated_slides`, `ai_generated_vocab`, `controller_config`,
`diagnostic_session_logs`, `error_patterns`, `mistake_ledger`,
`pillar_mastery`, `pruned_content`, `repo_unit_progress`,
`srs_card_state` — plus the version mismatch (`@Database` version 26,
latest schema export v25; `26.json` not generated yet — the fix commit
`b88a1b6c` itself notes the desktop build/CI must generate it on the
next compile). The sweep also found **2 `repeat`-negative sites the
original scan had not listed** — `SentenceBuilder.kt:293`
(`repeat(puzzle.words.size - selected.size)`) and
`WordFormationTable.kt:555` (`repeat(targetCount - selected.size)`) —
same class as P0-1, for the fix run to address.

## 4. Recurring whole-app bug scan

**Schedule:** weekly, Mondays (~08:53 CET; cron `weekly-bug-scan-german-c1`,
first run Mon 30 Nov 2026). Same method as the 29 Nov 2026 scan (pattern
sweeps + targeted reads, file:line evidence, P0/P1/P2 severity).
**Report only NEW findings** vs the baseline (this doc's §3 run +
`files/bug-scan/report-2026-11-29.md` + all fix commits since). Never
present a finding without live-code evidence at current HEAD. The scan
stays silent when clean. Also runs before every release.

## 5. Room migration tests

**Rule:** every migration gets a `runMigrationsAndValidate` test. Both
data-loss P0s of 29 Nov 2026 would have been caught by construction: the
test builds a real database at the old version with the migration's own
SQL and validates it against the schema export, instead of seeding from
a schema export (which is why P0-2 was never caught — see baseline P2 D9:
migration-chain validation was almost entirely `@Ignore`d, and schema
exports `17.json` and `24.json` are missing). The fix run's `b88a1b6c`
already added a 3→26 contiguity test and a Robolectric 25→26 test; the
rule is that every future migration ships with its validation test in the
same push.

## 6. Definition of done per push + reviewer pass + gates

**Definition of done (per push, no exceptions):** (a) a compile check
where one is possible (desktop/CI), (b) the affected tests run,
(c) the traceability update in the same push (see `~/AGENTS.md`:
same push, same record; exact statuses only; recount, never copy; date
everything; dated corrections, not silent edits; say what was NOT
verified; never touch teacher review). If no compile/test was possible,
say so in the commit message — never imply it.

**Reviewer pass:** a second agent reviews each lane's diff before it
pushes. The author is the worst person to spot their own bug.

**CI gates — OPEN (29 Nov 2026):** GitHub Actions minutes are used up
for the month (reported by the user 28 Nov 2026). When minutes return
(or the user buys extra / upgrades): compile + unit tests on every push,
failing the build, plus detekt/ktlint static analysis, plus a step
running `scripts/bug_pattern_sweep.py` and
`scripts/repo_consistency_check.py` (exit 1 fails the build). Until CI
runs again, this is recorded as open, not assumed. No workflow file was
touched by this setup.

**Device evidence gate — OPEN (29 Nov 2026):** no score moves without a
running app (Firebase Test Lab / device pass). Verified 29 Nov 2026:
Firebase Test Lab Spark (no-cost, no card) = 15 runs/day (10 virtual +
5 physical devices); deprecated, shutdown 30 Sep 2027. The APK must come
from the desktop build (Android Studio, proven) + a Firebase project on
the user's Google account; no Test Lab run exists yet. `firebase-tools`
15.37.0 is installed in the workspace.

## 7. What was set up (29 Nov 2026)

One commit, 29 Nov 2026: `scripts/bug_pattern_sweep.py` (new),
`scripts/test_bug_pattern_sweep.py` (new, 40 tests, all passing),
this file (new). Commit SHA recorded in
`implementation-progress.md` after the push. New files only — no existing
file was modified, no app source, no existing test, no traceability row,
no workflow file. The prevention rules were also recorded in
`~/AGENTS.md` (29 Nov 2026, user instruction) so every future agent
inherits them.

## 8. Traceability note

This document is a process record, not a requirement status change: no
`docs/qa/master-spec-traceability.md` row changes in this push. The
sweep's first run (§3) is dated 29 Nov 2026, sourced to the live mirror
and the JSON report (`sweep-result.json` in the goal workspace,
`files/bug-prevention/`), and recountable from the script itself
(`python3 scripts/bug_pattern_sweep.py --root <mirror>`). What was NOT
verified: no compile, no Kotlin test run, no device run (no JDK/SDK
here); the mirror spans a moving HEAD (see §3).
