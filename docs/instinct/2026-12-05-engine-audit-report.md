# Engine & feature audit — german-c1-mastery @ a0e1874 (main)

Lane G, 5 Dec 2026. Read of the scheduling/SRS, placement, exam, session and content paths in
`domain-engine`, `domain-vocabulary`, `data-app` and the app's wiring. 15 weaknesses, roughly
impact-ordered, with file:line refs against a0e1874. First patch batch (5 stacked patches, tests
included) attached. **Uncompiled until CI** — verified with `git apply --check` on a pristine
clone (all 5 apply in order) and delimiter balance checks, not by a Gradle build or test run.

## The 15 weaknesses

1. **FSRS first review double-counts the grade** — `domain-engine/.../FsrsScheduler.kt:48-63` (pre-patch).
   With no previous state, stability was seeded from `initialStability(g)` and then the lapse branch
   multiplied it again (grade 1: 0.4d -> 0.14d, ~3.4 h), and difficulty was re-shifted on top of
   `initialDifficulty(g)` (grade 1: 9 -> 10). FSRS-4 fixes first-review S/D to the grade's initials.
   Live path for every vocab card (rollout = 100). → patch 0001.
2. **Scheduler doc says legacy is the default; it is not** — `FsrsScheduler.kt:10-12` vs
   `VocabularySrsRollout.kt:36` (`FSRS_ROLLOUT_PERCENT = 100`, owner decision 3 Dec). The header
   still told every reader the legacy law is the default. → patch 0001 (header corrected).
3. **Recall-floor ordering breaks the due/new invariant** — `SrsCardPrioritizer.kt:46-50, 132-150`,
   floor default 0.7 in `VocabularySrsRollout.kt:31`, applied at every session length since 4 Dec.
   The floor path replaces the tier sort: ALL above-floor scheduled cards (including not-yet-due at
   R=98%) outrank new introductions, contradicting the file's own structural invariant ("new cards
   outrank not-yet-due scheduled"). Not patched: the 4 Dec spec change is documented as deliberate,
   so this needs an owner decision, not a drive-by fix.
4. **`plannedSessionMinutes` is dead but still threaded** — `SrsCardPrioritizer.kt:41-43`
   ("kept for callers but no longer gates anything"), still wired from `DiagnosticController.kt:940`.
   Dead parameter on a hot path invites wrong assumptions. Not patched (API surface decision).
5. **Hören exam section unbounded** — `ExamSimulationEngine.kt:186`: every listening mission in the
   corpus became exam tasks inside one 40-min section; other sections were capped. → patch 0004
   (cap at the official 2 tasks).
6. **Schreiben exam section assembled only one text** — `ExamSimulationEngine.kt:211`: official
   Goethe C1 Schreiben is two texts (Teil 1 Stellungnahme + Teil 2) in the 75-min budget. → patch 0005.
7. **Sprechen `weakestDimension` was alphabetical** — `ExamSimulationEngine.kt:370`:
   `minOrNull()` over dimension-name strings returns "coherence" whenever present, regardless of
   scores. → patch 0002 (dimension of the lowest-scoring task).
