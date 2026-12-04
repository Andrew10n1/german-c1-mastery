# Coverage-targeted input (4 Dec 2026, Instinct)

Goal (learning-lane rec 1): choose reading texts with 95-98% known-word coverage and listening
texts with 90-95%, so input is understandable but still teaches. Basis: Hu and Nation 2000,
van Zeeland and Schmitt 2013. The research found the app had no such selection (VocabCoverage had
no production caller).

## Code
- `domain-engine/.../coverage/CoverageLexicon.kt`: form -> lemma -> rank lookup, suffix fallback.
- `CoverageScorer.kt`: per-text coverage, verdict (TOO_HARD / IN_BAND / TOO_EASY / TOO_SHORT), unknown lemmas by frequency.
- `CoverageTargetSelector.kt`: ranks candidate texts, in-band first. `assumedRankCeilingForLevel` is ASSUMED (CEFR size estimates), replace with learner evidence.
- Tests: `app/src/test/java/com/example/CoverageTargetingTest.kt`.
- Asset: `app/src/main/assets/de_coverage_lexicon.tsv`, built by `tools/coverage/build_lexicon.py`.

## Data sources and licences (free licences only)
| Source | Use | Licence |
|---|---|---|
| hermitdave/FrequencyWords, de 2018 50k (OpenSubtitles) | surface-form counts | content CC-BY-SA-4.0, code MIT |
| michmech/lemmatization-lists, German | form -> lemma pairs | ODbL-1.0 (upstream: Naber's Morphologie-Lexikon, checked 4 Dec 2026: CC BY-SA 4.0 per danielnaber.de/morphologie; Hunspell dictionaries from OpenOffice.org: per-dictionary licences NOT yet checked) |

Requested but NOT used:
- DeReWo (IDS Mannheim): its page says commercial use is not allowed. Fails the free-licence rule if the app is ever sold.
- SUBTLEX-DE (OSF): licence set to "Other", terms not confirmed free.
- Leipzig Wortschatz lists: typically CC BY-NC.

Open items: attribution screen text for CC-BY-SA and ODbL (share-alike applies to the derived asset); confirm Hunspell/Naber upstream terms; OpenSubtitles is spoken-register, so formal C1 vocabulary ranks low and coverage is underestimated for written texts (conservative direction).

## Status
**LICENCE UNVERIFIED, NOT FOR RELEASE** until the Hunspell upstream is cleared. Attribution lines required: FrequencyWords (CC-BY-SA-4.0), lemmatization-lists (ODbL-1.0), Naber (CC-BY-SA-4.0). Fallback if unclean: Wiktionary-derived lemma data (CC BY-SA).

Engine + asset + tests only. Not yet wired into the daily mission/article choice. Not verified until CI is green.

## Wiring (added 4 Dec 2026)
`AuthenticLessonEngine.selectMission(..., coverage: CoverageContext? = null)`: when given, coverage breaks ties inside the best-scoring tier (listening band 90-95 percent); null keeps the legacy hash tiebreak. No call site passes a context yet, so app behaviour is unchanged. Reading passages are not wired. Needs: a lexicon loader from assets and the learner's KnownVocabulary (rank ceiling from level, ASSUMED, plus mastered cards).
