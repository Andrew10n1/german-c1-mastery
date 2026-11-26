# 2026-11-26 — Anchor-first journey composition: actual activities per phase, calculated duration, honest underfill

Implements MASTER-SPEC §7.8–7.9 at the **activity level** (the phase-level blueprint and
budgets already existed): the daily session is now composed around ONE anchor/topic as a
journey through Discover → Input → Language → Listen → Produce → Refine → Retain, where each
phase receives the concrete activities that can actually be played.

## What changed

- **`app/src/main/java/com/example/domain/engine/JourneyComposer.kt`** (new): pure composer.
  - Content dependencies: a phase is composed only when at least one prerequisite phase has
    selected activities (Language→Input, Produce→Input, Refine→Produce, Retain→Language in the
    strict journey map). A phase whose prerequisites are empty is left empty — an honest gap,
    not filler.
  - Duration from configuration: the session length is the sum of the effective minutes of the
    surviving activities, never the requested duration. Depth adapts to the selected duration:
    15/25-min → COMPACT variants, 35-min → STANDARD, 45/60-min → DEEP (variants only where the
    content declares them).
  - Honest underfill: `ComposedJourney.underfilled` / `shortfallMinutes` report a genuinely
    shorter session when playable material does not cover the request.
- **`StintSequenceOptimizer.kt`**: the queue composition now runs beats through the composer
  (`OPTIMIZER_DEPENDENCIES`, relaxed) — beats whose phase prerequisites have no selected
  activity are dropped, so a queue never contains a stage of the loop with nothing behind it.
  The relaxed map exists because the optimizer's SRS bursts, writing prompts and adaptive probe
  bursts are self-contained (own material / stored evidence), and its refine stage applies any
  comprehension phase's material.
- **`app/src/test/java/com/example/domain/engine/JourneyComposerTest.kt`** (new, 12 tests):
  full loop coverage around one anchor; dependency drops (no input → no language/produce;
  no produce → no refine while retain survives); duration = configuration not allocation;
  budget-filling within a phase; compact depth for short sessions; deep variants + full
  60-minute fill; anchor-linked preference; priority ordering; interruption mid-journey
  resumes at the first uncompleted activity the same day; cross-day or regenerated queue
  starts fresh.

## Verification

- `./gradlew :app:testDebugUnitTest`: **781 tests, 0 failures, 0 errors** (74 skipped are the
  pre-existing instrumented-style Robolectric skips).
- During development the strict dependency map emptied legacy queues (11 pre-existing test
  failures); root-caused to the optimizer's self-contained beat types and fixed with the
  relaxed optimizer map — the strict map still governs anchor-first journeys.

## Docs updated

- `docs/MASTER-SPEC.md` §7.9: activity-composition contracts.
- `docs/qa/master-spec-traceability.md`: new IMPLEMENTED row for §7.9 activity composition.

## Not verified here

- On-device behavior (real-device checklist still pending per `docs/qa/device-checklist.md`);
  the composer is pure logic verified by unit tests only.
