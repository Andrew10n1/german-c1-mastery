# Universal language platform migration

## Implemented foundation

The domain package \`domain/language\` now provides canonical BCP-47 language tags, language metadata including native name, writing systems and text direction, pack-defined skill identifiers, configurable proficiency frameworks, versioned language-pack manifests and an immutable pack catalog.

These types are deliberately independent of German C1 curriculum classes. The German C1 pack now declares its existing six-pillar grammar placement as a 12-response minimum across all six dimensions. This still does not add a universal assessment runtime: the current Android quiz and scorer remain German-specific.

## Remaining migration gates

1. **Learner identity and persistence.** Add a learner-selected target language, language-pack id/version, proficiency framework and level to the persisted learner profile. Define Room migrations, backup/restore behavior and multi-language profile ownership before changing existing records.
2. **Generic learning model.** Move evidence, mastery, task, objective and session-planning contracts from \`C1SkillDomain\` and \`C1Pillar\` to stable pack-defined skill/objective ids. Keep German-specific pillars as an adapter within the German C1 pack.
3. **Content pack runtime.** Define a validated, versioned content schema for lessons, exercises, media, answer keys, references, audio transcripts and rubric metadata. Add pack integrity, provenance, compatibility and signature checks before importing content.
4. **Assessment and AI.** Make prompts, rubrics, accepted alternatives, pronunciation models and evaluation thresholds explicit pack capabilities. A language pack must not inherit German grammar assumptions or a German C1 rubric.
5. **Planning and evidence.** Make session composition operate on generic skills and proficiency descriptors. Calibrate confidence per skill, retain evidence provenance and never infer a learner's overall level from insufficient domain coverage.
6. **Localization and accessibility.** Move visible strings into locale resources, support RTL layouts and script-aware typography, and test dynamic type, TalkBack, audio controls and low-connectivity use.
7. **Product validation.** Require teacher-reviewed benchmark cases, content review, native-speaker audio review and learner scenario tests for each released language/framework/level combination.

## Non-negotiable compatibility rule

Do not replace or rename the working German C1 implementation in one large migration. Introduce adapters around existing models and migrate one vertical slice at a time: placement, one lesson, one production task, evidence recording, and the next-session recommendation. A second language must pass the same end-to-end contract before the platform can be described as universal.
