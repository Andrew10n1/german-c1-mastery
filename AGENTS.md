# Repository Instructions for AI Agents

These instructions are mandatory for every coding agent, IDE assistant, automation, and session. Read this file before work. If you cannot read it, do not modify the repository.

## Product Authority
- Treat `MASTER-SPEC.md` and approved requirements as authoritative. Search for the actual specification path if the name differs; never assume.
- Do not silently omit, reinterpret, downgrade, or replace requirements. When a requirement is ambiguous or conflicts with another, stop in the affected area and report the conflict with options.
- The product is not complete merely because a screen, class, API, or architecture exists. Completion requires observable behavior and verification evidence.
- **Visual design is a core requirement, not optional polish.** Read `docs/quality/VISUAL_ACCEPTANCE.md` and the visual-design requirements in `docs/MASTER-SPEC.md`. A feature is not product-complete until it passes both functional and visual/interaction acceptance. Do not default to generic card layouts or Material components as the final art direction.
- **Protect the existing engine and Coach.** Treat them as advanced existing investments. Do not rewrite, replace, simplify, duplicate, or add algorithmic subsystems without first tracing the current implementation and identifying a concrete evidence-backed gap. Validate end-to-end evidence → learner model → adaptation/planning → activity → outcome/persistence → next decision. Prioritize learner-visible value and learning activities over speculative engine expansion. See §47.18 in the master spec.
- **Authentic resources must become in-app learning, not link-outs.** Implement supported articles, podcasts/audio, video and transcripts with source-appropriate internal reader/player/embedded experience, contextual translation/explanation, tap-to-save vocabulary that actually enters retrieval training, and verified feed-to-controller-to-daily-session integration. Respect source rights/access; external URLs are fallbacks when internal access is unavailable. See §47.19 in the master spec.
- **Media readers/players must be signature-quality experiences.** Article reader, podcast/audio player, video player and transcript UI must be distinct, immersive, polished, purpose-built and visually verified on realistic screens. Generic web views/players, commodity controls, clutter, or merely functional screens do not pass visual acceptance. See §47.20 and `docs/quality/VISUAL_ACCEPTANCE.md`.

## Product-wide Visual Direction
- **Product-wide premium visual direction:** apply a cinematic, premium, dark editorial art direction with sophisticated typography, atmospheric imagery, restrained accent color, purposeful depth/motion, and distinctive compositions across every hub, activity, media surface, state, and supporting flow. This reference is not player-only and is not to be copied literally; build a cohesive Ä identity. See §47.22.

## Core Product Experience
- **Premium, visual-first product quality is non-negotiable.** Ä must be distinctive and premium, with visual-based teaching, immersive learning, exceptional UX, and evidence-based personalization. It must not be a generic language-learning app/template. Features that are merely functional or visually ordinary are not complete. See §47.16–§47.22 and quality acceptance documents.
- **Review the whole product, not just the touched screen.** Before major milestones/releases, inspect coherence across navigation and learning journeys, identify the weakest experience, and fix it. Favor a few complete exceptional experiences over feature quantity.


## Quality Standard and Role Strategy
- **Read `docs/quality/AGENT-STANDARD.md` before your first change.** It states the full bar: the evidence ladder for this repository (what `npm` checks, `:app:kspDebugKotlin`, a compile and a unit run each prove, and the 8 GB workspace limits), the commit and handoff discipline, and the strategy for each role below.
- **Act in a stated role.** AI/LLM engineering (model calls, prompts, retrieval, evals), Compose UI (screens, tokens, states, motion), learning engine (controller, model, scheduling, Coach), data and persistence (Room, DataStore, backup), CI and release (workflows, evidence), docs and QA (guides, traceability, change notes). Say which role a cross-cutting change is made in, and follow that role's "done when" and "avoid" rules in `AGENT-STANDARD.md`.
- **Same bar for every agent.** A plan, a roadmap, a mockup or an audit is not a deliverable; the deliverable is working, visually accepted, evidence-backed behaviour in the codebase. Do not lower the bar because a check is slow or a screen is hard to render — report the limit instead.
- **Report per the handoff format** in `AGENT-STANDARD.md` §4: HEAD, what is done, what is open, what is blocked and on whom, the next command.

