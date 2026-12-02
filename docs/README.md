- **[Phase 2 shared JSON-LD extraction](changes/2026-12-02-phase2-shared-jsonld-extraction.md)**: removes identical JSON-LD script scanning and article/@graph expansion from the article-body and lead-image paths in `:data-app`; preserves order, malformed-script handling, paywall checks, image validation, and HTML fallback.
- **[Phase 2 podcast enclosure URI reuse](changes/2026-12-02-phase2-podcast-enclosure-uri-reuse.md)**: reuses the parsed enclosure URI for both path-extension detection and HTTPS/public-host validation, avoiding a second parse while preserving the public validator and existing URL policy.
- **[Phase 2 shared HTTPS URI parser](changes/2026-12-02-phase2-shared-https-uri-parser.md)**: extracts the identical absolute-HTTPS, user-info, port, and hostname checks shared by `:domain-engine`'s content trust and video source policies; host allowlists and path decisions remain separate. Adds video-policy edge-case coverage. Kotlin execution remains CI-gated.
- **[Phase 2 remove unused JSONArray map extension](changes/2026-12-02-phase2-remove-unused-json-array-map.md)**: removes an internal generic helper with no production call sites and its test-only caller; the three string conversion helpers and their semantic tests remain.
- **[Phase 2 audio notification permission manifest](changes/2026-12-02-phase2-audio-notification-permission-manifest.md)**: declares POST_NOTIFICATIONS in the audio library manifest, matching its guarded NotificationManagerCompat.notify call; the application manifest already declares the same permission, so merged app behavior is unchanged.
- **[Phase 2 shared public-network address policy](changes/2026-12-02-phase2-shared-public-address-policy.md)**: consolidates the identical IPv4/IPv6 address predicate used by podcast RSS and public learning-source DNS checks; preserves the existing policy and adds literal-address JVM tests. Kotlin execution remains CI-gated.
- **[Phase 2 podcast URL validation reuse](changes/2026-12-02-phase2-podcast-url-validation-reuse.md)**: avoids resolving DNS twice for each accepted podcast transcript/enclosure URL by retaining the exact validated value; adds a deterministic per-host lookup regression test. URL policy is unchanged. Kotlin tests remain CI-gated.

# Project documentation

- **[Phase 2 redundant Android coroutine dependencies](changes/2026-12-02-phase2-android-coroutine-dependencies.md)**: removes direct `kotlinx-coroutines-android` declarations from five modules that use only core coroutine APIs; retains the dependency in `:audio-app` and `:app`, where Main-dispatcher use is present. Source audit only; Gradle resolution/compilation remains CI-gated.

- **[Phase 2 DataStore public API correction](changes/2026-12-02-phase2-preserve-datastore-public-api.md)**: restored DataStore as an API dependency of `:ui-components` because `FocusStageSoundManager.dataStore` is a public `DataStore<Preferences>` property; also removed a duplicate `map` import. This supersedes the earlier dependency-removal note for `:ui-components`.

- **[Phase 2 data-app JSON test relocation correction](changes/2026-12-02-phase2-data-app-json-test-relocation-correction.md)**: after the shared JSON helpers and tests moved from `:app` to `:data-app`, added the test module's JUnit/`org.json` dependencies and corrected a malformed no-argument test declaration. Source-verified; Gradle test compilation remains pending.

- **[Phase 2 audio module API boundary](changes/2026-12-02-phase2-audio-vocabulary-api-boundary.md)**: narrows `:audio-app -> :domain-vocabulary` to `implementation` (the dependency remains required for a same-package cross-module factory call) and removes the redundant direct `:domain-engine` API edge. Both modules remain available through existing API paths, all four downstream consumers declare their own engine dependency, and public audio signatures expose neither type. Gradle resolution/compilation remains pending.

- **[Phase 2 UI media dependency cleanup](changes/2026-12-02-phase2-ui-media-dependency-cleanup.md)**: removes three unused Activity/Compose dependencies and replaces the unused lifecycle Compose artifact with the lifecycle runtime KTX dependency actually used by the player. Public API edges remain unchanged; Gradle resolution/compilation remains CI-gated.
- **[Phase 2 UI visual-learning dependency cleanup](changes/2026-12-02-phase2-ui-visual-learning-dependency-cleanup.md)**: removes unused Compose Preview, Activity Compose, and Lifecycle Compose dependencies after module-wide source-reference checks; Material Icons and public module API edges are retained. Gradle resolution/compilation remains CI-gated.

