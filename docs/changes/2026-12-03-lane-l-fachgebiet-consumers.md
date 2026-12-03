# 3 Dec 2026 (Instinct), lane L: Fachgebiet consumers for Tagesplan and Prüfung

Branch `feat/lane-l-fachgebiet-consumers`, based on `feat/lane-m-fachgebiet` (Lane M's
personalisation spine: `PersonalisationProfile`, `Fachgebiet`, `InterestTopics`).

Andrew wants his field, interests and language style to shape the whole app. This change
makes the Tagesplan scenario/skills mix and the Startpunkt/Prüfung task contexts read the
profile. Every consumer takes the profile as a parameter; nothing reads raw preferences.
Empty profile or no match: `profile.pick()` returns the input order, so neutral setups are
byte-identical to before.

## Slots

1. `PersonalizedExerciseProjector.prioritizePersonalizedExercises` (domain-engine) — new
   `profile` parameter. `personalisationBoost`: a selected field whose
   `Fachgebiet.contextTrackIds` contains the exercise's track adds up to 26 (scaled by
   field share); explicit `tags` add up to 24 via `PersonalisationProfile.score`.
   After ranking, the slot index doubles as the register slot:
   `profile.registerFor(index)` picks Standard/informell per exercise via the new
   `PersonalizedExercise.inRegister` extension (blank variants keep the standard text).
2. `C1CurriculumRepository` (data-app) — profile-parameterized selectors:
   `getSpeakingPrompts(profile)`, `getGoetheSpeakingScenarios(profile)`,
   `getWritingPrompts(profile)`, `getReadingPassages(profile)`,
   `getAuthenticListeningMissions(profile)`, `getConversations(profile)`,
   `getMediations(profile)`, `getAllExercises(profile)`. Tags derive from the item's
   context track (mapped through `Fachgebiet.contextTrackIds`) plus its topic/title.
   The no-arg getters keep their exact previous behavior.
3. `YearExpansionLoader` / `PersonalizedLibraryLoader` — parses Lane O's
   `c1_field_scenarios.json` and `c1_field_speaking_prompts.json` (fail-closed like every
   year pack: a missing or broken file serves an empty pool). New optional keys:
   `tags`, `germanInputInformell`, `speakingTaskInformell`, `interactionTaskInformell`,
   `transferTaskInformell` on exercises; `tags`, `targetSentenceInformell` on speaking
   prompts. Existing packs have no such keys and parse unchanged.

   Field scenarios land in a separate `LoadedYearExpansion.fieldExercises` pool, NOT in
   `extraExercises`: all 48 entries are lean (no audio spec, comprehension tasks,
   register alternatives, speech reductions), so merging them into the personalized
   library breaks its content contract (ExampleRobolectricTest, r49 failure). The
   Tagesplan mix merges them at read time — `CurriculumGateway.getFieldExercises()`
   (default empty), `C1CurriculumRepository` override, and `DiagnosticController`
   appends only profile-MATCHING overlays (requireMatch) to the projector input, so an
   empty profile yields exactly the library and the prioritized == library invariant
   holds. Field speaking prompts merge into `speakingPrompts` directly (full shape, ids
   disjoint from the base bank).
4. `ScenarioFamilyGenerator.generateAllFamiliesAndExercises(missions, profile)` — missions
   whose track belongs to a selected field generate first, weighted by field share
   (stable; empty profile keeps input order).
5. Prüfung (`MainActivity` exam route) — the assembly input now uses the profile-ordered
   pools, so the paper prefers reading/listening/writing/speaking contexts in the user's
   field. `ExamSimulationEngine` itself is untouched; scoring and rubrics unchanged.
6. Placement (Startpunkt) — deliberately no slot: `PlacementEngine` items are fixed
   diagnostic questions with no alternative contexts.
7. `HoerenPruefungsformatLoader` bank — untouched: the asset has no tags and no live
   consumer was found.

`MainViewModel` builds the profile from the same four flows as the spine
(`_contentInterests`, `_contentFields`, `_fieldWeights`, `_styleWeights`) and passes it
into `DiagnosticController.buildMasterControlState` (new defaulted parameter), so the
Tagesplan reacts to field and style changes. The track-rotation wiring (Lane M) is
unchanged and now derives from the same profile value.

## Model additions (core-model, all defaulted, backward compatible)

- `PersonalizedExercise.tags`, `germanInputInformell`, `speakingTaskInformell`,
  `interactionTaskInformell`, `transferTaskInformell`
- `C1SpeakingPromptSpec.tags`, `targetSentenceInformell`

## Tests

`app/src/test/java/com/example/PersonalisationConsumersTest.kt`: empty profile keeps
baseline order; a selected field boosts its track; Lane O field-bank tags boost tagged
exercises; informell slots swap only authored variants; neutral profiles keep standard
texts.

## Not in this change

- Entdecken/feed ranking (Lane M), coach/debrief/persona feedback text (other lanes),
  scoring and rubrics, DB schema.
- The register choice needs Lane O's `*Informell` variants to be visible; until the banks
  ship, `inRegister` is a no-op on real content.