## Mandatory Workflow
1. **Inspect:** Read this file, relevant specs and subsystem instructions, current Git state/branch/HEAD, recent history, target files, and existing tests. Check for concurrent edits.
2. **Trace:** Follow the feature from user entry point through state, logic, callbacks, data, persistence, errors, and final outcome. Search for existing implementation before adding another.
3. **Acceptance criteria:** Before coding, write concrete, observable acceptance criteria tied to the requirement.
4. **Implement:** Make the smallest complete change. No placeholders, fake functionality, silent scope cuts, or unrelated refactors.
5. **Test:** Add or update meaningful behavioral/regression tests. Run relevant tests, then broader checks/build/lint where feasible. Never weaken/delete tests or suppress failures to get green.
6. **Audit:** Inspect the entire diff, changed-file list, regressions, edge cases, unused/dead code, and requirement coverage. Where practical, independently challenge the implementation.
7. **Report:** State exact files, criteria fulfilled, commands actually run and results, blockers, risks, unverified behavior, and Git status.

## Direct-Main Workflow
- Work directly on `main`. Do not create task branches or pull requests unless the user explicitly changes this instruction.
- Before writing, confirm branch, HEAD, status, and recent commits. Do not stage or commit unrelated or concurrent work.
- Never force-push, rewrite history, reset/clean, discard edits, or use destructive Git commands.
- Push only the task's intended changes to `main`, after reviewing the complete diff and checks. If push is blocked, state what is committed locally versus remotely; do not claim it was pushed.
- If a file changes during work, re-read and incorporate it. If ownership/conflict is unclear, stop and preserve all contributions.

## Completion Is Evidence-Based
- **Visual acceptance:** review screens at realistic sizes, inspect actual rendered evidence where feasible, and assess hierarchy, composition, activity-specific UX, meaningful graphics, typography, spacing, interaction states, motion, theme consistency, accessibility, and polish. Report functional status separately from visual acceptance. See `docs/quality/VISUAL_ACCEPTANCE.md`.
A feature is **not complete** because it compiles, renders, has a test, or is described as implemented. Use the project's `docs/quality/DEFINITION_OF_DONE.md` and `docs/quality/FEATURE_ACCEPTANCE.md`. Mark each criterion as implemented, tested, end-to-end verified, blocked, or not implemented. Never label unverified behavior as verified.

## High-Risk Areas
Use extra care for diagnostics/calibration, learner model/evidence, SRS/retention, session planning and composition, EVPM/ranking, AI evaluation, ContentGate, content discovery/provenance/grounding/versioning, persistence/migrations, navigation, shared UI, and themes. Understand downstream dependencies before changing contracts, scoring, models, planner behavior, or persistence. Add regression tests for behavior changes. Re-check any claimed shared invariant boundary before modifying architecture.

## Data and AI Safety
- Preserve learner data. Never reset/delete data or rewrite migrations to simplify work. Preserve upgrade paths.
- Treat generated code, AI output, retrieved content, and agent claims as untrusted until checked.
- Check APIs and dependencies against the actual codebase. Check lifecycle, threading/coroutines, races, state consistency, adaptive logic, accessibility, language quality, and regressions.
- For educational content, structural tests do not establish German correctness or pedagogical quality. Separate automated validation from editorial review.

## Failure Protocol
When validation fails, inspect complete diagnostics and identify the earliest causal error. Distinguish code defects from environment/network/SDK/dependency/runner failures. Fix confirmed defects and add a regression test. Never bypass gates. Limit repair attempts to three for the same failure; then report evidence and blocker without guessing.

## Stop and Report
Stop the affected work and report if you encounter an unclear requirement, conflicting instructions, destructive implications, unexpected concurrent edits, unavailable dependencies, or inability to verify. Do not improvise by changing scope, removing requirements, or declaring success.

## Final Report
Provide: task; requirements/acceptance criteria; files changed; implementation; test/build commands and real results; blockers and risks; unverified items; and whether changes are uncommitted, committed, or pushed. Be factual and concise.

**Principle: Inspect first. Trace the complete journey. Implement fully. Verify honestly.**
