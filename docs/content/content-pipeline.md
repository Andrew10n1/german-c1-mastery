# Curriculum content pipeline


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **SUPERSEDED 29 Nov 2026 — "no curriculum content was modified in the 27 Nov work".** That
  sentence describes 27 Nov only. On 28 Nov the LanguageTool corrections modified the bundle
  (496 corrections, `dfb5f57f` + `8f0751c7`); the pipeline itself is unchanged and the synonym/
  antonym bank was wired at `99b763b1` (28 Nov).

> **Last status (27 Nov 2026):** the pipeline below is unchanged — no curriculum content was
> modified in the 27 Nov work. The §47.7 Coach-hub change adds one new *skill domain*
> (`C1SkillDomain.COLLOCATIONS`) for UI presentation; the underlying content bundle is the same.

## Runtime loading

Source paths below are relative to `app/src/main/java/com/example/`; asset paths are relative to `app/src/main/assets/`.

`C1CurriculumRepository` is the app-facing entry point for bundled learning material. It combines three loader outputs:

- `RepoBundleLoader` parses `app/src/main/assets/c1_repo_bundle.json`, including curriculum units, unit decks, conversations, mediation tasks, vocabulary, and quiz items.
- `PersonalizedLibraryLoader` parses `app/src/main/assets/c1_personalized_library.json`.
- `YearExpansionLoader` parses the year expansion assets: scenario packs, media audit, vocabulary/probes, authentic listening missions, speaking scenarios, writing prompts, general-domain scenarios, and reading passages.

The repository merges vocabularies and quiz banks, deduplicates selected records by normalized expression or ID, and creates additional scenario families and exercises from authentic listening missions through `ScenarioFamilyGenerator`. The repository's getters are the runtime interface used by the controller and UI; adding a JSON record does not make it learner-visible unless a loader parses it and a consumer presents or selects it.

## Content assets

Assets are JSON under `app/src/main/assets/`. The current loader inputs include:

| Asset | Purpose |
|---|---|
| `c1_repo_bundle.json` | Core units, visual decks, and bundled practice/reference material |
| `c1_personalized_library.json` | Personalized exercises and scenario families |
| `c1_year_scenarios_pack1.json` – `pack3.json` | Additional scenario/exercise records |
| `c1_year_chunks_probes.json` | Vocabulary cards and explicit quiz probes |
| `c1_year_media_audit.json` | Media missions, audit metadata, and additional families |
| `c1_year_authentic_missions.json` | Listening missions and derived practice inputs |
| `c1_year_speaking_scenarios.json` | Speaking scenarios |
| `c1_year_writing_prompts.json` | Writing prompts |
| `c1_new_domain_scenarios.json` | Additional general-domain families and exercises |
| `c1_reading_passages.json` | Long-form reading passages |

Check `YearExpansionLoader.load()` and `RepoBundleLoader.parseBundle()` before choosing an asset schema. Existing models and parsing functions define the required fields and fallback behavior.

## Authoring and verification

1. Add original material using the existing model/schema and stable unique IDs.
2. Ensure the loader parses the new fields and the repository exposes the records.
3. Confirm a consumer actually renders or selects the material. Parsed-but-unused data is not an implemented learning activity.
4. Run focused content integrity/unit tests for IDs, answer indices, references, and repository inclusion.
5. Request independent German-language review for language quality and appropriateness. Structural tests do not establish pedagogical validity or exam calibration.

See [Content audit](content-audit.md) for the current inventory, concrete examples, known limitations, and audit scope.
