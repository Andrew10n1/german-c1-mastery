# Adaptive Engine and Session Audit

**Auditor:** lead  
**Scope:** session planner, queue composition, evidence/adaptation path, session state, resume persistence  
**Audit date:** 27 Nov 2026  
**Repository:** `Andrew10n1/german-c1-mastery`  
**Branch:** `main`  
**Audited head:** `891e60b14d56f6886d5cdddb6144acb874eb6349` (documentation-only product requirements commits after the code baseline)  
**Method:** read-only source inspection and cross-check of existing QA documents. This is not a fresh build, test execution, emulator, or device verification.

> **Resolution note (27 Nov 2026, branch `agent1/domain-learning-engine`):** the findings below
> are a snapshot of `main` at `891e60b`. Later commits on this branch changed the code they
> describe. `StintSequenceOptimizer` now derives `anchorLinked` from each beat's actual source
> via `SourceLinkage.isLinkedTo` (P1 anchor metadata), composes a real source-grounded Discover
> beat and verifies all seven phases with sufficient content while reporting omissions on
> repair/short days (P2 phases), and ranks sources with `TopicInterestEngine` (P2 interests).
> The planner's `interestScoresFor` helper is still generic, multi-mission anchor alignment and
> device verification remain open, so these items are not marked fully closed here. See
> `docs/qa/master-spec-traceability.md` and `docs/design/visual-and-daily-session-spec.md`
>
> **Dated correction (28 Nov 2026):** the "still generic" sentence above is stale —
> `DailySessionPlanner.interestScoresFor` now returns `emptyMap()` for every input
> (declared interests are content preferences, not skill evidence;
> `DailySessionPlannerTest` asserts the empty map), and interests rank eligible
> sources via `TopicInterestEngine` in `StintSequenceOptimizer.buildOptimalStint`.
> The P1 evidence at line 36 describes the pre-change helper. Multi-mission anchor
> alignment was addressed the same day (the listening beat now reuses the Discover
> mission, commit `08167aa1`); Discover-vs-anchor priority on listening-led days
> and device verification remain open.

## Executive verdict

**Mixed.** The project has unusually substantial adaptive-engine foundations, evidence models, trust-gated content, session composition, and resumption logic. The risk is not an absence of architecture. The gap is whether those components produce a genuinely connected, personalized learner journey and whether the lifecycle reliably preserves what the learner did.

Do not add another adaptive algorithm or controller until these gaps are fixed and demonstrated.

## Findings (ranked)

### P1 — The ordinary daily session's selected "anchor" is metadata, not a connected learning source
**Evidence:** `StintSequenceOptimizer.kt` around lines 1048–1090. `annotateConnectedSession` selects an anchor ID/topic and builds `DailySessionPlanner` metadata. The normal activity candidates passed to `JourneyComposer.compose` are mapped with `anchorLinked = false`. `JourneyComposer` therefore cannot rank anchor-linked activities ahead of other candidates. The resulting selected activities are ordinary phase-mapped beats; the anchor/topic does not bind their source/content. A pre-composed authentic-lesson journey has a separate preservation path, but this finding applies to the ordinary optimizer path.
**User impact:** the session can be described as one topic and one anchor while the learner receives unrelated activities. That breaks the central promise of a cohesive, immersive daily journey.
**Bounded fix:** design a true anchor-backed activity contract for the ordinary journey: select a source/topic, derive or select eligible activities from that same source, preserve source identity/context in every linked beat, and only fall back to ordinary independent practice when source material is unavailable. Do not rewrite EVPM or learner scoring.
**Acceptance:** integration test proves source/topic identity is retained through Discover/Input/Language/Listen and relevant Produce/Refine tasks; test no-source fallback is honest and preserves adaptive repair; rendered session displays and uses the same anchor.

### P1 — Learner interests do not currently select content topics in the planner path
**Evidence:** `DailySessionPlanner.kt` lines 123–130: `interestScoresFor(declaredTopics)` returns the same generic READ/LISTENING scores whenever the set is non-empty, regardless of which topics the learner declared. `StintSequenceOptimizer.kt` around line 1037 uses this helper; the topic names are not used by this helper to choose source/resource/topic.
**User impact:** a learner who chooses technology, culture, sports, or other interests may see a skill-level bias to reading/listening but no evidence that the session topic or source is actually based on their preference. The preference risks feeling cosmetic.
**Bounded fix:** connect declared interest identifiers to the source/resource topic taxonomy and rank eligible anchor candidates with a transparent, bounded interest boost. Keep interest separate from measured weakness/mastery. If no matching resource is available, report/choose an honest fallback.
**Acceptance:** tests for multiple interests show matching eligible sources are ranked/selected; tests show interest cannot override urgent remediation or trust gates; Coach rationale names the actual matched topic/source.

