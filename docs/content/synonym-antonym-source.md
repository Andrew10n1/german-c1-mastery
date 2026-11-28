# Synonym/antonym source (28 Nov 2026)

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