8. **Speaking collocation scoring used substring matching** — `ExamSimulationEngine.kt:442-443`:
   `it in tokens` on a lowercased String is `contains()`, so "Rat" matched inside "Demokratie" and
   inflated the hit rate 40% of the blend. → patch 0003 (whole-token membership via the coverage
   scorer's tokenizer).
9. **Skipped exam sections vanish from the total** — `ExamSimulationEngine.kt:388-398`: the total
   renormalizes over evaluated sections, so skipping Sprechen drops its 25% weight instead of
   scoring 0. Readiness looks better than the real exam would. Not patched (scoring-policy decision).
10. **Assembled Lesen items carry fabricated metadata** — `ExamSimulationEngine.kt:152-170`: every
    passage-derived item is tagged pillar=NOMINALISIERUNG, archetype=CASE_GOVERNMENT, difficulty=3.
    If answers record under these ids, pillar/archetype analytics ingest false attributions.
    Not patched (needs a real-metadata source per item).
11. **Placement additive penalty works against its documented intent** — `PlacementEngine.kt:111`:
    `TIER_WEIGHT * difficultyTier * 0.25` adds 4x more fixed penalty for a hard item than an easy
    one, while the doc says the pull should be stronger for items well below the estimate. The
    `miss` term still dominates in aggregate, so the effect is diluted differentiation, not an
    inversion. Suggest scaling the additive term by tier distance instead. Not patched.
12. **Placement result depends on answer order** — `PlacementEngine.kt:105-116`: sequential mastery
    updates make the same answer set produce different estimates in different item orders. Sorting
    by tier before applying would canonize. Not patched.
13. **Pronunciation SRS cards ignore the FSRS rollout** — `DiagnosticController.kt:1937`
    (`recordPronunciationReview` always uses the legacy law) while vocab reviews branch on
    `useFsrs` (`DiagnosticRecording.kt:316-321`). Same table, two scheduling laws, so
    pronunciation cards get legacy intervals although the owner decision was FSRS everywhere.
    Not patched (touches review behavior; worth an explicit decision).
14. **Pronunciation card IDs come from `line.hashCode()`** — `DiagnosticController.kt:1932`:
    `"pron_${line.hashCode().toUInt()}"`. hashCode is stable but not injective; two different
    spoken lines can collide into one shared SRS card and corrupt each other's schedule.
    Not patched.
15. **Planner interest seam contradicts its own policy** — `DailySessionPlanner.kt:129-134, 190-198`:
    `interestScoresFor()` documents that declared interests must never bias the primary skill and
    returns an empty map as a seam, yet `primarySkill()` still adds `interest * W_INTEREST` keyed by
    skill name. The first caller to wire real interest scores reintroduces the forbidden bias.
    Not patched.

Checked and NOT counted: the legacy and FSRS retrievability curves share the same FACTOR/DECAY
constants, so due-ness computed by the legacy curve over FSRS-written rows is consistent (only
clamp floors differ). RepoBundleLoader/YearExpansion parsing already runs on Dispatchers.IO with
per-entry hardening; ContentAssetStore skill matching already parses JSON instead of substring
matching.

## Patch batch 1 (stacked, apply in order against a0e1874)

| patch | finding | change | tests |
|---|---|---|---|
| 0001-fsrs-first-review-initials.patch | 1, 2 | First review returns the grade's initial S/D exactly; stale header doc corrected; unused DAY_MS removed | pins initials for grades 1-4; first-review interval reproduces target retention |
| 0002-exam-sprechen-weakest-dimension.patch | 7 | weakest = dimension of the lowest-scoring task | two-task fixture where old code returned the wrong dimension |
| 0003-exam-speaking-collocation-token-match.patch | 8 | whole-token collocation membership via ShadowingCoverageScorer.tokenize | "Rat geben" vs "Demokratie" transcript scores 60, not 100 |
| 0004-exam-hoeren-two-task-cap.patch | 5 | Hören capped at 2 missions | 3-mission input yields tasks from the first two only |
| 0005-exam-schreiben-two-texts.patch | 6 | Schreiben assembles up to 2 texts | 2 prompts -> 2 tasks |

Behavioral impact to flag for the merge decision: 0001 lengthens first-review "Again" intervals
(0.14d -> 0.4d) and lowers first-review difficulty for grades 1-2 on every install; 0004/0005 change
assembled exam length; 0002/0003 change reported Sprechen scores/dimensions (more honest, sometimes
lower). Existing pinned expectations (`ExamSimulationEngineTest` report test, `FsrsSchedulerTest`
first-review test) were traced by hand and remain valid under the patches.

Verification: `git apply --check` of all five patches in order on a pristine clone at a0e1874 —
clean. No Gradle/CI run from here; compile and `./gradlew testDebugUnitTest` are the CI proof.
