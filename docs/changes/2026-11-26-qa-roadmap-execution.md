# 2026-11-26 — QA roadmap items 2–5 executed: learner matrix, AI eval set, 46-unit audit, macrobenchmark gate (partial repair, still open)

The five "genuinely still open" roadmap items, executed as far as a headless Linux
workspace allows. Device rows remain pending as documented; everything buildable
was built and run.

## 1. Learner simulation matrix (was 6 of 10 profiles)

- `docs/qa/learner-scenarios.json` → schema v2: 12 profiles. Added the six missing
  required ones: `guessing-learner`, `repeated-concept-failure`, `rapid-improver`,
  `multi-day-skip`, `regression-after-mastery`, `insufficient-evidence`.
- v1 used the skill keys `MEDIATION`/`PRONUNCIATION`, which no longer exist on
  `C1SkillDomain` (C1Models.kt); all profiles now use current enum ids, with the
  mapping documented in-file.
- `AdaptiveLoopSimulationTest` loads the file and adds six data-driven tests:
  guessing stays at the floor, repeated failure is re-targeted (bonus varies, no
  identical re-roll), rapid improver tracks evidence upward, a 21-day gap changes
  steering via staleness, decayed mastery is re-opened as the top gap, and thin
  evidence (n=2) never closes the gap list. `everyScenarioProfilePassesItsPlannerInvariants`
  enforces the ≥10-profile matrix with valid skill keys.

## 2. AI evaluation dataset (was a 12-case seed)

- `docs/qa/ai-evaluation-cases.json` (schema v2): 110 cases across writing (18),
  speaking (16), grammar (18), vocabulary/collocations (16), reading (14),
  listening (14), mediation (14). Every case has expected judgment, expected flags,
  rubric dimensions, review focus and `reviewStatus: "unreviewed"`.
- Probe families per QA_PROGRAM tracking needs: correct-sentence hallucination traps
  (any grammar flag on them = hallucination), accepted-alternative cases, ambiguity
  traps that must return low confidence, register-dependent cases, false-correction
  probes. `C1ContentExpansionIntegrityTest` enforces scale (≥100), 7 categories,
  review honesty and per-case review focus. Teacher review remains the open gap.

## 3. Content-quality audit (was a starter only)

- `docs/qa/content-quality-unit-audit.json`: all 46 curriculum units generated from
  `c1_curriculum_map.json`, each with grammar/function linkage checks (all resolve),
  7 quality dimensions (provenance, CEFR alignment, task-answer integrity,
  linguistic accuracy, skill coverage, progression, cultural authenticity) starting
  `unverified`, plus sign-off/quarantine rules.
- `content-quality-cases.json` stays the fixture-level gate set.
- `C1ContentExpansionIntegrityTest.contentQualityUnitAuditCoversEveryCurriculumUnit`
  pins coverage: audit units == curriculum units, no failing structural check.

## 4. Real-device testing (workspace gap, recorded not faked)

- `docs/qa/device-checklist.md`: added a dated workspace-verification section. The
  Gradle gates were executed (SDK 36 + build-tools + NDK + CMake installed from
  scratch here); `connectedDebugAndroidTest`, the macrobenchmark measurement itself
  and baseline collection need hardware and stay pending. No device row was marked
  done.

## 5. Bug-repair cycle: macrobenchmark compile gate

- Reproduced on a green workspace: `macrobenchmark/build.gradle.kts` failed script
  compilation, `Unresolved reference 'androidTestImplementation'` (AGP 9.1
  `com.android.test` built-in-Kotlin module exposes the module's tests as the main
  source set, so that configuration no longer exists).
- Smallest fix: `androidTestImplementation` → `implementation` (one line,
  macrobenchmark/build.gradle.kts:25). With it the module's Kotlin and Kotlin-script
  compilation pass and `:macrobenchmark:assembleBenchmark` reaches R8.
- Status as of 26 Nov 2026 (re-verified on a fresh workspace, 769 unit tests /
  0 failures): the minified `benchmark` variant still FAILS at
  `:macrobenchmark:minifyBenchmarkWithR8` — R8 reports missing classes
  (`androidx.arch.core.executor.ArchTaskExecutor`, `androidx.concurrent.futures.*`,
  `com.google.errorprone.annotations.*`, `javax.lang.model.element.Modifier`)
  referenced from `androidx.lifecycle`, `androidx.test.*` and
  `androidx.benchmark` code. `-dontwarn` rules were probed (including via
  `app/proguard-rules.pro`, which AGP 9 feeds to the macrobenchmark R8 task) and
  do not clear the error. Adding the missing runtime artifacts resolves those
  classes but cascades to further missing annotations. The gate remains OPEN;
  the module is not committed to in these notes as passing.
- History checked first (`git log -p` on the file): the block was unchanged since
  the file's creation; the failure is environmental exposure (first full build here),
  not a regression from a recent commit.

## Environment notes (headless workspace)

Gradle needed four allowlisted hosts before the build could run at all:
services.gradle.org, plugins.gradle.org, plugins-artifacts.gradle.org,
repo.maven.apache.org (plugin-portal redirect target), plus api.foojay.io for the
Java 25 toolchain. Each was requested and approved in-session.
