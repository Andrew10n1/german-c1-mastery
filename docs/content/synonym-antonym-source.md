# Synonym/antonym source (28 Nov 2026)


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **SUPERSEDED 29 Nov 2026 — "Verification on 28 Nov was blocked: `origin/main` does not
  compile".** The compile errors are fixed: visual-lane compile errors at `53160dd`/`60d6c1f`,
  test-suite compile errors 269/270 fixed at `a7ac5317` (1 remains, `col_ges_095`). The
  `SynonymAntonymBankIntegrityTest` itself is still **unrun** — no run is recorded — so the bank
  is UNVERIFIED, not "blocked".
- **SUPERSEDED 29 Nov 2026 — "Wiring the bank … is the visual lane's scope".** The wiring
  landed at `99b763b1` (28 Nov): the bank is now wired into the vocabulary surface
  (`VocabularySources.kt`, `parseSynonymAntonymBank`); verbatim fixtures (syn_001/013/029/030)
  were added to `VocabularySourcesTest` in the grammar lane (`74ddf89a`). The bank is still
  AI-curated, editorial review pending.
- **NOT verified:** no compile, no test run, no CI, no device in this pass.

`app/src/main/assets/c1_synonym_antonym_bank.json` provides 30 curated
C1-level SYNONYM/ANTONYM pairs with per-entry `register`, `exampleDe` and
`source`. This is the source that `VocabularySources.kt` says would unblock
SYNONYM/ANTONYM semantic-map groups.

**Honest status:** `reviewStatus: ai-curated-editorial-review-pending`. It is
curated from repo-owned data and standard German usage, but **not** human-reviewed;
do not present it as reviewed or as a certified CEFR resource.

`SynonymAntonymBankIntegrityTest` pins structure, uniqueness, relations and
example grounding. Verification on 28 Nov was **blocked**: `origin/main` does not
compile because of concurrent edits in the visual lane (`ReadingStructure.kt`,
`SentenceBuilder.kt`). Re-run the test once that lane compiles.

Wiring the bank into visual components is the visual lane's scope; this change
only supplies the data.
