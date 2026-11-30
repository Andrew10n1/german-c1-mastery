# Authentic-content-first curriculum migration — 1 Dec 2026

Owner directive (1 Dec 2026, two consecutive execution directives): the primary
reading experience of all 46 units moves from AI-generated passages to
deliberately selected, verified authentic German sources; AI texts stay in the
app as explicitly labeled learning support.

## Implementation state (this change, source-level)

- `domain/model/AuthenticReadingAnchor.kt`: anchor model with honest
  availability (`VERIFIED` / `PARTIAL` / `PAYWALLED` / `UNRESOLVED`), primary +
  fallback source refs, research-grounded comprehension, source vocabulary with
  verbatim short-quote context, grammar patterns, speaking/writing transfer
  prompts, and the research-time verification date.
- `data/curriculum/AuthenticReadingLoader.kt`: fail-closed loader for
  `assets/c1_authentic_readings.json` (missing asset = empty mapping, current
  behavior unchanged; invalid entries dropped with logged reasons). Bridges an
  anchor to `GermanLearningResource`, so fetching, extraction, paywall
  detection, caching, honest failure states, the reader, word lookup and the
  evidence pipeline are the existing ones — no second reader.
- `assets/c1_authentic_readings.json` v1: all 46 units mapped to a primary and
  a fallback source, each live-checked at research time (HTTP 200, text
  extraction, word count, publication date, no paywall, all primaries distinct,
  none duplicates the unit's listening piece). Content fields (summaryDe,
  comprehension, vocabulary, grammar patterns, prompts) ship as schema v2 when
  the research addenda merge; the mapping test enforces them from v2 on.
- `C1CurriculumRepository.getAuthenticAnchor/getAllAuthenticAnchors` and
  `MainViewModel.openLessonArticle("unit_anchor_<unitId>")` resolution.
- Unit reading beat (`VisualSessionBeat.kt`): `AuthenticAnchorCard` leads with
  publisher, title, date, word count, access note and "Im Original lesen"
  (native reader overlay); `SourceVocabularySection` terms tap into the same
  lookup → save → SRS flow as reader words, preserving context sentence, source
  title and URL; `SourceComprehensionSection` runs research-grounded questions
  and records them via `recordReadingCardResult` as `unit_anchor_quiz_<unitId>`.
  The AI passage renders below an explicit `KI-LERNTEXT` label.
- Lesesaal (`ReadingLibraryScreen.kt`): "AUTHENTISCHE QUELLEN" section leads
  (compact anchor cards opening the native reader); the former passage list
  follows under an explicit "KI-LERNTEXTE · ÜBUNGSMATERIAL" header.

## Acceptance checks added

`app/src/test/java/com/example/AuthenticReadingMappingTest.kt`:
- Loader fixtures: verified parse, paywalled → `preferOriginal`, invalid
  primary dropped, invalid comprehension item dropped (anchor kept),
  UNRESOLVED kept as explicit state, missing asset = empty not crash.
- Shipped mapping (when the asset exists): exactly the bundle's 46 unit ids,
  no duplicate primary URLs, https only, verification date present, fallback
  required for PARTIAL/PAYWALLED, and (schema v2) summary/comprehension/
  vocabulary/speaking/writing present for every VERIFIED unit.
- Explicit invariant: no unit may be missing from the mapping (the silent
  AI-as-primary case the directive forbids).

## Verification

- Repository gate: `npm run lint` pass, `npm run build` (docs links) pass,
  `npm test` not runnable in this workspace (`pytest` not installed — same
  environment limit as before).
- Kotlin compile and the new JVM tests are CI-gated; no runner was available
  at push time (GitHub-hosted Actions quota block, see handoff). **Uncompiled.**

## Deliberate non-changes

- The AI passages, their questions, glosses and SRS/quiz derivatives are kept
  and remain reachable as labeled practice material.
- The existing listening layer (already 100% authentic, verified) is unchanged.
- Paywalled sources are never bypassed; `preferOriginal` turns them into the
  honest external-open state.

## Open

- Research addenda (summaryDe, comprehension items, target vocabulary, grammar
  patterns, speaking/writing prompts per unit) merge as they arrive; asset
  bumps to schema v2 then.
- Speaking/writing beats read the anchor transfer prompts (wired when the
  addendum data lands).
- Device/visual verification of the new beat and Lesesaal sections.

## Update 1 Dez 2026, ~00:22: Asset v2 — Inhalte vollständig

Alle 46 Einheiten haben jetzt die kuratierten Inhalte (Zusammenfassung,
Wortschatz mit Originalzitaten, Verständnisfragen mit Evidenz,
Grammatikmuster, Sprech- und Schreibprompts); `version: 2` aktiviert die
Inhalts-Assertions im Mapping-Test. Vier Primärquellen wurden durch die
überarbeitete Quellenkarte ersetzt (Audio-only-Seiten ohne Fließtext).
Bekannte Fit-Hinweise der Recherche (s0-retrieve, s0-diagnose,
c1x-explain-participles indirekt) sind in den Quell-Records vermerkt; die
c1x-exp-Inhalte folgen dem Textthema und wurden gegen die Einheitsziele
geprüft. Uncompiled; CI entscheidet.