- **[Phase 2 audio-app data-app API exposure cleanup](changes/2026-12-02-phase2-audio-app-data-app-api-boundary.md)**: changed `:audio-app -> :data-app` from `api` to `implementation`. The dependency remains for private voice-recording-consent reads/observation; no public audio signature exposes `:data-app` types. All four direct audio consumers already depend on `:data-app` directly. Source-audited; Gradle resolution/compilation remains pending.

- **[Phase 2 AI and vocabulary module API exposure cleanup](changes/2026-12-02-phase2-ai-vocabulary-api-boundaries.md)**: changed implementation-only `:data-app` edges in `:ai-gemini` and `:domain-vocabulary` from `api` to `implementation`, and narrowed `:domain-vocabulary`'s direct `:ai-api` edge. Public signatures remain unchanged; downstream consumers were checked for direct `:data-app` dependencies. Gradle resolution/compilation remains pending.

- **[Phase 2 unused Heute masthead removal](changes/2026-12-02-phase2-remove-unused-home-masthead.md)**: removes the unreferenced internal `HomeMasthead` composable while retaining `TodayRoute`, `DurationSegments`, and `routeWhyToday`, which remain used by `CoachHomeScreen`. Source assertions only; Kotlin compilation/tests remain CI-gated.

- **[Phase 2 orphan editorial hero drawable removal](changes/2026-12-02-phase2-remove-orphan-hero-drawable.md)**: deletes the previously documented, unreferenced 14,554-byte `hero_editorial_focus.png` drawable after Kotlin, XML, and dynamic-resource reference checks; keeps its historical provenance note and corrects the 29 Nov resource-count snapshot. APK/resource processing remains CI-gated.

- **[Phase 2 navigation-test polling correction](changes/2026-12-02-phase2-navigation-test-polling.md)**: replaces five ineffective `return@repeat` polling loops in `HomeToSessionNavigationTest` with Compose `waitUntil`, preserving timeout budgets and navigation assertions while returning immediately when each UI marker appears. Kotlin test execution remains CI-gated.

## Current authoritative status (1 Dec 2026)

- **[Current product and implementation truth](CURRENT-STATE-2026-12-01.md)** is the current snapshot: the 1 Dec work order (overhaul directive, reference comparison, 46/46 authentic primary readings) is implemented and pushed, and none of it is build-verified. Read it before relying on older snapshots. [CURRENT-STATE-2026-11-30.md](CURRENT-STATE-2026-11-30.md) stays as the 30 Nov historical record.
- **[Gradle build cache in CI](changes/2026-12-01-gradle-build-cache-ci.md)**: `--build-cache` is now explicit on every ci.yml gate invocation and `android-quality.yml` gained `setup-gradle` so its builds persist the cache too (1 Dec 2026, Instinct).
- **[Why CI is red](quality/ci-fir-dfa-oom-2026-12-01.md)**: the original failure is Kotlin 2.2.10 K2 data-flow memory pressure. A compiler-stability refactor is now in PR #12, extracting independent builders/projections from `DiagnosticController`; current source-size reduction is documented, but the refactor is not build-verified until Android CI finishes. See [P1 compiler refactor status](changes/2026-12-01-diagnostic-controller-compiler-refactor.md).

- **[Phase 2 data-layer API exposure cleanup](changes/2026-12-02-phase2-data-app-api-surface.md)**: changed `:data-app` from `api` to `implementation` in `:ui-components`, `:ui-media`, and `:ui-visual-learning`. The data-layer types are used inside implementations, not public composable signatures; all current consumers retain direct `:data-app` dependencies. Source-audited; Gradle resolution/compilation remains pending.

- **[Phase 2 unused UI module edge removal](changes/2026-12-02-phase2-remove-unused-ui-media-visual-learning-edge.md)**: removed the unused `:ui-media -> :ui-visual-learning` Gradle API dependency. No source, generated-resource, reflection, serialization, or public-signature references from `:ui-media` to `:ui-visual-learning` were found; the app already depends on both modules directly.
- **[Phase 2 shared word-tap component boundary correction](changes/2026-12-02-phase2-shared-word-tap-component-boundary.md)**: CI exposed an implicit same-package `TappableGermanText` dependency from `:ui-media` into `:ui-visual-learning`; the unchanged component and gesture helpers now live in `:ui-components`, preserving the feature-module dependency direction and existing package/signature.
- **[Phase 2 unused DataStore API exposure removal](changes/2026-12-02-phase2-remove-unused-visual-learning-datastore-api.md)**: removed the unused direct `api(libs.androidx.datastore.preferences)` edge from `:ui-visual-learning`; no source or public signature references exist, while `:data-app` remains an implementation dependency and retains its own DataStore API dependency.

