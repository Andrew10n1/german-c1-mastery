---
id: ci-fir-dfa-oom-2026-12-01
type: qa
---

## Root cause: why the build fails (evidence-based)

**Symptom (identical across all failing runs):** `compileDebugKotlin` dies with
`java.lang.OutOfMemoryError: Java heap space` inside the Kotlin 2.2.10 (K2)
frontend's data-flow analysis:
`org.jetbrains.kotlin.fir.resolve.dfa.FirDataFlowAnalyzer.exitSafeCall` →
`LogicSystem.addImplication` → `PersistentHashMapBuilder.put` — i.e. the
nullable-flow implication graph of a single function grows past the heap.

**Runner reality (from the CI log itself):** `RUNNER MEMORY: total=7GB free=6GB`
on ubuntu-latest — not the 16 GB the workflow comment assumed. Disk 72G/14G free.

**Heap ladder (compile step duration before death):**

| run | SHA | config | result |
|---|---|---|---|
| 46570797615 | a94813bb | -Xmx6g | OOM after ~11 min |
| 46573746952 | 9fcc34f0 | -Xmx6g (+ArticleReaderOverlay split) | OOM after ~14.5 min |
| 46576113897 | 70282f1b | -Xmx7g, SoftMaxHeapSize 5.5g | OOM after ~20.5 min |
| 46560434223 | 53894a06 | -Xmx10g + 10 GB swapfile | no OOM, but swap-thrash: compile unfinished after 73 min, killed by 75-min job cap |
| green baseline | 721e1009 (Nov 26) | -Xmx4g | green |

**Why it started failing:** the app module grew ~41,747 net Kotlin lines across
218 files since the Nov 26 green build. K2's DFA cost is super-linear in
function size and nullable-flow complexity; the module's densest functions at
HEAD: `buildMasterControlState` (66 safe calls, 882 lines),
`concludeDailyStintAndAdapt` (27, 305), `buildOptimalStint` (26, 1097),
`ArticleReaderOverlay` (30, 840). Two of these were already cut down
(ArticleReaderOverlay chrome extraction; buildOptimalStint stage-1: 7
self-contained blocks, 391 lines, into local functions — both pure-wrap
verified, zero behavior change).

**Is a permanent fix possible?** Yes, three levers, cheapest first:
1. **Kotlin upgrade** (2.2.10 → latest 2.2.x/2.3.x): JetBrains has shipped
   several K2 DFA memory fixes (KT-71757 class). Low risk, might not suffice
   alone.
2. **Per-function complexity reduction** (in progress, staged): cuts the peak
   at the source; each stage is compile-gated.
3. **Module split** (app → feature/library modules): the real permanent fix.
   DFA memory is bounded per compilation unit; splitting caps the peak
   structurally and also speeds up every build. High effort, do deliberately.
Not viable: more heap (free runners are hard-capped at 7 GB), K2 → K1
downgrade (regression).

## Resolution (1 Dec 2026, ~08:09)

The owner ordered the repository flipped to **public** (personal-data
exposure in commit metadata — name/uni email, phone-derived commit email,
device serial — explicitly accepted after the pre-flip scan; no history
scrub). Public repositories get the standard ubuntu-latest runner at
**4 CPU / 16 GB RAM**, free and unlimited
(https://docs.github.com/en/actions/reference/runners/github-hosted-runners).
The 10 GB swapfile step was removed from ci.yml, android-quality.yml and
screenshots.yml; the heap stays at -Xmx10g in-process — the only
configuration that never OOMed — now backed by physical RAM instead of
swap. The staged complexity reduction work (ArticleReaderOverlay,
buildOptimalStint) remains merged and useful: it cuts compile peak and
wall time regardless of runner size.
