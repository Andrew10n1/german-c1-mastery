# Phase 2: fix navigation-test polling loops

Date: 2 December 2026

## Finding

`HomeToSessionNavigationTest` used five `repeat` polling loops and `return@repeat` when a UI marker appeared. In Kotlin, `return@repeat` returns from the current lambda invocation; it does not terminate the enclosing `repeat`. Each loop therefore continued through all iterations after its condition was already satisfied.

Four loops slept for 120 ms on every iteration, imposing up to 7.2 seconds per wait even when the target appeared immediately. The final header loop also continued all 20 settle passes after finding its marker.

## Change

- Replaced the five manual polling loops with the Compose test rule's `waitUntil`.
- Preserved the previous maximum wait budgets: 7.2 seconds for each startup/navigation marker and 2.4 seconds for the final header marker.
- The wait now returns as soon as its predicate becomes true, without unconditional sleeps or redundant iterations.
- Preserved the existing tags, click order, diagnostics, screenshot names, and destination assertions.

No production code, learner-facing behavior, route, public contract, or learning-engine behavior changed.

## Validation and limits

- Source assertions verify all five polling sites use `compose.waitUntil`, the old `return@repeat`/sleep loops are absent, and all navigation markers/clicks/assertions remain.
- The Compose test rule's `waitUntil` is already used elsewhere in the repository's Robolectric and Android UI tests.
- Kotlin test execution and Android compilation were not run locally; CI for the updated PR head must verify the test.
