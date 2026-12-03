---
id: current-state-2026-12-01
type: status
---

# Current product and implementation truth — 1 Dec 2026

> **Superseded 3 Dec 2026 (Berlin, Instinct)** by [CURRENT-STATE-2026-12-03.md](CURRENT-STATE-2026-12-03.md). Note that CI is no longer red: it runs on 16 GB hosted runners and recent `main` heads are green. Everything below is the 1 Dec record.

Supersedes [CURRENT-STATE-2026-11-30.md](CURRENT-STATE-2026-11-30.md), which
stays as the 30 Nov historical record. HEAD at writing: `addedf83`.

**One-line truth: the owner's 1 Dec work order is fully implemented and pushed
to `main`, and none of it is build-verified. Android CI has been red since
26 Nov for a single infrastructure reason — the Kotlin 2.2.10 K2 data-flow
analysis of the grown app module peaks past the 7 GB RAM of the free
GitHub-hosted runners. Every CI failure since 00:32 on 1 Dec is memory or
timeout; none is a code, test or lint failure.**

## The product

Sonare. German C1 mastery. Dark editorial shell (Obsidian `#111214`, Editorial
Paper `#EEE9DF` reading surface, Antique Gold `#D2A452`), four destinations:
Heute / Entdecken / Studio / Bibliothek. Photographic, editorial layouts; no
gamified chrome.

## The 1 Dec work order — status per outcome

### 1. Full overhaul directive (11 sections): implemented, uncompiled

The migration architecture for authentic-content-first learning is in:
`AuthenticReadingLoader` (fail-closed bundled-asset loader),
`C1CurriculumRepository.getAuthenticAnchor`, reader ViewModel/UI wiring,
Lesesaal surface, source-vocabulary taps into the existing lookup → save →
SRS pipeline, source-based speak/write prompts ahead of generic unit tasks,
and the session-beat anchor integration (`AuthenticAnchorCard`,
`SourceVocabularySection`, `SourceComprehensionSection`; the AI passage stays
visible as an explicitly labeled `KI-Lerntext` support, never removed).
Change notes: [authentic-content-first curriculum](changes/2026-12-01-authentic-content-first-curriculum.md)
and the [stage-split note](changes/2026-12-01-visual-session-beat-stage-split.md).

### 2. Reference-image comparison: done, no code gaps

[reference-comparison-2026-12-01.md](qa/reference-comparison-2026-12-01.md):
all 5 surfaces match the 8 owner-supplied reference images; 2 deliberate
reader deviations documented; zero code gaps. Nothing to fix, so nothing to
runtime-verify for this outcome.

### 3. All 46 units migrated to verified authentic German primary sources

Asset v2 (`c7a7d27b` plus verbatim-quote expansions `e815427d`): 46/46 units
carry a full authentic primary reading with source URL, vocabulary and
comprehension, plus a fallback source each. Integrity gates pre-validated
offline (JSON shape, unit-id coverage, expression/quote substring checks
against the research bundle). Four sources re-verified live on 1 Dec (WDR
Neukamm, BR24 tariff, BR24 Stadtbäume, DLF Kultur: HTTP 200, quotes verbatim
on-page). Seven short vocabulary quotes stand on the researcher's substring
verification only.

## Verification state (honest ladder)

- `npm run lint`, `npm run build` (docs link check 118/0),
  `scripts/repo_consistency_check` — green locally.
- Kotlin compile, unit tests, lint, androidTest compile — **no result on any
  commit since 26 Nov**; the compile step runs out of memory before tests run.
- No Robolectric screenshot artifacts, no emulator pass, no device pass.
- Everything merged on 1 Dec is **uncompiled at push** and must not be quoted
  as tested.

## Why CI is red — build-failure root cause

Full evidence in [ci-fir-dfa-oom-2026-12-01.md](quality/ci-fir-dfa-oom-2026-12-01.md).
Short version: `compileDebugKotlin` OOMs in
`FirDataFlowAnalyzer.exitSafeCall` (nullable-flow implication graph). The
module grew ~41.7k net Kotlin lines across 218 files since the last green
build (`721e1009`, 26 Nov, green at 4 GB heap). Observed ladder: 6g heap OOM
after ~11 min, 7g after ~20.5 min, 10g + 10 GB swapfile no OOM but 73+ min of
thrash. Fixes in flight: staged extraction of the densest functions
(`ArticleReaderOverlay`, `buildOptimalStint` stage 1 pushed; `buildMasterControlState`,
`concludeDailyStintAndAdapt` staged next), each stage pure-wrap verified and
compile-gated in CI. Permanent fix options ranked there: Kotlin upgrade,
continued complexity reduction, module split.

## Update ~08:09: repository is public, CI moved to 16 GB runners

Owner-ordered flip to public (exposure accepted, see the root-cause note's
resolution section). Public repos receive 4 CPU / 16 GB ubuntu-latest
runners at no cost; swap steps removed, heap -Xmx10g in-process. First CI
run on the new capacity is being dispatched; the "Verification state" and
root-cause sections above describe the situation before the flip.

## Blockers owned by the owner

- Imprint publisher identity (`LegalDocumentScreen.kt` ~line 63): placeholder
  needs the owner's legal name/address. Reported 1 Dec early morning, open.

## What must not happen

- Do not mark any 1 Dec outcome "tested" or "verified" until a green CI run
  exists on the containing commit.
- Do not quote test counts; the last recorded full-suite baseline remains
  27 Nov (`291f323`, 929 tests / 0 failures) and is stale for current HEAD.
