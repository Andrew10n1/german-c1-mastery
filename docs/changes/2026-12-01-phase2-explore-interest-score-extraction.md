# Phase 2: extract Explore relevance scoring

Date: 1 Dec 2026

## Changes

- Extracted the existing Explore interest-ranking expression from ExploreScreen into a pure exploreInterestScore helper in ExploreResourceHelpers.
- Reused one token-separator regex rather than reconstructing it in the scoring helper.
- Kept the scoring inputs and prefix-match semantics unchanged: resource title, summary, source name, and topic tokens; each topic token still counts when either token starts with the other.

## Regression coverage

- Added a test for matching across title, summary, and source.
- Added a prefix-match case and a nonmatching topic case.

## Validation and limits

- Source-level checks verified the old inline block is gone, the sort delegates to the helper, the helper preserves the previous predicate, and the test assertions are present.
- Kotlin unit tests, compilation, lint, and device checks were not run in this environment.

No curriculum/content, visual redesign, persistence/schema, public contracts, or core learning-engine scoring/behavior changed. The Explore ranking behavior is preserved; only its implementation was extracted for readability and testability.