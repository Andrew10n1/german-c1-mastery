# Phase 2: Explore cleanup reconciled with current main (1 Dec 2026)

## Branch reconciliation
The cleanup branch had diverged from current main (5 cleanup commits ahead and 15 main commits behind). This commit uses current main as its first parent and the previous cleanup head as its second parent, preserving both histories without force-pushing. Earlier cleanup work was re-evaluated against the module moves on main rather than copied blindly.

## Implemented
- Removed the unused savedResourceUrls local and unused Compose semantics.role import from ExploreScreen.kt.
- Removed the second filter row that was unreachable behind literal if (false && ...), plus its topicOptions and sourceOptions computations. The active topic/source state, filtering predicates, topic strip, category tabs, and reset behavior remain.
- Extracted the existing title/summary/source interest-ranking calculation into exploreInterestScore in ExploreResourceHelpers.kt. It preserves lowercasing, token splitting, prefix matching in either direction, per-topic token counting, and descending sort.
- Reused the existing ceil import in estimateReadingTime.

## ResourceFilters retained
The current main tree has ResourceFilters.kt under data-app/ and its test under app/src/test/. Repository search found the declaration and test but no production caller. The historical branch deletion was not re-applied: the master specification section 12.2 still lists topic, skill, format, difficulty, duration, source, freshness, seen, saved, and recommended filters. Removing the relocated model without reconciling that requirement would be premature.

## Verification and limits
- Source checks: the dead row/options and unused local/import are absent; active filters remain; the sort delegates to the helper; the helper and regression test preserve the original predicate; the ceil call uses its existing import; documentation index is updated.
- A small JavaScript simulation of the scorer cases returned the expected scores 4, 1, and 0. This is a source-level sanity check, not execution of Kotlin.
- Kotlin unit tests, Android compile, lint, device tests, and visual inspection were not run. No local Android checkout/toolchain is available in this GitHub-API-only environment.
- This is a focused cleanup slice, not a comprehensive Phase 2 audit.