## 30 Nov 2026 status (historical)

- **30 Nov snapshot:** [CURRENT-STATE-2026-11-30.md](CURRENT-STATE-2026-11-30.md) consolidates the live four-destination shell, route ownership, immersive screen expectations, design direction, source-verified work, unverified status and ranked backlog as of 30 Nov.
- **[README](../README.md)** has been rewritten as the current project entry point and status guide.
- Story Mode now has a publisher-source entry from the Article Reader: the original excerpt is verbatim, while follow-on character dialogue and reactions are visibly marked as simulation. The old authored roleplay stories remain separate. See [publisher-source Story Mode](changes/2026-11-30-publisher-source-story-mode.md).
- Saved vocabulary retains its original article title/URL on the SRS practice card. When due, only cards whose URL matches the day's article are appended as that lesson's Retain phase; the card UI shows the recorded origin. No schema migration was needed.
- The daily session now selects an article only after its publisher body has been successfully extracted, stores a bounded verbatim source excerpt as evidence, and feeds that excerpt to the AI assessment context. Unreadable sources fall back to the authentic listening path. It reuses existing Room lesson/stage storage and the native-reader cache. See [article daily-session integration](changes/2026-11-30-authentic-article-daily-session-integration.md).
- The 30 Nov source-trust correction blocks explicitly synthetic reading-bank labels from the authentic-content gate and prevents non-publisher transcript missions from generating transcript-based comprehension content. See [authentic-content provenance guard](changes/2026-11-30-authentic-content-provenance-guard.md). Source-backed production practice remains available for trusted listen-only missions.
- The 30 Nov source change `467ff19` updates shell dock visibility for Article Reader overlay and immersive routes. It is source-verified only; compile, regression tests and device screenshots are pending. It is not proof that the original dock bug is device-resolved.
- The 30 Nov visual redesign commits change several screen compositions but do not constitute a complete app redesign or visual approval. Current status remains unfinished.


This folder is organized by the app's major product and engineering areas. Start here, then use the focused guide for the area you are changing.

## Repository checks

The app builds with Gradle (`./gradlew :app:assembleDebug`). The repository also carries small npm entry points for the parts that do not need the Android toolchain: `npm run lint` parses every workflow file, `npm test` runs the helper-script suite in `scripts/`, and `npm run build` runs `scripts/docs_link_check.py` over the Markdown in `docs/` and the repository root. None of them compiles the app.

## Baseline and status

- [Master specification](MASTER-SPEC.md) — the historical requirements baseline. The owner's 30 Nov 2026 instruction supersedes its five-hub navigation with Heute / Entdecken / Studio / Bibliothek; the app is dark editorial with a warm paper reading surface.
- [Master-spec traceability](qa/master-spec-traceability.md) — requirement-by-requirement implementation status with evidence; the authoritative "what is actually done" record (reconciled 26 Nov 2026, updated 30 Nov 2026; status recount 30 Nov 2026 over all 119 rows: IMPLEMENTED 60 / PARTIAL 43 / NOT ASSESSED 0 / VERIFIED 16 — the earlier 38/62/19 figure in this bullet described an older snapshot and is superseded; the last recorded full-suite baseline is 27 Nov 2026, 929 tests / 0 failures @ `291f323`).
- [Content map](CONTENT_MAP.md) — source-read existence vs connection vs pedagogical integration for every content leg, with the 26 Nov audio/transcript verification results.

> **Reconciliation (28 Nov 2026, updated for HEAD `7d41136b`):** the dated figures below are frozen at their
> 27 Nov commit (`291f323`: 159 classes, 929 tests, 0 failures, 79 skipped) and are not current HEAD. Later snapshots differ by run, not just growth: `RELEASE_NOTES.md` (27 Nov, eighth batch) records 170 suites, 1009 tests, 83 skipped, 0 failures; the [full project audit 28 Nov 2026](qa/full-project-audit-2026-11-28.md) records 926 completed, 5 failed, 1 skipped @ `2f05ad5` (suite uncompilable on `main` until the `ConnectivityMonitorTest` fix in that commit). Current `main` is `7d41136b` (28 Nov 2026, `3ce0aa4` plus the 1.2.6 version bump and doc corrections, no code changes since `3ce0aa4`); no full-suite run on `3ce0aa4` or later is recorded yet — re-run before quoting a current count. Device verification remains pending.

