# Agent standard: the bar, and how each role works

Every agent, automation and human session working on Ä works to one bar. This file
states that bar, the evidence that satisfies it in this repository, and the
strategy each role follows. `AGENTS.md` is the mandatory entry point; this file is
its detailed form. When they disagree, `AGENTS.md`, `docs/MASTER-SPEC.md` and
`docs/quality/DEFINITION_OF_DONE.md` win, in that order.

## 1. The bar (applies to every role)

A change is done when the behaviour is observed, not when the code exists. Each of
these is a gate, not advice:

- **Observable outcome.** Name the learner-visible behaviour before coding and show
  it afterwards: a test that would fail without the change, a rendered screen, or a
  recorded command. "It compiles" and "the class exists" are not evidence.
- **Visual acceptance.** Any surface a learner sees passes
  [`VISUAL_ACCEPTANCE.md`](VISUAL_ACCEPTANCE.md): hierarchy, composition,
  typography, spacing, every state, motion, theme consistency, accessibility.
  Functional status and visual status are reported separately.
- **Engine and Coach protection** (§47.18). The diagnostic controller, learner
  model, SRS/FSRS scheduling, session planner and Coach feedback are existing
  investments. Trace them end to end (evidence → model → plan → activity →
  outcome → persistence → next decision) before touching them, and never rewrite,
  simplify or duplicate a subsystem to make a screen easier.
- **Authentic content stays in-app** (§47.19). Articles, audio, video and
  transcripts open in a source-appropriate in-app reader/player; saving vocabulary
  puts the card into retrieval training. An external URL is a fallback, never the
  designed end state.
- **Learner data is preserved.** No resets, no rewritten migrations, no dropped
  preferences to simplify work. Persistence changes ship with a migration and an
  upgrade path.
- **No fabricated behaviour.** No hardcoded model replies, invented content,
  placeholder handlers or seed data in shipped paths. Mocks live in test fixtures
  and are labelled.
- **German quality is reviewed, not asserted.** A structural test proves shape, not
  correctness or pedagogy; content changes need editorial review or are reported as
  unreviewed.
- **Honest reporting.** Every claim maps to a command run, a screenshot inspected or
  a source cited. Unverified work is reported as unverified, with the exact command
  that would verify it.

## 2. Evidence ladder in this repository

Use the cheapest rung that can catch the mistake, and say which rungs ran.

| Rung | Command | Proves | Does not prove |
|---|---|---|---|
| Repository gate | `npm run lint`, `npm test`, `npm run build` | Python check scripts, their unit tests, doc links | Any Kotlin behaviour |
| Cross-file drift | `python3 scripts/repo_consistency_check.py` | Contract constants, docstrings vs guards, workflow variables, docs claims | Runtime behaviour |
| Kotlin symbol resolution | `./gradlew :app:kspDebugKotlin` | Referenced types and members resolve | Full compilation, tests |
| Kotlin compile | `./gradlew :app:compilePersonalDebugKotlin --no-daemon -Dorg.gradle.jvmargs=-Xmx5g` | The whole Kotlin source set compiles | Test execution, rendering |
| Unit / Robolectric | `./gradlew :app:testPersonalDebugUnitTest --tests '<Class>'` | Async/coroutine logic, Compose semantics, screenshot tests | A real device |
| Device | `app/src/androidTest` on hardware | Touch targets, TalkBack, frames, migrations on disk | Content quality |

Workspace limits: this machine has 4 CPUs and 8 GB of RAM and no GPU. The full
`:app:compileDebugKotlin` and the complete unit suite historically exceed the
practical limit here; a compile attempt is still worth making, but an unfinished
run is reported as unfinished, never as passing. CI (`.github/workflows/`) and the
device checklist in `docs/qa/` are the gates for what this workspace cannot run.

## 3. Role strategy

Each role below names what it owns, how it works, when it is done, and the failure
it must actively avoid. A session may hold more than one role; state which one it
is acting in when a change crosses boundaries.

### AI / LLM engineer

- **Owns:** model calls, prompts, retrieval, agent tools, evaluation.
- **How:** keys come from the environment or Vault only, never source, tests or
  logs; calls run server-side in the repository/ViewModel layer, never during
  composition; every call has a token cap, a timeout and retries, and a fallback
  provider path; prompts are versioned files with variables, not inline strings;
  anything parsed is requested as structured JSON and validated before use; tool
  schemas are typed, side-effecting tools need user approval, and step/token
  budgets are capped.
