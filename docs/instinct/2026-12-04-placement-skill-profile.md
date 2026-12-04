# Per-skill placement (2026-12-04, Instinct)

New files, no existing placement code changed:
- domain-engine PlacementSkillProfile.kt: five skills (Hören, Sprechen, Lesen, Schreiben, Grammatik). Hören and Lesen from objective items (same tier-band update as PlacementEngine), Sprechen and Schreiben from can-do self-ratings (lower confidence), optional separately labelled recording estimate for Sprechen, Grammatik from the existing PlacementEngine mastery.
- data-app PlacementSkillBankLoader.kt: asset c1_placement_skill_bank.json (schema in the file header); built-in du-form can-do statements when the asset is absent.
- app PlacementSkillResultScreen.kt: flat five-row result, PaletteB tokens only, du-form.
- Tests: PlacementSkillProfileTest, PlacementSkillBankLoaderTest, PlacementSkillResultShotTest (render).
Not built yet: the question flow (answering the objective items and rating the can-do statements), saving the result, and the Whisper recording capture for the Sprechen extra. The results screen takes a SkillProfile and nothing calls it yet.
Status: domain-engine compiles locally; everything else UNCOMPILED. CI is the proof.