> **Update (29 Nov 2026, HEAD `373cb4f5`, 130 commits since audit HEAD `3ce0aa4`):** the
> reconciliation above is frozen at 28 Nov and `main` has moved on — 12 commits since `e1b7023f`
> (governing photos `eaca91c0`; finish-lane redesigns `9af42af7` Entdecken, `dc6a3b9f` Lesen/Hören,
> `0e3227c1` Heute, `887a70a0` Sprechen, `74ddf89a` grammar, `12639652` reflective, `373cb4f5` Üben).
> Still no full-suite run on `3ce0aa4` or later; the unit-test suite does **not** compile at this
> HEAD (lane F fixed 269/270 sites at `a7ac5317`; 1 error remains, `VocabularySourcesTest.kt:48/53`
> `col_ges_095`). CI is not running (minutes used up). Device verification remains pending.

> **Update (30 Nov 2026, code HEAD `27eab8d1` plus the hardening pass in the working tree):** the
> learner-facing shell changed. The dock is Heute / Entdecken / Studio / Bibliothek; Coach and
> Profil open from Heute's masthead, and the new `StudioScreen` / `BibliothekScreen` carry the
> practice rooms and the saved-word library. That is an owner order of 30 Nov 2026 and supersedes
> MASTER-SPEC §05/§47.1 as written — reconciling the spec text is open, recorded in the
> traceability dated note. Heute itself is the Exam Stage composition (`ExamStageHero`), and the
> three other 30 Nov notes in the change log below record the AI-quiz option contract, the
> `preferOriginal` in-app route and the 42-finding hardening pass (`withTimeout` budgets, workflow
> variables, 48 dp targets, composition-time repository reads, midnight rollover, NaN and index
> guards, transactional backup restore, reminder plural). Verification state at this point:
> `npm run lint`, `npm test` (126) and `npm run build` pass; `:app:kspDebugKotlin` succeeds on the
> hardened tree, so every referenced symbol resolves. The full Kotlin compile and the Android unit
> suite were started on this 4-CPU / 8 GB workspace and did not complete, so **no Kotlin test
> result exists for this tree**; there is no device pass and no rendered screenshot at a real size
> for the new shell or the Exam Stage. CI has not run on these commits.

> **Current implementation note (30 Nov 2026):** the product is Sonare, not Ä. The live shell is
> Heute / Entdecken / Studio / Bibliothek. The [four-destination change note](changes/2026-11-30-four-destination-studio-bibliothek.md)
> records the shell and practice/library destinations; the [Sonare experience completion pass](changes/2026-11-30-sonare-experience-completion-pass.md)
> records the brand-token, launcher, placement, exam-entry, Premium and first-run work completed
> on 30 Nov. Do not treat it as visually approved: current Android CI failed before Gradle while
> preparing Android Studio SDK / Java 17 on the self-hosted runner, and the new UI has not yet
> received a current emulator + physical-device screenshot review.

## Current state (27 Nov 2026)

Repo status: `main` @ `291f323`; the §47.7 Coach-hub and photography batch (DomainHeroes,
CoachHubScreen, ExploreScreen, TodayJourney, SpeakHomeScreen, SessionPriorityPlanner + tests) is
committed, and the premium visual/UX mission (`a60263c`, `3f8ba4b`, `291f323`) sits on top of
it. Latest full suite: `:app:testDebugUnitTest` = **159 classes, 929 tests, 0 failures,
0 errors, 79 skipped** (27 Nov 2026, `--rerun-tasks`). Releases **v1.2.4** and **v1.2.5** are
published on GitHub Releases with an R8-minified, upload-key-signed `app-release.apk` (12.8 MB;
keystore generated 27 Nov 2026, stored outside the repo). One visual item from the last pass is
unproven: nothing here was rendered on a device, so device rows stay open.

