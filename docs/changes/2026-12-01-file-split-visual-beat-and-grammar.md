# Splitting the two largest UI files — 1 Dec 2026

Tier-3 work on compile cost: `:app:compileDebugKotlin` compiles every file in one
task, so the files that dominate the source tree are also the ones that make the
compile slow and memory-hungry. This note records the splits that have landed and
what is still pending.

## Landed

- `app/src/main/java/com/example/ui/components/visuallearning/GrammarDiagramModels.kt`
  (new, 144 lines) — the plain-data grammar diagram model: `GrammarTopic`,
  `VerbPosition`, `ClauseKind`, `Voice`, `Mood`, `DiagramWord`, `DiagramClause`,
  `AnnotatedSentence`, `ClauseStructureModel`, `TransformationPair`. Moved out of
  `GrammarDiagrams.kt`, which is now 2,253 lines (was 2,390).
- `app/src/main/java/com/example/ui/screens/VisualBeatTypes.kt` (new, 128 lines) —
  `VisualBeatType`, `resolveVisualBeatType`, `beatHasRenderableContent`,
  `iconForEmptyBeat`, `VisualBeatEmptyCard`, `pillarMood`. Moved out of
  `VisualSessionBeat.kt`, which is now 3,142 lines (was 3,235).
- Fifteen imports orphaned by that move were removed from `VisualSessionBeat.kt`
  (181 → 166); a scan reports no unused imports left in the file.

Both new files keep the original package, so no call site changed. The three
helpers in `VisualBeatTypes.kt` are `internal` instead of `private` only because
their callers stay in the sibling file.

## Still pending

- `MainViewModel.kt` (3,417 lines) and `DiagnosticController.kt` (5,317 lines) are
  each a single class. A Kotlin class cannot span files, so splitting them means
  extracting new types and rewriting call sites — a semantic refactor, not a move.
- Splitting `:app` into modules (`:engine`, `:ui`, `:data`) is the change that
  would actually reduce peak compiler memory, since each module compiles as its
  own task.

## Verification status

`npm run lint`, `npm test` (135 passed, 368 subtests) and `npm run build`
(130 relative links) pass on the tree that contains the splits. That is not a
compile. The `Android CI` gate for commits `8ab97ea6` and `741ad862` was still
running when this note was written, so the Kotlin side is unverified; the first
green run is the evidence that the moves compile.
