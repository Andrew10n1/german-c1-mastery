# Definition of Done

19 December 2026 (Instinct). Use the applicable checks below and the canonical [landing and CI procedure](MAIN-LANDING.md), not dated workflow directions.

A task is complete only when all applicable criteria have evidence. A checkbox without evidence is not proof. Report each criterion as **Verified**, **Implemented but not verified**, **Blocked**, or **Not implemented**.

## Requirement
- [ ] Authoritative requirement/specification identified and read.
- [ ] Acceptance criteria are concrete and observable.
- [ ] No requirements silently omitted, weakened, or substituted.

## Implementation
- [ ] Complete behavior implemented, not merely UI/architecture/metadata.
- [ ] Existing implementation searched and reused appropriately.
- [ ] Error, empty, loading, edge, and alternate paths considered where applicable.
- [ ] No placeholders, fake behavior, unrelated cleanup, or accidental scope expansion.
- [ ] Data and backwards compatibility preserved.

## Verification
- [ ] Relevant behavioral tests added/updated.
- [ ] Tests exercise behavior and assert outcomes, not just construction/rendering.
- [ ] Tests run on the current source state; cached/stale results are not presented as fresh.
- [ ] Relevant integration/UI/end-to-end tests run where feasible.
- [ ] Build, static analysis, and broader regression checks run where feasible.
- [ ] Failures investigated; tests not disabled, deleted, weakened, or suppressed to obtain green.
- [ ] Diff and changed files reviewed for regressions.

## Evidence
- [ ] Each requirement mapped to implementation and verification method/result.
- [ ] Actual command, environment, and result recorded.
- [ ] Remaining limitations, risks, and unverified paths disclosed.

A screen rendering, successful compilation, existence of a class, or a test added/run in isolation does not establish feature completion.

## Existing Engine and Coach Changes
- [ ] Existing engine/Coach implementation and data flow inspected before modifying or replacing it.
- [ ] Concrete defect, limitation, or requirement gap documented; no speculative rewrite or duplicate subsystem.
- [ ] Real evidence-to-next-decision path traced (evidence, learner state, planner, selected activity, outcome, persistence, next plan).
- [ ] Behavior regression tests added/updated for affected engine/Coach capabilities.
- [ ] Learner-facing Coach claims/recommendations are grounded in real evidence and actionable.
- [ ] Capability maturity reported separately as implemented, isolated-tested, integrated, end-to-end verified, or learning-impact validated. Do not overclaim.

## Authentic Resources and Vocabulary Capture
- [ ] Resource-specific internal article/audio/video/transcript experience implemented where permitted, with honest fallback and provenance.
- [ ] Contextual translation/explanation works on selected text/expressions.
- [ ] Tap-to-add vocabulary creates a deduplicated, persisted, reviewable training item with context.
- [ ] Authentic content is connected to adaptive daily session planning/controller.
- [ ] Source-grounded activities, resource validation, rights/access restrictions, and fallback paths are tested.
- [ ] End-to-end resource → learner evidence → next daily-session adaptation is demonstrated for supported formats.

## Immersive Media Experience Acceptance
- [ ] Each resource type has a distinct, purpose-built premium reader/player experience, not generic web/player UI.
- [ ] Actual rendered article/audio/video/transcript screens and transitions inspected on realistic screen sizes.
- [ ] Controls, gestures, state feedback, playback/reading continuity, overlays and contextual vocabulary interactions verified.
- [ ] Accessibility, responsiveness, motion, buffering/interruption/error states and source limitations verified as applicable.
- [ ] Visual status reported honestly; "immersive" or "premium" is not claimed without inspected evidence.

## Core Product Experience Acceptance (Non-Negotiable)
- [ ] Feature has clear learner value and completes the end-to-end learner journey, not merely a functional screen.
- [ ] UI/UX is distinctive, premium, coherent, intuitive, fluid, and free of generic-template feel, unnecessary clutter, friction, dead ends, and state loss.
- [ ] Visual teaching is used where it materially improves comprehension; diagrams/illustrations/models are purposeful and accurate, not decoration.
- [ ] Immersive/authentic learning is integrated naturally rather than reduced to repetitive worksheet-like interactions.
- [ ] Personalization/adaptation is grounded in actual learner evidence and delivers a relevant next experience.
- [ ] Rendered screens and important states are visually inspected at realistic sizes.
- [ ] A feature that is technically functional but generic, ordinary, fragmented, frustrating, or not visually verified is not considered complete.

## Product-Wide Art Direction Acceptance (Owner Visual Reference)
- [ ] Premium cinematic/editorial visual direction is consistently present across all major app hubs, activities, readers/players, dialogs, and states, not just showcase media screens.
- [ ] Dark foundation, accents, typography, imagery, composition, depth, motion and spacing form a coherent Sonare identity without copying the reference or forcing identical layouts.
- [ ] Screens are purpose-built. Generic Material/card/dashboard templates are not the final art direction.
- [ ] Visual learning graphics are accurate and instructional; no decorative filler or fake data visualizations.
- [ ] Complete journeys across Heute, Entdecken, Studio and Bibliothek, plus contextual Coach, Profil and Fortschritt have been visually inspected, with the weakest surface identified and improved.

## Landing and reviewing changed surfaces

- Follow [Landing and CI](MAIN-LANDING.md) on the exact candidate; keep one concise evidence note. No separate screenshot workflow, pull request or routine signature gate. Visual evidence is still required for relevant changes.
- Art direction: dark Sonare identity, current scoped palette, typography and purposeful depth; no decorative filler or copied reference.
- Learning purpose: the experience helps the learner do something specific and shows the result honestly.
- Hierarchy and originality: a readable dominant focus and a layout made for the activity rather than a generic template.
- Execution: realistic rendered states and actual motion/interaction when material. Comparison shots or clips are useful when they answer the question; they are not substitutes for a working path. Keep functional and visual conclusions separate.