- Content: 46 curriculum units (28 core + 18 expansion), 46 visual lesson decks, 46 listening episodes — every episode with a reviewed transcript, key terms and a live-verified direct audio URL.
- Content: 53 exam writing prompts, 750 collocations in 10 domains, 10 discussion tracks, roleplay branch scenes in the story player, German TTS on all unit dialogues, and `c1_curriculum_map.json` pinning every unit to C1 grammar topics, language functions and a can-do statement.
- Engine (26 Nov): measured **placement quiz** seeds per-pillar mastery; **content trust gating** filters unprovenanced readings/listening out of the selection path; **phase budgets** cut over-budget phases in play order. See [the change note](changes/2026-11-26-placement-trust-phase-budgets.md).
- Engine (27 Nov): **ultra-precision calibration batch** `a39b898` (per-item IRT with fitted discriminations, likelihood mastery updates, Fisher-information probe selection, personal RT baseline, CUSUM drift detection, EVPM v2, learned gap weights, per-archetype difficulty — `PrecisionCalibration.kt`); the **3-answer tier gate** is enforced on every promotion path including the `adaptedTier` fallback, with regression tests (`205ead4`); **reliability pass** `8be3e7c` (main-thread `runBlocking` removed, StrictMode in debug, AI-eval retry keeps the draft, migration 21→23 preservation test); scored-evidence simulation test scale fixed (`d3fe12e`).
- Diagnostics: the session-start crash reported on v1.2.4 was root-caused (`onReady` skipped on warm-up timeout / early-return paths) and fixed in `d8aa421` (every path opens the session; 8 s overall warm-up timeout) plus `9659fd4` (diagnostics export now includes the crash report text and a `session_screen_shown` checkpoint). **v1.2.5 ships the fix**; on-device confirmation on the user's phone is still pending.
- Visuals: **Focus Stage immersion batches 1–2** (`5ef748c`, `04564c5`) — scene stages behind session beats, stage sounds with paired haptics and mute, coach debrief skill bars, waveform hero, anchor morph, glass backdrop, launch frame, drop-cap reader, draw-on weekly chart, themed empty states, two-column stage (reduced-motion support later removed app-wide 2 Dec 2026, Instinct); rendered and inspected via Robolectric shot tests (`FocusStageVisualShotTest`).
- Photography (committed): `DomainHeroes.kt` maps the 8 shipped hero photos to domains; Entdecken cards render full-bleed topic photography under the editorial headline, Heute leads with one visual session cover, Üben scenario cards carry their context artwork, Top-Thema opens with a full-bleed band.
- §47.7 Coach hub (committed): Lernprofil rows show knowledge → evidence → confidence → training over **ten** dimensions (`COLLOCATIONS` added); Lernplan shows the next 3 session priorities from `SessionPriorityPlanner`; the coach priority carries "Warum das wichtig ist".
- Visual/UX mission (27 Nov evening, `a60263c`, `3f8ba4b`, `291f323`): Heute starts from inside the cover (`HeroStartAction`, 264 dp hero so the path stays in the 320 dp viewport); Üben opens on "HEUTE IM REVIEW" with an expander and a photo band on "Spontan sprechen"; Entdecken renders `TypographicCover` when a source has no photograph; `DsStateView` replaces raw empty/error text (Coach, Explore, reader, player); `DsIconAction` gives icon-only controls 48 dp; session skip label is German; `MainViewModel.restorableSessionSkippedBeatIds()` restores skipped beats on resume. Per-item status and gaps: [audit](qa/audits/product-visual-ux-audit.md#implementation-status--27-nov-2026-evening) · [change note](changes/2026-11-27-premium-visual-ux-mission.md). One test assertion was corrected, not a behaviour: `SessionInterruptionTest.completedIdsTakePrecedenceOverRestoredSkippedIds` now expects no active beat, matching `SessionController`.
- Still open: `:macrobenchmark:assembleBenchmark` R8 gate; native video/audio player (video path is still a WebView); one credit component; a second hero set; skeletons on Coach/Heute/Fortschritt/Üben; every `PENDING-DEVICE` row in [the device checklist](qa/device-checklist.md) (only one bounded phone run, 25 Nov 2026, on build 1.2.3 — it predates all of the above); a second device pass on the v1.2.5 build.
  > **SUPERSEDED 29 Nov 2026 (old list kept as the 27 Nov record):** the R8 *build* gate is
  > fixed locally (`60d6c1f`, `:macrobenchmark:assembleBenchmark` + `:app:assembleDebug` BUILD
  > SUCCESSFUL) — what is still missing is physical-device baselines (battery 7% +
  > NOT-SELF-INSTRUMENTING blocked the runs; benchmark variants are now unshrunk, so future
  > numbers must be labelled unminified). Native video landed 28 Nov (`VideoLearningPlayer`,
  > `4b8f396`) and a native audio sheet landed the same day (`PodcastAudioSheet`, `55154ddc`);
  > the WebView remains only as the provider-embed fallback for unresolvable sources (N1,
  > `1d676e71`). The credit component is now used in several surfaces (`DsPhotoThumb`,
  > `DsHeroCard` art band, `SceneStage`, `PassageCard`). Device evidence is no longer only the
  > 25 Nov run: an automated pass ran 28–29 Nov 2026 ([summary](qa/device-pass-summary-2026-11-28.md),
  > 5/22 interrupted, no device row done). Still open: second hero set, TalkBack/font-scaling/
  > touch-target device QA, teacher review, and the device pass itself.

## Guides
- [Visual learning and premium UX acceptance](quality/VISUAL_ACCEPTANCE.md) — mandatory visual, graphics, interaction, and rendered-evidence gate for user-facing features.
- [Engine and Coach protection/validation requirements](MASTER-SPEC.md#4718-existing-engine-and-coach-protect-validate-and-leverage) — preserve advanced existing systems, validate end-to-end learning flow, and prioritize learner value.
- [Authentic-resource learning requirements](MASTER-SPEC.md#4719-authentic-content-ingestion-immersive-learning-vocabulary-capture-and-adaptive-session-integration) — internal resource experiences, contextual vocabulary capture, and adaptive feed-to-session integration.
- [Premium immersive player/reader requirements](MASTER-SPEC.md#4720-premium-immersive-media-players-and-reader-experiences-owner-requirement) — signature-quality article, audio, video, and transcript experiences.
- [Core product experience requirements](MASTER-SPEC.md#4721-product-experience-is-a-core-differentiator-and-non-negotiable-quality-bar) — premium UI/UX, visual-based and immersive learning, personalization, and product-wide acceptance gates.
- [Owner visual direction reference](MASTER-SPEC.md#4722-owner-visual-direction-reference-premium-cinematic-editorial-across-the-entire-app) — cinematic premium editorial art direction applied across every app surface and state.
- [Agent standard: the bar and each role's strategy](quality/AGENT-STANDARD.md) — the non-negotiable evidence bar, the verification ladder for this workspace (what each check proves, and its 8 GB limits), and what the AI, UI, engine, data, CI and docs roles each own, when they are done, and what they must avoid.

- [App architecture](architecture/app-architecture.md) — app entry point, layers, and how UI, controller, repository, and persistence fit together.
- [Content pipeline](content/content-pipeline.md) — curriculum assets, loaders, merging, and content authoring touchpoints.
- [Content audit](content/content-audit.md) — baseline inventory, findings, and limitations of the learning material (21 Nov 2026).
- [Content overhaul audit](content/content-overhaul-audit.md) — Workstream 01: source-read audit of all 36 core units, domain skew, 16 grammar topics, speaking/writing/reading/listening, integration and prioritized remediation (23 Nov 2026). Historical: the bundle has since grown to 46 units; counts here describe the audit snapshot, not the current bundle.
- [Adaptive engine and controller](engine/adaptive-engine.md) — how learner evidence, decisions, practice, and adaptation are coordinated.
- [Visual + daily session spec](design/visual-and-daily-session-spec.md) — consolidated «Ä» visual-design and daily-session specification with a requirement-by-requirement traceability map to the code, genuine gaps and waived items (added 25 Nov 2026).
- [UI and navigation](ui/ui-and-navigation.md) — top-level navigation and the purpose of the main screens.
- [Themes, visuals, and motion](visuals/themes-and-visuals.md) — theme identities, design tokens, and visual-learning components.
- [Learner data flow](data/data-flow.md) — local storage, external services, backup, and deletion behavior.
- [FUNino pilot reconciliation](qa/pilot-reconciliation.md) — `pilot/funino-remediation` changes, JVM/screenshot/lint evidence, and honest 30-item status.
- [Device QA checklist](qa/device-checklist.md) — manual device and accessibility checks; results remain pending until run.
- [Theme regression matrix](qa/theme-regression-matrix.md) — per-theme visual checks; this is a test plan, not a validation report.
- [Theme accessibility audit](qa/theme-accessibility-audit.md) — WCAG contrast ratios, color-blindness review, and current motion behavior.
- [Offline capability map](qa/offline-capability-map.md) — what works offline, what fails honestly, and remaining gaps.
- [Performance measurement](qa/performance-measurement.md) — cold-start timing, frame stats caveats, permission checks.
- [23 Nov device smoke](qa/lessons-2026-11-23-device-smoke.md) — emulator walk evidence.
- [Human speaking-rating template](qa/human-rating-template.csv) — CSV fields for recording independent ratings.

## Change log (changes/, dated snapshots)

One dated file per change; evidence in each reflects the tree at its commit, not current HEAD.

2 Dec 2026:
- **[Phase 2 redundant Android coroutine dependencies](changes/2026-12-02-phase2-android-coroutine-dependencies.md)**: removes redundant direct Android coroutine runtime dependencies from five modules while preserving core coroutine dependencies and the two modules with actual Main-dispatcher use.
- **[Phase 2 UI media dependency cleanup](changes/2026-12-02-phase2-ui-media-dependency-cleanup.md)**: removes three unused Compose/Activity artifacts and selects the direct lifecycle runtime KTX dependency; public API edges remain unchanged.
- **[Phase 2 redundant module dependency cleanup](changes/2026-12-02-phase2-redundant-module-dependencies.md)**: removes nine direct dependency declarations already re-exported through existing API dependencies; the transitive dependency graph is preserved. Gradle compilation remains unverified.
- **[Phase 2 current-main reconciliation (2 Dec 2026)](changes/2026-12-02-phase2-reconciliation-and-source-cleanup.md)**: ports the cleanup onto current main, preserving current navigation/test changes and documenting the merge, validation, and limitations.
- **[Phase 2 playback-time formatting consolidation](changes/2026-12-02-phase2-playback-time-formatting-consolidation.md)**: moves identical podcast, video, and listening `M:SS` conversion into `ui-components`, retaining the listening helper as a compatibility wrapper. Regression tests added; Kotlin tests/build/lint not run.
- **[Phase 2 transcript cue timing consolidation](changes/2026-12-02-phase2-transcript-cue-timing-consolidation.md)**: shares the timestamp interval predicate between podcast and video transcript highlighting while preserving the podcast's inactive-player guard. Added focused unit tests; Android execution remains CI-gated.
- **[Phase 2 CI full-PR changed-path routing](changes/2026-12-02-phase2-ci-full-pr-diff-routing.md)**: routes tests from the event-time PR base through the checked-out merge head, and runs `:ui-media:testDebugUnitTest` when media sources change. Regression assertions added; execution is CI-gated.

1 Dec 2026:
- [CI changed-path routing](changes/2026-12-01-ci-changed-path-routing.md) — workflow-only edits no longer force all-module Android tests; Gradle/build-logic changes retain the broad gate, with regression coverage for both routes.
- [UI module split and CI compile recovery](changes/2026-12-01-ui-module-ci-recovery.md) — separates shared, media, and visual-learning UI compile units; local shared/visual compiles pass, while media and app integration remain CI-gated after a 5 GB local K2 heap limit.
- [Podcast player composition split](changes/2026-12-01-podcast-player-composition-split.md) — extracts transcript-follow, cue-row, quiz-question, and self-check rendering from the large player composable; local media compilation still exceeds this workstation's effective heap, so CI verification is pending.
- [:domain-engine module (stage 4b)](changes/2026-12-01-domain-engine-module.md) — the 97-file domain engine plus support types moved out of :app behind new CurriculumGateway/GeminiCoachingPort interfaces; shrinks the app's K2 FIR compile heap for good.
- [Phase 2 unused-import cleanup (1 Dec 2026)](changes/2026-12-01-phase2-unused-import-cleanup.md) — first low-risk cleanup slice; nine files, 35 unused imports removed; validation not run.
- **[Phase 2 Explore cleanup reconciled with main](changes/2026-12-01-phase2-explore-cleanup-reconciliation.md)**: removes an unreachable filter row and unused state/import, extracts the existing relevance score into a testable helper, and preserves the relocated ResourceFilters model pending section 12.2 reconciliation. Source checks and scoring simulation only; Kotlin tests/build/lint were not run.
- **[Phase 2 reading-time consolidation](changes/2026-12-01-phase2-reading-time-consolidation.md)**: moves the identical 200-words/minute estimate out of Explore and ArticleReader into one internal helper, with boundary tests for minimum and rounding. Source assertions passed; Kotlin tests/build/lint were not run.
- [Authentic-content-first curriculum](changes/2026-12-01-authentic-content-first-curriculum.md) — all 46 units mapped to verified authentic German primary sources (+ fallback each); anchors lead the unit reading beat and the Lesesaal over the explicitly labeled KI-Lerntexte; source vocabulary taps into the SRS flow. Uncompiled at push; CI-gated.
- [renderVisualLessonBeat stage split](changes/2026-12-01-visual-session-beat-stage-split.md) — the pilot stage bodies and reading-passage body of the session composable extracted into nested composables (behavior-preserving) so the Kotlin FIR data-flow analysis fits the 7 GB CI runners; heap back to 6g, swapfile kept as safety net. Uncompiled at push; CI-gated.

30 Nov 2026:
- [Sonare experience completion pass](changes/2026-11-30-sonare-experience-completion-pass.md) — aligned the dark brand palette and launcher mark, removed decorative CTA effects and the fake Studio waveform, redesigned placement / exam entry / Premium, and added a one-screen first-run welcome; build and device QA remain open.
- [Four-destination shell: Studio and Bibliothek](changes/2026-11-30-four-destination-studio-bibliothek.md) — dock reduced to Heute / Entdecken / Studio / Bibliothek; Coach and Profil move to the Heute masthead; new Studio (four skill rooms, distinct compositions) and Bibliothek (saved words with their sentence, saved sources, Lesesaal).
- [Rights-protected sources keep an in-app route](changes/2026-11-30-prefer-original-in-app-route.md) — `preferOriginal` article-like sources no longer land in the native reader, which refuses them by contract; they open the in-app study card (curated description, word taps, "Original öffnen (extern)"), and the card label reads "Lernkarte". Pinned by a Kotlin routing test and by `check_prefer_original_route` in `scripts/repo_consistency_check.py`; the Kotlin test was not executed here (the Android unit-test compile did not finish within ten minutes on this workspace).
- [AI quiz validation and CI evidence](changes/2026-11-30-ai-quiz-validation-and-ci-evidence.md) — AI quiz validation uses one named option count shared by the validator and the persisted entity (an earlier "at least two" relaxation was reverted because the gate and the four-column entity require exactly four); PCM sample width, transcript hour parsing and per-tier discrimination bounds are derived from their inputs; `ai-repair` and `device-smoke` no longer hide a failed log capture or a failing smoke test; full compile and tests did not run on the 8 GB workspace.
- [Bug-scan hardening: P1 timeouts, screens, components, data, workflows](changes/2026-11-30-bug-scan-p1-p2-hardening.md) — 42-finding scan: three outer `withTimeout` wrappers that discarded the provider's own error budget removed; report/chip/dialog busy and touch targets; composition-time repository reads hoisted; midnight rollover, zero-goal NaN and `floorMod` index guards; transactional backup restore; reminder plural; workflow variable and release-bundle fixes; per-item verification state recorded.

26 Nov 2026:
- [Media & immersion](changes/2026-11-26-media-immersion.md) — tagesschau/Deutschlandfunk feeds for Explore + daily session, immersive reader, sentence translation + TTS, transcript auto-follow (commits `67f1091`…`bba2bca`).
- [Expansion exp01–05](changes/2026-11-26-expansion-exp01-05.md), [exp06–09](changes/2026-11-26-expansion-exp06-09.md), [exp10](changes/2026-11-26-expansion-exp10.md) — the 10 expansion units: content, roadmap images, listening.
- [Redesign part1 (heute)](changes/2026-11-26-redesign-part1-heute.md) — Heute masthead: daily-goal ring, visible session path with per-unit nodes.
- [Redesign part11](changes/2026-11-26-redesign-part11.md) — honesty and hierarchy pass, per-pillar estimate gating.
- [Redesign part12–14](changes/2026-11-26-redesign-part12-14.md) — fixture and copy truthfulness.
- [Collocation review](changes/2026-11-26-collocation-review.md) — bank 500 → 750 entries across 10 domains.
- [Fortschritt estimate labels](changes/2026-11-26-fortschritt-estimate-labels.md) — honest trend/noise labelling in the progress report.

25 Nov 2026: [wiring audit](changes/2026-11-25-wiring-unreachable-features.md) (KI-Training screen, recording-error banner, LearningInsightEngine into Fortschritt, declared interests in daily sessions; 609 tests green at the time), [coach feedback drives plan](changes/2026-11-25-coach-feedback-drives-plan.md), [goal knob & interest image cards](changes/2026-11-25-goal-knob-interest-image-cards.md), [media metadata & debrief linkage](changes/2026-11-25-media-metadata-and-debrief-linkage.md), [session id & media curation](changes/2026-11-25-session-id-and-media-curation.md), [video transcript pipeline](changes/2026-11-25-video-transcript-pipeline.md).

24 Nov 2026: [feature review](changes/2026-11-24-feature-review.md) (20-feature status inventory and the owner's accepted work order, with guardrails), [integration & controllers](changes/2026-11-24-integration-and-controllers.md) (controller split, writing-loop wiring, grammar-module reachability, media honesty, TTS fallback; 500 tests green), [source genre visuals](changes/2026-11-24-source-genre-visuals.md), [source loading](changes/2026-11-24-source-loading.md).

23 Nov 2026: [instinct](changes/2026-11-23-instinct.md).

## Maintenance

Keep guides aligned with the implementation and label unverified behavior as unverified. When a change crosses a product area, update the relevant guide and this index. Dated audits and change files are snapshots — fix their claims only by adding a dated correction, never by silently rewriting history. The content audit is an evidence-based snapshot and should be revisited when curriculum assets, loaders, or rendered learning flows change.
