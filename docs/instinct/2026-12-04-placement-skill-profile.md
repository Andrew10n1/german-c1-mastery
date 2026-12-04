# Per-skill placement (2026-12-04, Instinct)

New files, no existing placement code changed:
- domain-engine PlacementSkillProfile.kt: five skills (Hören, Sprechen, Lesen, Schreiben, Grammatik). Hören and Lesen from objective items (same tier-band update as PlacementEngine), Sprechen and Schreiben from can-do self-ratings (lower confidence), optional separately labelled recording estimate for Sprechen, Grammatik from the existing PlacementEngine mastery.
- data-app PlacementSkillBankLoader.kt: asset c1_placement_skill_bank.json (schema in the file header); built-in du-form can-do statements when the asset is absent.
- app PlacementSkillResultScreen.kt: flat five-row result, PaletteB tokens only, du-form.
- Tests: PlacementSkillProfileTest, PlacementSkillBankLoaderTest, PlacementSkillResultShotTest (render).
Not built yet: the question flow (answering the objective items and rating the can-do statements), saving the result, and the Whisper recording capture for the Sprechen extra. The results screen takes a SkillProfile and nothing calls it yet.
Status: domain-engine compiles locally; everything else UNCOMPILED. CI is the proof.

## Flow (added same day)
- PlacementSkillFlowPlan (data-app): one Lesen item and one Hören item per tier, one can-do per tier for Sprechen and Schreiben, options shuffled per item with a seed.
- PlacementSkillFlowScreen: questions, can-do ratings, then the five-row result. Reached from route placement_skills, which the grammar placement now opens when it finishes (before: it went back to the hub).
- Hören: the route plays the unit's curated listening episode (RepoBundleLoader unit.listeningEpisode.audioUrl) with HybridC1AudioController.togglePodcastStream, same player family as the session listening step. Only units with a real audioUrl are asked; otherwise Hören stays "offen". CAVEAT: the whole episode streams from 0:00, the bank has no clip offsets, and the audio was never heard by us.
- Persistence: PlacementSkillResultStore (DataStore file german_c1_placement_skills, no Room). Saved when the result screen appears, latest only. Nothing in the planner reads it yet; PlacementSkillResultStore.flow/load is the hook.
- Asset c1_placement_skill_bank.json (lane S, v2: 8 Hören flagged unverifiedAudio, 8 Lesen, 16 can-do). Tiers are uncalibrated. UNCOMPILED.
