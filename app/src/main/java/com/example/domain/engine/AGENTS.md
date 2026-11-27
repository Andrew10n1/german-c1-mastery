# Domain Engine Agent Instructions

Read root `AGENTS.md` and relevant master specification first. These rules apply to learner/domain engines, adaptive planning, content decisions, scoring, and persistence-adjacent logic.

- Trace input evidence through decision logic to the final activity/result. Identify every caller and downstream consumer before changing contracts.
- Preserve determinism where intended; test boundary conditions, empty/invalid data, ties, timeouts, stale evidence, and alternate paths.
- Never hardcode outputs to satisfy tests, fabricate learner evidence, inflate mastery, or bypass content/quality gates.
- Adaptive decisions must be explainable by real inputs and must not silently ignore available learner evidence.
- Planner blueprints/metadata are not proof that meaningful activity content is generated or delivered. Verify concrete beats/content and their completion/feedback.
- Test invariants at the shared boundary and show alternate paths cannot bypass them.
- Database and learner-data changes must preserve existing records and migration paths.
- Automated content checks cannot substitute for editorial review of German accuracy, CEFR level, naturalness, or pedagogy.
- Document changed decision logic and material tradeoffs; include a regression test for every confirmed defect.
