# Change log, 24 November 2026 (Europe/Berlin), Instinct: source-genre concept graphics

## Implemented
- `ui/components/SourceGenreVisual.kt`: app-made concept cards labelled "APP-GRAFIK · NICHT VOM ANBIETER", keyed to a source's GENRE, not to a specific article: argument map (ZEIT, Deutschlandfunk, Kommentar), 5-W grid (Tagesschau, DW, ZDFheute), cause-effect chain (Quarks, SWR Wissen, Terra X, scinexx, Einstein, Planet Wissen), colloquial chunks (Easy German, Rasenfunk, Deutschland3000, SWR Landesschau, BR Lohnt sich das). Matching is keyword based (`sourceGenreFor`); unknown sources get no graphic.
- Placement (`VisualSessionBeat.kt`): article practice card shows the aid above the task text and instead of the generic pillar fallback diagram; listening/media beat shows it directly under the source header and above the Blindhören / Notizen / Transkript tabs.

## Tests
- Unit: `SourceGenreVisualTest` (genre mapping, unknown source gives none, every genre has nodes and connectors).
- Render proof (CI artifact `beat-card-screenshots`): `SourceGenreVisualShotTest` (four genre cards and the article practice card), plus the existing listening-card test now shows the aid on a real Tagesschau mission.

## Not done / limits
- Aids are generic per genre. They do not explain or visualise a specific article or episode; article-specific visual comprehension is NOT implemented.
- Sources outside the keyword list (other feeds, user-added sources) show no aid.
- Video beats and the Entdecken reader are not covered. Not checked on a device.

## Home score display (Instinct, 24 Nov, requested by the owner)
- `CoachHomeScreen` "Dein Stand" tiles used to print `overallC1Index` (hardcoded fallback 52 in `DiagnosticController`, no evidence) and `functionalC1ReadinessPercent` (fallback 0) unconditionally. They now show "Offen" unless `hasScoredSkillEvidence` / `hasFunctionalReadinessEvidence` (same conditions the engine already uses) are true. Score formulas unchanged. Test: `HomeScoreTextTest`. Not device-checked.

## Entdecken simplification, roadmap tab, roadmap art (Instinct, 24 Nov, requested by the owner)
- Entdecken tabs are now Magazin, Artikel, Videos, Podcasts, Abgeschlossen. Removed: Alle, Lernwissen, Gemerkt, Empfohlen and the verification-status row (content kept: Lernwissen and news/science formats appear under Artikel; Merken stays a card action). Completion is explicit: "Als abgeschlossen markieren" on cards, stored as `explore_completed_resource_urls_v1` (DataStore). Opening a link does not complete anything. Completed items leave the category tabs and show only under Abgeschlossen. Limit: a completed item that later drops out of the live feed and was never saved cannot be shown (only URLs are stored).
- Roadmap: opened from Fortschritt, it now keeps the Fortschritt dock tab selected (`dockRouteFor`); before, the dock fell back to Heute.
- Roadmap art: added `res/raw/keep.xml` keeping `chapter_stage*` and `unit_*` drawables. Cause is a hypothesis (resource shrinker removes drawables only referenced by name, `isShrinkResources = true`); not verified on a release APK.
- Tests: `ExploreTabsTest`. Not device-checked.

## Follow-up (Instinct, 24 Nov)
- Entdecken tabs now wrap (FlowRow) so every tab, including Abgeschlossen, is fully visible at phone width.
- Render tests added: `HomeAndDockShotTest` (home tiles showing "Offen" without evidence; dock with Fortschritt selected for the roadmap route). `HomeStatRow` extracted from `CoachHomeScreen` for this.
- Limitations kept honest: source-genre cards are generic scaffolds per source type, not topic or article diagrams; the roadmap art keep rule is an unverified fix (no release APK inspected).

## Personal-data cleanup (Instinct, 24 Nov, requested by the owner)
- Removed the owner's name, postal address and university e-mail from current files: in-app Impressum/Datenschutz text (`LegalDocumentScreen.kt`), `docs/legal-pages/impressum.html` and `privacy.html`, and the LICENSE copyright line (now "German C1 Mastery contributors"). First-name mentions in code comments, tests and docs were made neutral ("the owner").
- The legal texts now contain explicit placeholders. A German Impressum needs real provider details before the app or pages are published; nothing was invented.
- NOT removed: git history (earlier commits still contain these values), published release assets, any forks/clones, and the GitHub account handle in the repository URL. Removing history needs a rewrite and force push, which is not done.

## Release-resource retention check (Instinct, 24 Nov)
- Android quality workflow now runs `aapt2 dump resources` on the release APK built by `:app:assembleRelease` and records how many `chapter_stage*` and `unit_*` drawables survive shrinking (artifact `release-resource-retention`). This is the evidence for the roadmap blank-art question. Until it reports non-zero counts and the art is seen on a device, the roadmap-art fix stays UNVERIFIED.
- Reporting semantics: "tests" counts include skipped tests. Passed = tests minus skipped minus failures minus errors.
- Learning aids are generic per genre, not article-specific illustrations. Privacy cleanup covered text files only; binary assets were not scanned.
