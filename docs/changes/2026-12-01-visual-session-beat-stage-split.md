# renderVisualLessonBeat stage split (CI build enabler)

1 Dec 2026, Instinct. Pre-authorized by the owner via the coordinator
("decide and finish, no stops... you may split VisualSessionBeat.kt without
asking, behavior-preserving, main branch, label change in docs").

## Why

`compileDebugKotlin` on the 7 GB GitHub-hosted runners died in the Kotlin
2.x FIR data-flow analysis of `renderVisualLessonBeat`
(`app/src/main/java/com/example/ui/screens/VisualSessionBeat.kt`): first an
out-of-heap kill at -Xmx6g (exit 143), then, with the heap raised to 10 g
plus a 10 GB swapfile, no longer killed but 73+ minutes of swap thrash,
cut off by the 75-minute job timeout. The DFA cost scales with the size of
a single function body, and this composable had grown to ~730 lines with
six staged pilot-flow blocks and the reading-passage block.

## What changed

Behavior-preserving extraction only: the six pilot stage bodies
(deck/puzzle, vocabulary, listening, video, recall) and the
reading-passage body moved into local `@Composable` functions declared at
their original position inside the same `if`/`let` blocks and called
immediately. All captures (`unit`, `beat`, `palette`, callbacks, local
helpers `advanceTo`/`hostOf`, remember state) are unchanged because the
functions stay nested at the exact site of the original code. No logic,
ordering, test tags, or strings touched. `git diff` shows pure moves plus
the wrapper declarations and call lines.

Heap returned to -Xmx6g (fits the 7 GB runner RAM without swap thrash now
that the DFA peak is split); the 10 GB swapfile step stays as a safety
net.

## Evidence ladder

- Source-inspected: brace balance verified programmatically (581->587
  balanced pairs, exactly the six added wrappers); no `return` statements
  other than the terminal ones and an in-lambda `return@forEach` existed
  in the moved ranges.
- Uncompiled at push; CI (compileDebugKotlin + unit tests + lint) is the
  gate.

## Follow-up (same push series): ArticleReaderOverlay chrome extraction

The first split did not clear the FIR DFA OOM (`exitSafeCall`, run
46570797615 at 6g). Comparative analysis against the last green build
(721e1009, Nov 26, green at -Xmx4g) showed the grown hotspots:
ArticleReaderOverlay grew from <=9 to 30 safe calls (840 lines), and
buildOptimalStint from 15 to 26 (1097 lines), while
buildMasterControlState barely moved (64->66). The overlay's entire
chrome tree (CompositionLocalProvider/Surface/Box/Column/WordMeaningSheet)
is now a nested `articleChrome()` composable declared and called at the
original site; content verified identical modulo the wrapper lines.
buildOptimalStint remains the next candidate if the analysis still
exceeds the heap.

## Follow-up 2: heap shape, not just size

Run 46573746952 (ArticleReaderOverlay split) still OOMed at 6g after 14.5
min. Two targeted function splits did not move it, so the peak is not one
function: the Kotlin 2.x session retains analysis state across the whole
module, which grew ~41k lines since the Nov 26 green build at 4g. The
peak is therefore only marginally over 6g. New shape: -Xmx7g with
-XX:SoftMaxHeapSize=5500m so G1 collects hard at 5.5g but may burst to 7g
(7 GB runner RAM + existing 10 GB swapfile absorbs the burst without the
10g-heap thrash that ran 73 min unfinished).

## Follow-up 3: buildOptimalStint block extraction (staged, gate 1)

Run 46576113897 (7g + SoftMaxHeapSize) OOMed after 20.5 min — peak >7g.
Stage 1 of the staged complexity reduction the coordinator authorized:
the seven self-contained beat-assembly blocks of buildOptimalStint
(discover, transfer, personalized, media, SRS, repo-units, football;
391 of ~1065 body lines) are now local functions called at their original
positions. Blocks with outward-used locals (quiz, production prompts,
writing, speaking) were left inline. Verified: git diff contains only the
21 wrapper lines; no content line changed; blocks contain no bare
return/break/continue and no later-used val declarations.
