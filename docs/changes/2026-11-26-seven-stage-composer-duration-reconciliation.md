# Seven-stage session composer and duration reconciliation

Date: 26 November 2026  
Scope: German C1 only  
Status: implementation committed to PR #3; current-head execution and device verification pending.

## Design

The daily mission lesson is composed as a learning journey before it is offered to the session optimizer. It selects one trust-gated authentic listening mission and derives each learning action from that mission.

| Order | Phase | Activity contract | Dependency |
|---:|---|---|---|
| 1 | Discover | Predict the likely thesis, activate prior knowledge and define a listening question before source exposure | Topic/source identity only; no transcript reveal |
| 2 | Input | Read a bounded repository exercise-context excerpt, identify its thesis, evidence and stance, then explain how evidence supports the thesis | Same mission exercise context; explicitly not a verified broadcast transcript |
| 3 | Language | Notice collocations present in the displayed exercise context and a complex grammatical construction; explain meaning, register and grammatical function; create an original example | Same selected exercise-context excerpt and the collocations appearing inside it |
| 4 | Listen | Listen to the authentic audio segment, take notes without transcript support initially, and answer comprehension probes | Same mission's allowlisted audio URL and bounded segment |
| 5 | Produce | State an independent position with reasons and an example; do not reproduce the source | Topic and source, without a copyable model answer |
| 6 | Refine | Reformulate the original response while preserving the learner's position and addressing the coach's highest-impact feedback | Does not appear until valid scored Produce evidence exists |
| 7 | Retain | Recall the central claim, details and target expressions without source, notes or earlier answers | Closed-book prompt; payload context is empty |

The canonical order is `SessionPhase.LOOP`. Each stage has a persisted `AuthenticLessonStageEntity` identity and its own scored observation. The session player advances an authentic stage only after an assessed response; a continue tap cannot create evidence.

## Source eligibility and fallback

`ContentTrustGate` is applied before mission selection. The current lesson composer requires:

- the mission's `authenticityVerified` flag and a named publisher;
- an HTTPS audio URL whose hostname exactly matches the approved host list, without user-info, malformed authority or disallowed port; this is URL gating, not a fresh live network or transcript audit.
- a valid positive-length audio segment;
- non-empty repository exercise context of at least 80 words;
- at least one comprehension probe;
- at least two distinct non-empty collocations and a production prompt.

An ineligible source is omitted. If no eligible mission exists, the persisted lesson projection is empty and the ordinary adaptive queue remains available; the app must not show synthetic phase labels as if it had a completed seven-stage lesson. Acute repair, fatigue, translation-risk or explicit commander override can also supersede the connected lesson by design.

## Duration model

The requested duration changes the content configuration rather than distributing minutes across empty phase labels. The current depth tiers alter:

- exercise-context excerpt word count;
- number of collocations to inspect and retrieve;
- comprehension probes;
- authentic audio replay count;
- expected independent production and revision depth.

`SessionActivityDurationEstimator` totals per-beat seconds. The composer derives time from the quantities it actually configured: exercise-context reading rate plus question work, language noticing and retrieval items, audio segment seconds multiplied by replay count plus comprehension work, and expected response/revision work.

The value is an expected activity duration, not a measured elapsed-time value. It does not currently include AI network wait, setup time, pauses, unusually slow/fast learner pacing, or actual device-observed activity time.

`AuthenticLessonQueuePolicy` sorts persisted stages by ordinal, adds complete stages until the next whole activity would exceed the requested seconds, and stops at that point. It never cuts an activity or fills the remaining target with filler. The unselected stages remain persisted and are resumed on a later session. The top bar reports estimated available minutes and phase coverage against the selected target.

For targets below seven minutes a complete seven-stage cycle may not be feasible; the phase-budget blueprint marks phases with zero allocation rather than implying that all seven activities fit. In the persisted mission composer, the learner sees the ordered prefix that can actually fit. Thin source material can also leave 15–60-minute targets underfilled.

## Persistence and migration

New lessons persist seven stage rows atomically. Legacy three-stage lessons are upgraded transactionally:

- completed reading (old ordinal 0) is retained as Input (new ordinal 1);
- completed production (old ordinal 1) is retained as Produce (new ordinal 4);
- completed precision/collocation work (old ordinal 2) is retained as Language (new ordinal 2);
- the original evidence observation identity, completion timestamp and scored status are preserved;
- other pending work is rebuilt with versioned stage identities;
- a lesson with retained completed evidence is not overwritten by late AI generation.

Resume chooses the first incomplete persisted stage. Refinement resolves the actual persisted Produce-stage ID, including after a legacy migration.

## Tests added or updated

- `AuthenticLessonEngineTest`: seven-phase order, shared anchor, stage-specific source dependencies, 15-minute content depth, 60-minute deeper configuration and honest underfill, 5-minute prefix, trust-gate rejection.
- `AuthenticLessonGeneratorTest`: exactly seven distinct generated tasks and expected phase keys.
- `AuthenticLessonPersistenceTest`: seven durable rows, closed-book Retain payload, transactional persistence and existing generation-safety behavior.
- `AuthenticLessonQueuePolicyTest`: complete ordered sequence, prefix underfill, no partial activity, continuation and acute override.
- `SessionActivityDurationEstimatorTest`: explicit seconds, legacy fallback and aggregation without rounded-minute inflation.
- `DailySessionPlannerTest`: every phase has a positive allocation for feasible 7–14-minute blueprints and exact sum.
- `SessionInterruptionTest`: completed Discover through Listen stages are not repeated after reconstructing the session state.

These tests are authored, not yet executed against the current PR head. The migration path still needs a dedicated DAO/store regression test with a legacy row carrying completed evidence.

## Remaining verification

1. Execute `./gradlew --no-daemon testDebugUnitTest`, `lintDebug` and `assembleDebug` on the current commit.
2. Verify the repository's production listening mission catalog yields eligible sources and inspect the selected mission's transcript/audio pair.
3. Run a Robolectric/Compose integration test for production assessment → refine context → retention privacy.
4. Add and execute a legacy migration test proving completed observation identity is preserved.
5. Verify process death during an active stage and after stage assessment on device.
6. Instrument observed active time and compare it with configured estimates before claiming time accuracy.
7. Complete full content/editorial QA and the remaining release verification in `docs/qa/QA_PROGRAM.md`.

