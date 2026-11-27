# Definition of Done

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
