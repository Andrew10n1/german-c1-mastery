# Phase 2: remove the orphan editorial hero drawable

Date: 2 December 2026

## Finding

`app/src/main/res/drawable-nodpi/hero_editorial_focus.png` was a 14,554-byte drawable that had already been documented as an orphan in `app/src/main/res/raw/credits.md`. The 29 Nov audit stated that it had no code references, was never rendered, and that deletion was a cleanup decision still awaiting publication.

The current tree still contained the asset, despite the newer Heute cover no longer using it.

## Reference trace

- Verified the file in the current Git tree at blob `c4ba159e82477e1752406b609836dfee7de29e36` (14,554 bytes).
- Repository-wide search for `hero_editorial_focus` returned documentation/provenance records only, not production source or tests.
- Separate searches for `R.drawable.hero_editorial_focus`, XML `@drawable/hero_editorial_focus`, and dynamic `getIdentifier` usage returned no references.
- The current `TodayJourney.kt` and `CoachHomeScreen.kt` sources were inspected; the Heute cover is assembled through `HeuteCover` and does not load this resource.
- No manifest, navigation, serialization, reflection, or generated-resource consumer was found. Android's generated `R.drawable` symbol would require a source reference, which the searches did not find.

## Change

- Deleted the unused drawable from `app/src/main/res/drawable-nodpi/`.
- Updated the bundled credits/provenance file to record that the asset is no longer shipped while retaining its historical source record.
- Added a dated correction to the 29 Nov transformation inventory. Its 72-file count remains a historical snapshot; the current `drawable-nodpi` directory has 71 files.
- No live screen, visual composition, learner-facing content, or public contract changed.

## Validation and limits

- Source/reference assertions: no direct Kotlin resource reference, XML reference, dynamic resource lookup, or plain-name source reference was found.
- Git tree verification confirmed the exact asset path, blob SHA, and size before deletion.
- The deletion and documentation correction are committed atomically.
- No APK build, resource merge, Gradle task, or Android test was run in this GitHub-API-only execution environment. CI for the new head must verify resource processing.