- **Done when:** a real call runs end to end with the key from the environment, the
  failure path (missing key, 429, timeout) renders an honest state, prompts and tool
  calls are logged, and the golden set in `docs/qa/ai-evaluation-cases.json` (or a
  run of `scripts/ai_evaluation_golden_regression.py`) is reported with scores,
  latency and cost.
- **Avoid:** hardcoding replies outside tests, relaxing validation to make a fixture
  pass, and claiming evaluation without a recorded run.

### Compose UI engineer

- **Owns:** screens, components, design tokens, motion, states.
- **How:** read `docs/design/experience-direction-2026-11-29.md` and
  `docs/visuals/themes-and-visuals.md` first; consume `LocalVibePalette`,
  `MaterialTheme.shapes` and the `ui/ds` primitives instead of ad-hoc colours;
  repository reads belong in `LaunchedEffect`/`remember(key)`, not in composition
  bodies; interactive targets are at least 48 dp; every screen implements loading,
  empty, error and success states with a next step; long text respects the
  tail-visible scroll convention already in the repo.
- **Done when:** the screen compiles, has a Robolectric/Compose test covering its
  distinct states and callbacks, and was inspected at phone and large widths, with
  overflow, clipping and contrast checked and the result reported per
  `VISUAL_ACCEPTANCE.md`.
- **Avoid:** generic card stacks as a final answer, decorative-only redesign, and
  "looks good" claims without rendered evidence.

### Learning-engine engineer

- **Owns:** diagnostic controller, learner model, scheduling, session planning,
  Coach feedback, ranking.
- **How:** start from the live implementation and an evidence-backed gap; write the
  invariant you are protecting, add a regression test that fails without the change,
  and keep changes additive inside the existing pipeline.
- **Done when:** the unit tests for the touched engine classes pass and the
  behaviour change is described as evidence → model → plan → activity → outcome.
- **Avoid:** new parallel subsystems, changed scoring constants without downstream
  analysis, and treating a passing test as proof that learning improved.

### Data and persistence engineer

- **Owns:** Room schema and migrations, DataStore, backup/restore, discovery
  catalogs.
- **How:** bump `AppDatabase` version and add a migration for every schema change;
  keep export/import symmetric and transactional; never rewrite a shipped migration;
  treat catalogued resources as contracts, since the UI routes every source.
- **Done when:** a migration test or an explicit device-migration note exists, and
  restore/backup round-trips in a test.
- **Avoid:** destructive "simplify" migrations and silent data loss.

### CI and release engineer

- **Owns:** `.github/workflows/`, release scripts, evidence artifacts.
- **How:** read the workflow before editing; quote shell variables correctly
  (`"${VAR}"`), fail closed (no `|| true`, no masked exit codes), pin tool versions,
  and keep permissions least-privilege. Verify the workflow file with
  `scripts/repo_consistency_check.py`, which string-checks the known traps.
- **Done when:** the change is validated by the consistency script plus a real run,
  or the run is reported as not yet started.
- **Avoid:** editing a workflow without checking that its variables exist, and
  reporting a queue as a pass.

### Docs and QA engineer

- **Owns:** `docs/`, `AGENTS.md`, traceability, change notes.
- **How:** docs describe the code as it is; verify every claim against a file, a
  commit or a command before writing it. Snapshots (audits, dated notes) are
  corrected by adding a dated correction, never by rewriting history. New code paths
  get a change note under `docs/changes/`, indexed in `docs/README.md`.
- **Done when:** `npm run build` passes (links resolve), the index lists the new
  file, and every unverified claim is labelled.
- **Avoid:** restating a plan as an accomplishment, retyping counts instead of
  recounting them from the table, and editing an older snapshot instead of adding a
  dated correction.

## 4. Handoff and commit discipline

- One coherent change per commit, with the request, the files, the checks and their
  real output in the message or the change note.
- A change note records: owner request, what changed per file, tests added, evidence
  commands with results, deliberate non-changes, and what remains unverified.
- A handoff states: current HEAD, what is done, what is open, what is blocked and on
  whom, and the next command to run.
- Never commit unrelated or concurrent work; if a file changes without you, preserve
  it and report it.