### P2 — Skipped beats are not durable across interruption
**Evidence:** `SessionPlayerScreen.kt` skip handler (around line 243) calls `session.skipBeat()` without a persistence callback. `MainViewModel.recordSessionBeatNavigated` around line 1388 persists completed beat IDs only. The resume planner restores only those completed IDs.
**User impact:** a learner can deliberately skip a beat, leave or have the process killed, and encounter that beat again after resume. The skip is only in-memory. The app may make the learner repeat a decision they already made.
**Bounded fix:** persist a distinct skipped-beat state (do not label it completed or award learning evidence), restore it only for the same local day and queue signature, and let the learner deliberately revisit skipped items from the end/debrief or a review affordance. This is a state-contract change, so owner approval and tests are required.
**Acceptance:** process reconstruction after skip does not immediately re-present the beat; skip never creates mastery/evidence; stale-day or stale-queue progress is discarded; user can revisit skipped items intentionally.

### P2 — The daily planner's seven phases are not a guaranteed complete journey
**Evidence:** `DailySessionPlanner` produces phase metadata and budgets; the optimizer phase mapping and composition can leave gaps. Existing traceability explicitly states §6.2 does not create a missing DISCOVER task or guarantee full seven-phase coverage (`docs/design/visual-and-daily-session-spec.md`, §6.2). The composer can gate dependent phases and honestly underfill, but a full loop is not assured for ordinary sessions.
**User impact:** sessions may be uneven or miss discovery/retrieval/other meaningful stages, undermining consistency and the learning loop.
**Bounded fix:** avoid padding/filler. Identify missing phase-specific activity options and provide minimum viable, source-grounded activities for missing phases where content supports them; preserve honest underfill when source material cannot support a phase. Do not force every phase into every short/repair session.
**Acceptance:** profile/duration matrix verifies intended phase coverage and dependencies, with explicit exceptions for acute repair, source scarcity, and short sessions; each phase has real playable content.

### P2 — Product-wide verification is materially behind code/test claims
**Evidence:** `docs/qa/theme-regression-matrix.md` says **PENDING-DEVICE** and calls for all screens on phone and smaller device, across four accents. `docs/qa/device-checklist.md` and `docs/qa/master-spec-traceability.md` list remaining real-device work; the master traceability document notes the full learner journey is only partially verified. No fresh CI/build/device run was performed for this audit.
**User impact:** the most important premium/immersive quality claims are not yet established on real screens, and state/performance/accessibility regressions may remain undiscovered.
**Bounded fix:** treat device visual verification as an explicit release blocker for the core journey. Prioritize Heute→session→completion/debrief→resume, Entdecken→reader/audio/transcript→word capture, and Coach/profile; then run the remaining theme/device matrix. Capture screenshots/video, note failures, fix the weakest screen, repeat.
**Acceptance:** evidence artifact records device/API, app commit, screen/state, theme, font scale, outcome, issues and screenshots; no status marked verified without actual inspection.

### P3 — `SessionController.initialBeatIndex` is an accepted but unused parameter
**Evidence:** `SessionController.kt` accepts `initialBeatIndex` (line 16) but `activeBeat` finds the first queue beat not completed/skipped, and does not read the index. `SessionPlayerIndexLabelTest` documents the workaround: mark the first N beats as restored-completed to position the queue.
**User impact:** the API implies two sources of resume positioning, which is misleading and invites bugs. Current restored-ID logic does position the session, so this is not presently confirmed as a user-visible failure.
**Bounded fix:** remove the unused parameter and call-site/test plumbing, or make its intended semantics explicit and tested. Do not keep redundant positioning inputs.
**Acceptance:** no unused resume parameter; tests cover initial position, restore, invalid IDs and queue mismatch with one authoritative mechanism.

## Strengths to preserve

- `DailySessionPlanner` is pure, testable domain logic with bounded inputs, explicit profiles, durations and phase budgets.
- `JourneyComposer` has clear activity selection, phase dependency handling and honest duration accounting.
- `SessionController` is separated from Compose and has idempotent completion behavior.
- `SessionResumePlanner` scopes restored progress to the same local day and ordered queue signature and intersects restored IDs with the live queue.
- Evidence writes remain separate from navigation/resume so restoring a beat does not re-award evidence.
- Trust-gated authentic lesson path and persisted stages are meaningful foundations; preserve their separate, validated path.

## Recommended order

1. **Make the ordinary session truly source-connected (P1).**
2. **Make topic interests affect actual anchor/source selection (P1).** These should be designed together because source selection is the key dependency.
3. **Persist skipped beats without misclassifying them as completed (P2).**
4. **Close phase coverage gaps with real activities and honest exceptions (P2).**
5. **Run the device/core journey verification matrix (P2 release gate).**
6. **Remove or clarify the unused `initialBeatIndex` (P3) after the resume contract is settled.**

## What not to build now

- No new mastery estimator, EVPM algorithm, scoring subsystem, controller abstraction, or AI-agent layer.
- No broad session engine rewrite.
- No additional dashboard/Coach statistics to compensate for weak session cohesion.
- No filler activities to make requested durations appear full.
- No claims of end-to-end learning impact from unit tests alone.

## Cross-audit dependencies

- Authentic-content audit owns source retrieval, reader/player, word capture and source-grounded activity quality. Coordinate source identity contract with this report's P1 anchor requirement.
- Visual/UX audit owns the actual presentation of source-connected journey, session flow, interruption/resume, and learner-visible topic adaptation.
- Lead owns state persistence contract, integration tests, and cross-file changes.
