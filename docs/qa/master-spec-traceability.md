# Master-spec traceability (reconciled 26 Nov 2026; updated 28 Nov 2026)

Requirement-level mapping of `docs/MASTER-SPEC.md` against the current code and its
verification state. This is a bounded reconciliation, not a fresh end-to-end audit.
Rows retain their evidence dates; unmentioned rows are not newly verified.

> **Dated correction (28 Nov 2026, grammar coverage):** the "Topic coverage (16
> listed)" row below is now backed by `GrammarTopicCoverageTest`, which checks all
> sixteen §18.1 topics against curriculum-map ids, unit grammar texts and visual
> module titles. It proves representation, not pedagogical sufficiency.

> **Dated correction (28 Nov 2026):** the "Validation of AI outputs" row below
> (PARTIAL / systematic validation NOT ASSESSED) is superseded for schema/language
> validity by `AiOutputGuard` (`domain/engine/AiOutputGuard.kt`): all
> `GeminiC1Service` JSON generation and `WritingFeedbackEngine.parse` now
> sanitize fences/prose, reject placeholders, require German markers, and retry
> once before failing. Verified by `AiOutputGuardTest` and
> `WritingFeedbackEngineTest`. This does **not** validate factual correctness,
> pedagogical quality, or remote-model behaviour.

> **Dated correction (28 Nov 2026, test figures):** the "Last status" baseline below
> (929 tests, 0 failures @ `291f323`) is frozen at 27 Nov 2026 evening. On `main` @
> `2f05ad5` (28 Nov) the suite was uncompilable until the `ConnectivityMonitorTest`
> fix, then ran 926 completed, 5 failed, 1 skipped. A separate 27 Nov snapshot in
> `RELEASE_NOTES.md` (eighth batch) records 170 suites, 1009 tests, 83 skipped, 0
> failures. No full-suite run on `3ce0aa4` or later is recorded yet. Current `main`
> is `2da12646` (28 Nov 2026, `3ce0aa4` plus the 1.2.6 version bump and doc
> corrections, no code changes since `3ce0aa4`).

> **Dated correction (28 Nov 2026, computed contrast check):** the Visual/UX
> mission paragraph below lists "a computed contrast check" as remaining GAP.
> `ThemeContrastTest` (27 Nov 2026 evening) does exist and computes WCAG 2.1
> ratios for the Focus Stage token set, failing the build below AA — so the
> computed check is no longer GAP as a whole. What remains GAP is a computed
> contrast pass on the photo-hero/scrim composites, which that test does not
> cover. See `docs/qa/theme-accessibility-audit.md` (corrected 28 Nov 2026).

> **Dated correction (28 Nov 2026, Phase 2–5 reassessment):** the "Skills dashboard (10 dimensions)" row (§24) is now IMPLEMENTED: the Coach Lernprofil renders all ten `C1SkillDomain` dimensions with evidence, confidence and training lines, pinned by `LernprofilEvidenceTest` (6 tests, incl. the ten-dimension check) and `SessionPriorityPlannerTest` (13 tests); Fortschritt adds weekly per-skill bars and `CurriculumCoverageMeter`. Device presentation remains unverified.
>
> **Dated correction (28 Nov 2026, AI evaluation dataset):** the "AI evaluation dataset reviewed" row (§36) no longer reads 107/110 ai-reviewed with 3 contested: the 3 contested cases (writing-008, reading-004, reading-011) were resolved to PASS from their recorded AI review notes in `3ce0aa4`, and `docs/qa/ai-evaluation-cases.json` now records all 110/110 benchmark cases as `ai-reviewed`. Still no independent teacher sign-off and no blind live-model run; the row stays PARTIAL.
>
> **Dated correction (28 Nov 2026, Phase 2 close-out):** audit §4's "feature-review #7 collections MISSING" is superseded — `SavedVocabularyGrouping` groups the saved list by source, register and practice status (§48 Later 2, already IMPLEMENTED 25 Nov). The Fortschritt coverage visualisation audit §4 called missing exists as `CurriculumCoverageMeter` (`FortschrittScreen.kt:160`, "Lehrplan-Abdeckung"). The quiet `FocusCelebration` debrief base is wired (`CoachDebriefScreen.kt:86-95`, defined `FocusImmersion.kt:398-453`). The streak-milestone celebration variant is NOT done and needs an owner decision.

> **Dated correction (28 Nov 2026, typography + accent):** the §47.2–47.3 row below stays NOT ASSESSED — this records the de facto decision, it does not assess the row. What ships on `main` @ `d579e15f`: serif Spectral, sans Plus Jakarta Sans + Space Grotesk, mono JetBrains Mono (`ui/theme/Type.kt`), amber accent `#E8A33D` (`ui/theme/Color.kt`, `primaryAccent`); the spec names Literata/Manrope/Inter (MASTER-SPEC §27.5) and acid lime `#D5FF55` (§27.2, §47.2). The uploaded design reference's warm gold matches the app's amber, not the spec's lime. Audit §7 Q9 (keep the substitution or switch to the spec families) has no recorded owner answer and remains the owner's to ratify or change; no font or accent code was changed. There is no standalone §27 row in this file — the typography requirement is carried by the §47.2–47.3 row.

> **Dated correction (28 Nov 2026, master execution — visual learning + session integration):** a visual-learning library landed in `ui.components.visuallearning` (`3f4e0650` grammar: `SentenceDiagram`, `ClauseStructure`, `TransformationCompare`, `SentenceBuilder`, 12 tests; `023b18ba` vocabulary + reading: `SemanticMap`, `CollocationWeb`, `WordFormation`, `ArgumentMap`, `TextStructure`, 27 tests; `50effa6b` listening/writing/speaking: `ListeningSupportCard`, `WritingStructureCard`, `SpeakingScaffoldCard`, 21 tests) and the session generator now stamps an explicit `VisualSupportKind` onto beats and `VisualSessionBeat` renders it (`9e1eaeb9`, 4 generator tests). Before this, no visual beat was ever selected. The eight-track audit (28 Nov) finds all 8 tracks PARTIAL — none meets its spec outright; Discussion is thinnest (no own visual, progression, or feedback). Asset audit (28 Nov): 0 broken/missing assets; all 52 dynamic `artUri("unit_…")` names resolve; the 8 hero photos are reused across ≥4 contexts each (no second hero set); `hero_editorial_focus.png` is orphaned (0 references); bundled photography sources/licences are unverified except the 8 heroes' Pixabay-username strings (themselves unverified); `ImageCredit` is not used on session/scene/stage images or `DsHeroCard` art band. Design-system audit (28 Nov): dead `AppShapes` token removed (`5f6bd501`); Zinnober accent fails WCAG (see §28 row); 17 literal corner radii, 18 hard-coded colours, 9 ad-hoc font-size overrides remain unfixed. Counts after this pass: IMPLEMENTED 39 / PARTIAL 60 / NOT ASSESSED 2 / VERIFIED 19 (§14 vocab row corrected 14→11 fields). CI is the arbiter for the new Kotlin tests; no full-suite run on the new HEAD is recorded yet.

> **Dated correction (28 Nov 2026, completion run — content sources, Discussion, Zinnober, accessibility, assets):** worker B wired the missing content sources (`960cffb5`): `SemanticMap` now reads WORD_FAMILY relations (vetted morpheme table) + REGISTER nodes from the 750-entry collocation bank, `CollocationWeb` reads bank collocations, `WordFormation` reads the vetted 154-split morpheme table; `ArgumentMap`/`TextStructure` now read the 47-entry `DiscourseMarkers` catalogue with runtime extraction on the passage text. The honest-empty-state caveat in the "28 Nov 2026 — Master execution" section below is superseded for those components only — SYNONYM/ANTONYM groups stay honestly empty (no repo source). Discussion (`960cffb5`, `a8f380f2`): own visual `DiscussionMapCard`, `DiscussionFeedbackEvaluator` (transparent detected-move score), `DiscussionProgress` + `discussionDone` flag, `DISCUSSION_MAP` stamp + render branch; the stamp stays dormant until a producer sets `discussionTopic` on a beat (none does today). Zinnober (`886659c3`): accent revised `#D64B45` → `#F0705F`, keeping the vermilion character; all four accents now pass AA as text and pill ink (Zinnober pill ink 6.74:1, accent-as-text 6.47:1 canvas / 5.79:1 card / 4.95:1 elevated, tinted DsPill 4.76:1), pinned by the new `ThemeContrastTest.everyAccentStylePassesAaAsTextAndPillInk()` test — the "needs a design decision" note in the §28 row below is closed by this fix. Accessibility (`a135d823`): story close button 36dp → 48dp, reduced-motion guards in `VoiceWaveformVisualizer`, structural contrast fix (bare text over stage art/dialogue now sits on opaque `elevatedSurface` pills / `canvasBg` panels; `DsGhostAction` gains an optional opaque background); 51 radii tokenised, colours tokenised where a token exists, 1 of 9 font-size overrides tokenised; `contentDescription` verdict: 0 genuine gaps — the 7 image nulls are decorative with dated comments, real alt text would need a content-model addition. Assets (`a135d823`, `c2851069`): `hero_editorial_focus.png` is no longer orphaned — wired into the empty-queue Heute cover in `TodayJourney.kt`; `ImageCredit` added to the `DsHeroCard` art band (new optional `topArtCredit`) and to `SceneStage` `chapter_stage*` plates ("Illustration: KI-generiert"); hero reuse recorded exactly (8 photos, ≥3 contexts each; no second hero set — needs owner-sourced, owner-licensed photos); bundled photography licences remain unverified (`LICENSE` points to `app/src/main/res/raw/CREDITS.md`, which does not exist). Device-pass plan: `docs/qa/device-pass-checklist.md` (new file, `1249ad76`, preparation only — the pass has not been run). Counts (recounted from the table cells at `c2851069` — see the note in the new section below; the 39 recorded at `d84940df` was off by one, no row changed status in between): IMPLEMENTED 38 / PARTIAL 60 / NOT ASSESSED 2 / VERIFIED 19. No status changes in this pass — every annotated row stays at its status; CI is the arbiter for the new Kotlin tests; no full-suite run on the new HEAD is recorded yet.

> **Dated correction (28 Nov 2026, complete-all-10 run — Discussion producer + Room v25, CREDITS, video N1, tokens, surprise upgrades):** Discussion producer landed (`90e6a314`): `DiscussionBeatProducer` rotates deterministically over the curated `DiscussionEngine` topics and `StintSequenceOptimizer.buildOptimalStint` offers the beat as an ordinary EVPM candidate, so the `DISCUSSION_MAP` stamp (`a8f380f2`) now fires instead of staying dormant; `DiagnosticController` threads stored completed-topic ids (`674153fe`) so skip-completed is live; durable progression via Room v25 (`discussion_turns`, migration 24→25, DAO + persistence mapping) and `SpeakHomeScreen`'s DiscussionCard now loads/saves turns (`674153fe`). CREDITS (`47bc4ecc`, `00d64058`): `CREDITS.md` recreated from repo evidence only (all licences UNVERIFIED, none invented), then renamed to lowercase `credits.md` because AAPT2 rejects uppercase resource names; `LICENSE` now cites `credits.md` and corrects the whisper.cpp line (v1.5.4 is cloned at build time from github.com/ggerganov/whisper.cpp by `app/src/main/cpp/download_whisper.sh` — verified live — not vendored, so the old local-path citation was wrong). **Update 28 Nov 2026 (pre-device pass): the old uppercase `CREDITS.md` was deleted at `a1a4e36c` (user-approved) — the pending-deletion sentence above is superseded; lowercase `credits.md` is the live file and the AAPT2 build blocker is cleared.** In-app credits reader (`00d64058`): `LegalDocumentScreen` renders `credits.md` via `openRawResource(R.raw.credits)` with a plain-text Markdown-to-lines parser, reached from a new "Bildnachweise" entry in the Profile Rechtliches card. Video N1 (`1d676e71`): Failed → provider embed for approved publisher pages; per-source verdicts recorded in `docs/qa/video-sources-2026-11-28.md` (DW native plausible not proven, SWR/ARD/tagesschau/deutschlandfunk unverified, YouTube cannot go native, SRF/ARTE blocked). Tokens (`674153fe`, 52 files): 8 new `VibeVisualStyle` radius fields + `DsShape.pill` + 2 type tokens; 194 of 202 `RoundedCornerShape` literals tokenised (the full live count is 202, not the 67 in the last report) and 4 of 13 hard-coded font sizes; the rest are dated one-offs. Hero variety (`00d64058`): deterministic rotation over the 8 credited heroes at 6 sites (credit travels with the hero). New `scripts/repo_consistency_check.py` + 18 tests (all passing locally). Python suites re-run for real at `00d64058`: **68 pass + 1 infra error** (visual_regression 7/7 on Pillow 10.2.0 and 7/7 on 13.0.0, ci_diagnose 8/8, ai_repair 8/8, benchmark_compare 5/5, benchmark_normalize 6/6, AI-golden 13/13, editorial_check 3/4, repo_consistency_check 18/18; the 1 error is the known `c1_repo_bundle.json` infra error; shell retry PASS; fail-closed exit 1 re-confirmed). 25 new Kotlin tests in this run (producer 6, migration 3, credits reader 7, hero rotation 9) — unrun here, CI is the arbiter; no rendered screen inspected here; no device pass. Counts (Status-column prefix-match recount at `00d64058`): IMPLEMENTED 39 / PARTIAL 59 / NOT ASSESSED 2 / VERIFIED 19 (119 rows); the recount at `c2851069` gave 38/60/2/19 (119 rows) — no status cell changed between the two heads (no push in this run edited the traceability table), so the one-row difference is a counting-method artifact, not a status change. No status changes in this pass.
>
> **Dated correction (28 Nov 2026, worker B — the two NOT ASSESSED rows):** both NOT ASSESSED rows are now assessed from live code at HEAD `a1a4e36c` (base blob `79e0092a7a4a7f2aa5836fa1d88e04affa411ddb`) and move to PARTIAL — **no row is NOT ASSESSED any more**. (1) §25/26 Ä logo rules: the launcher icon implements §26.2 (one shared letter layer, theme-accent umlaut dots only, per-theme activity-alias switching, splash use) — see the row; gaps are the lime-default-dots vs amber-default-accent mismatch, themed icons off by default, no in-app Ä mark, and small-size legibility unverified. (2) §47.2–47.3: the identity half is assessed as a de facto system that deviates from the spec (Spectral/Plus Jakarta Sans/Space Grotesk/JetBrains Mono vs Literata/Manrope/Inter; amber `#E8A33D` vs lime `#D5FF55`; owner ratification in audit §7 Q9 still unanswered — the "stays NOT ASSESSED" sentence in the typography + accent correction above is superseded by this assessment); the §47.3 navigation behaviors (scroll retention, persistent nav, hidden in immersive) remain unevidenced and are named in the row. **Caveat:** a GitHub API 429 (rate limit) stopped live reads mid-pass, after the logo evidence was fetched but before the navigation component was read — the Type.kt/Color.kt facts are cited from the `d579e15f` dated correction, not re-read at this HEAD, and the §47.3 behaviors still need a live code read. No test, CI or device evidence is claimed; neither row is VERIFIED. Counts after this pass (119 rows): IMPLEMENTED 39 / PARTIAL 61 / NOT ASSESSED 0 / VERIFIED 19. Coordinator follow-up (same day, same HEAD, after the 429 cleared): the §47.3 navigation component was read live — `MainActivity.kt` (blob `3d545dd8`), `Color.kt` (`5fadc9d6`), `Type.kt` (`af9c5f2b`) re-read; the Type.kt/Color.kt facts are now confirmed at this HEAD and the §47.3 behaviors are evidenced in the row (see below); remaining unevidenced sub-items are hiding during full reading/recording/coaching detail, dock labels never disappearing, and per-tab scroll-position retention.
>
> **Dated correction (28 Nov 2026, pre-device pass — token one-offs, NOT ASSESSED rows, Discussion firing, competence coverage):** token one-offs (`68a7d9b3`): live recount proved the token run (`674153fe`) had already justified every one-off in code — no new token warranted; the 2 missing justification comments were added and the consolidated dated note landed in `docs/visuals/themes-and-visuals.md` (8 radii sites, 9 font sites). NOT ASSESSED rows (`703355c6`): both assessed from live code and moved to PARTIAL — counts now IMPLEMENTED 39 / PARTIAL 61 / NOT ASSESSED 0 / VERIFIED 19 (119 rows); the §47.3 navigation behaviors were evidenced by a coordinator re-read of `MainActivity.kt` (blob `3d545dd8`), `Color.kt` (`5fadc9d6`) and `Type.kt` (`af9c5f2b`) after the worker's 429 cleared (see the §47.2–47.3 row). Discussion firing (`1c913d41`): the producer offers the discussion beat in 100% of sessions by construction but is predicted to be selected ~0% in rich sessions as an ordinary EVPM candidate — a guaranteed Discussion slot now swaps it in (no EVPM weight changed); new `DiscussionProducerFiringTest` (7 tests, 216-session set) measures rates in CI; the rich-session effect is NOT verified by that test. Competence coverage (`2d44fcc9`): new `docs/qa/track-competence-coverage-2026-11-28.md` maps all 8 tracks × 10 skill dimensions (PRAGMATICS/TRANSFER/COLLOCATIONS have no STRONG track; RETENTION has no strong or moderate track). Python suites re-run for real at `2d44fcc9`: **68 pass + 1 infra error** (visual_regression 7/7 on Pillow 10.2.0 and 7/7 on Pillow 13.0.0 with `-W error::DeprecationWarning`, ci_diagnose 8/8, ai_repair 8/8, benchmark_compare 5/5, benchmark_normalize 6/6, AI-golden 13/13 on the live seed, editorial_check 3/4, repo_consistency_check 18/18; the 1 error is the known `c1_repo_bundle.json` infra error; shell retry PASS; fail-closed exit 1 and no-key golden exit 1 re-confirmed). 7 new Kotlin tests in this run (DiscussionProducerFiringTest) — unrun here, CI is the arbiter; no rendered screen inspected here; no device pass. No status changes in this pass except the two NOT ASSESSED → PARTIAL rows above.
>
> **Dated correction (28 Nov 2026, automated content checks — LanguageTool sweep, fixes, bank cross-checks):** first-ever LanguageTool sweep over the full fetchable corpus (23 asset files, 7,847 segments, 815,820 chars, 108,699 words; public API, de-DE, level picky; 62 calls, 0 HTTP 429): 3,864 matches — 510 real errors (508 with a certain correction, 2 without), 2,748 false positives, 606 style suggestions. Fixes landed (`dfb5f57f`, `8f0751c7`): 496 replacements in 17 asset files, applied JSON-aware per listed location only (never file-wide) — including the Argentina transcript's misspelled "Millet" (20 occurrences → Milei/Mileis), the 4 coordinator-adjudicated defects Worker B misclassified (Zynik→Zynismus, Schutzwecke→Schutzzwecke, Punktenswert→Punktewert, Portalsbetreiber→Portalbetreiber), ellipsis spacing per Duden (304 occurrences), and 2 cross-cue VTT fixes. Verification re-sweep at `8ea03ac3` (59 chunks, 0 HTTP 429): total matches 3,864→3,411, real errors 510→5 per classifier, of which 2 need an author decision (`vis_q_31`, `risksamen`), 2 are LanguageTool rule overgeneralisations (not defects), and 1 was fixed in `8f0751c7` — zero fixable real errors remain; every fixed defect's override now matches nothing. Also landed: LanguageTool transport fix in `scripts/editorial_check.py` (`db2237e6` — the JSON-body POST was rejected with HTTP 400 and silently swallowed into `[]`) + 2 regression tests; `WordFormationTable.kt` header correction (`8ea03ac3`, docs only — the "every split part is attested as a standalone word" claim was false: 122/333 parts unattested in bank expressions+examples, 37/333 anywhere in the corpus); vocabulary cross-check (Worker C): collocation bank structure PASS (750 entries, pillars 376/218/156), 4 exact duplicates + 37 duplicated expressions flagged (content decisions, not fixed), 72/750 examples unattested (Tier B2), word-formation table structure PASS (154/154 reassembly), discourse markers PASS (47, 0 zero-attestation); synonym/antonym bank verified structurally (30 entries, 13/17) with 0 LanguageTool matches on its examples — still AI-curated, NOT human-reviewed. Full 108-item editorial run still blocked: `c1_repo_bundle.json` is unobtainable in this workspace (see `docs/qa/automated-content-checks-2026-11-28.md` §1). Layer-1 re-run on the fixed passages: gate scores unchanged 16/16. Python suites re-run for real at `8f0751c7`: **73 pass + 2 infra errors** (visual_regression 7/7, ci_diagnose 8/8, AI-golden 13/13, ai_repair 8/8, benchmark_compare 5/5, benchmark_normalize 6/6, editorial_check 5/6, repo_consistency_check 18/18, device_pass 3/4; the 2 errors are the known bundle infra error and the missing Android SDK/`local.properties` in this workspace). Content score 9/15 (see the report §10 for the exact gap closed and what still caps it). No status changes in this pass — the "Linguistic validation of all content" row stays PARTIAL (teacher review of the 46 units still outstanding); counts unchanged: IMPLEMENTED 39 / PARTIAL 61 / NOT ASSESSED 0 / VERIFIED 19 (119 rows).
>
> **Dated correction (29 Nov 2026, FSRS vocabulary rollout + motion/skill-map verification):** FSRS scheduling for saved-vocabulary review landed behind a flag (this commit): new `domain/engine/VocabularySrsRollout.kt` (`FSRS_ROLLOUT_PERCENT = 0`, stable per-install cohort key, no mid-stream scheduler switches), `PersonalVocabularyRepository.review()` branches to `FsrsScheduler` when the cohort is enabled (result mapped onto the existing `SrsCardStateEntity` fields, no schema change; rows written before `lastReviewedAt` existed are treated as due on schedule), `MainViewModel` passes the cohort key, new `VocabularySrsRolloutTest` (9 tests: gate, bucket stability, first-review/lapse, legacy-row guard, bounds) + a short rollout-flag section in `README.md` (only addition to the live README — the uploaded README's other run/signing updates are not in the patch, so they were not carried over; the live README still shows v1.2.3 tag examples and v1.2.4/v1.2.5 release notes while the app is v1.2.6). FSRS is OFF (0%) pending device validation; do not raise the percent until the tests have run on a device. Known caveat, scope is saved-vocabulary review only: `DiagnosticController` reads the same card table and scores every card with the legacy retrievability curve (`computeCustomSrsRetrievability`, `computeCustomSrsUrgency`), so FSRS cards in the diagnostic path are scored slightly inconsistently until that path is scheduler-aware — `DiagnosticController` behavior unchanged in this push. Reduced motion verified from live code: `ui/theme/Motion.kt` reads both system animation scales, observes changes, and honors power-save mode (`rememberReducedMotion()` + `LocalReducedMotion`, used by `DsSkeleton`, `FocusStage`, `FocusImmersion`, `ImmersiveEffects`, `StartupSkeleton`); the "no app-specific reduced-motion option" in the §47.11–47.12 row is a preference question, not a missing mechanism (the app-level preference was removed by owner decision 26 Nov). Correction to the supplied finding: `RoadmapPathScreen` does NOT reuse that check — it has its own one-shot animator-scale-only `rememberEditorialMotionEnabled()` (no transition scale, no observer, no power-save). Skill map verified from live code: no shipped radar/constellation view of skill levels — `RoadmapPathScreen` (stage-and-node path, DONE/CURRENT/OPEN/LOCKED nodes) is the only shipped skill-progress view; the only "constellation" in code is `ErrorPatternEngine.constellationEdgesAreExplicitHypotheses()`, a hypothesis-label assertion, not a view. Precision: a `C1RadarChart` composable exists (`ui/components/VisualInfographics.kt`, draws `PillarDiagnosticSnapshot` pillars on a Canvas) but has zero call sites — dead code, no screen renders it. No status changes in this pass; counts as recorded 39/61/0/19 (119 rows). 9 new Kotlin tests unrun here, CI is the arbiter (CI minutes exhausted; no CI run); no device validation of the FSRS path.
> **Dated correction (29 Nov 2026, P6 — Sprechen as a conversation + exam/placement redesign + G15 fixture, commit "Sprechen as a conversation + exam/placement redesign + G15 fixture (29 Nov 2026)"):** No row in this file covers `ExamSimulationScreen.kt`, so the exam change is recorded here (status: no row to change). The `BEREITSCHAFTSZEUGNIS` gold-trimmed plate with the `displayMedium` total-% headline is deleted; the report now leads with `PRÜFUNGSBERICHT`, `Band X` as a Spectral `headlineMedium`, and the total as a quiet mono line (`Gesamt: X % · Orientierung, keine Note`, `exam_total_score` testTag kept) (`ExamSimulationScreen.kt:692-709`); section cards lead with the weakest dimension; the writing-task `%` headline is demoted to `Bewertung nach Rubrik` (:592) and per-task writing feedback renders as a `Schreiben nach Rubrik` block (:752) from the existing `answers.writingFeedback` dimensions. The four-concept split for Sprechen/Hören/Lesen is NOT done — `ExamReport` carries no per-concept data for those sections and none was invented; it needs engine data. All `testTag`s identical to base. NOT verified: no compile, no test run, no CI (minutes used up), no device/screenshot evidence. The companion changes in the same commit (SpeakHome, AiTraining, Placement, `DiscussionProducerFiringTest` G15 fixture) are recorded in the §16, §19/20, §22 and placement rows below.

> **Dated correction (29 Nov 2026, reflective + system screens redesign — "Reflective surfaces + system screens redesign (29 Nov 2026)"; bases re-verified live at HEAD `887a70a0`, entries re-applied after a concurrent clobber at HEAD `373cb4f5`, all 9 base blobs byte-identical to the staging bases at `a61460ff`):** CoachHubScreen: RÜCKBLICK is now an editorial summary (improvement sentences in words + one debrief example + "Debrief öffnen" ghost action; `CoachHubScreen.kt:118-135`); the KI-Training promo card and content-library count card are deleted (the count answers none of the three questions); `contentLibrarySummary` stays in the signature, unrendered, for call-site stability. CoachDebriefScreen: six FeedbackRows replaced by "VIER LESARTEN DEINER SESSION" (`:108-129`) — four numbered readings fed from `CoachFeedback` (correction → grammatically correct, pattern → naturalness, weakness → precision, retention → C1 alternative); the plan is now "DEINE NÄCHSTEN DREI SCHRITTE" (`:142-145`, `plan.take(3)`); per-skill % bars and the decorative progress ring are deleted. FortschrittScreen: header `auroraWash` and the `MiniRing` composable deleted; the level leads in words, per-skill bars + `CurriculumCoverageMeter` (`:149`) kept as instruments. ProfileScreen: "Meine Bibliothek" 2×2 photo-tile grid replaced by four quiet `DsGhostAction` rows (`:213-222`); `ProgressionCard` names a "Nächster Fokus" (`:1250`) from the lowest-level skill in the report window. PaywallScreen: crest, `auroraWash`/`edgeVignette`/`shimmerSheen` deleted; plain editorial subscription page (`:63-69`); offers, pricing (from Play, never hardcoded), restore and dismiss unchanged — no traceability row covers the paywall, so this note is its record. LegalDocumentScreen: typography/density only — `SpectralReadingFamily`, body line height 26.sp, paragraph spacing 12.dp → 16.dp; **no legal wording changed** (string-literal sets byte-identical to base; G7 wording gap untouched). StoryPlayerScreen/StorySceneView: G9 re-verified live — dialogue sits on a fully opaque `canvasBg` panel with the scrim rising to 0.92 alpha, speaker chip on opaque `cardSurface` (recorded ratios: textPrimary 16.40:1, karaoke accent 8.77:1, hint 7.24:1); close-button `cardSurface` 0.85 → 0.92 alpha (`StoryPlayerScreen.kt:177-179`); branch scenes are now a fork ("Die Geschichte gabelt sich.", `StorySceneView.kt:538`), testTags preserved; `auroraWash`/`particleDrift` decoration deleted. SuccessReward: burst + snap animations gated on `LocalReducedMotion`, read once per function (`:47`, `:94`); KDoc "lime" → "amber". **NOT verified:** no compile (no JDK/SDK here), no test run, no CI (minutes used up), no device, no screenshots. **Known gaps needing engine work (not this push):** per-item dated plan items — `CoachPlanItem` carries only `kind`/`headlineDe`/`detailDe`, no date field; the four-concept split is fed by proxy `CoachFeedback` elements (no per-concept grammar/naturalness/precision/C1-alternative fields); `feedback.action`, `durationMinutes`, `skillScores` are now unrendered in the debrief; story verdict-chip contrast is unmeasured. No status changes in this pass; no teacher-review rows touched.
**Last status (27 Nov 2026, evening):** latest recorded baseline `:app:testDebugUnitTest` =
159 classes, 929 tests, 0 failures, 0 errors, 79 skipped (27 Nov 2026, `main` @ `291f323`,
`--rerun-tasks`). The §47.7 section at the bottom describes the Coach-hub batch, which is now
committed; the premium visual/UX mission that followed it (`a60263c`, `3f8ba4b`, `291f323`) has
its per-item status in
[product-visual-ux-audit](audits/product-visual-ux-audit.md#implementation-status--27-nov-2026-evening).
Numbers quoted in older entries (912, 915 tests) reflect their own trees, not this head. Older rows below were verified against earlier commits and
are historical evidence for those exact states. Statuses:

- **VERIFIED** — implemented and proven by a named check (CI suite, emulator run, inspected artifact).
- **IMPLEMENTED** — exists in code; proof pending or partial.
- **PARTIAL** — exists in part; the note names the gap.
- **GAP** — missing.
- **NOT ASSESSED** — not yet audited; no claim either way.
- **DESCOPED** — requirement removed by owner decision.

"Automated checks" in the historical entries below refer to the named GitHub Actions runs and
commits at the time; `review/funino-remediation` / `1568cdf` is not a claim about current HEAD.

**Visual/UX mission (27 Nov 2026, evening, `a60263c`, `3f8ba4b`, `291f323`):** the hub-level
visual requirements that were PARTIAL/GAP in the audit now have code and renders — Heute cover
start action, Üben review opener, Entdecken typographic fallback, `DsStateView` on Coach /
Explore / reader / player, `DsIconAction` 48 dp on icon-only controls, German skip label. Rows in
this file that talk about "photo heroes only on the roadmap" or "the start button below the
fold" describe the pre-mission state; the per-item status is in
[product-visual-ux-audit](audits/product-visual-ux-audit.md#implementation-status--27-nov-2026-evening).
Native video theatre, one credit component, a second hero set and a computed contrast check
remain GAP.
Emulator evidence is not physical-device verification.

## 28 Nov 2026 — Master execution: visual-learning library + session integration

Evidence: staged files reviewed by the master coordinator (brace/paren balance 0
imbalance across all 7 new main files; no duplicate top-level declarations; session
diffs verified against live base blobs at `af0ecd5a` — `DiagnosticStateModels`
`dfbfa4be`, `StintSequenceOptimizer` `e5b4816f`, `VisualSessionBeat` `89591e14`),
then pushed one logical change at a time and verified by read-back. Python suites
re-run locally 28 Nov (see verification report in the workspace). Kotlin tests are
new and unrun here — CI is the arbiter; no JDK/SDK exists in this workspace and no
rendered screen was inspected here.

- **Visual-learning library** (`ui.components.visuallearning`, all data-driven, no
  hard-coded lesson content): grammar (`GrammarDiagrams.kt`, `SentenceBuilder.kt`),
  vocabulary + reading (`VocabularyMaps.kt`, `ReadingStructure.kt`),
  listening/writing/speaking (`ListeningSupport.kt`, `WritingStructure.kt`,
  `SpeakingScaffold.kt`). 60 new tests (12 + 27 + 21). No infinite animations in
  the new components (deliberate, to avoid the `AppNotIdleException` full-suite
  issue). `SentenceBuilder` also exists in `com.example.ui.components` (different
  package) — never import both unqualified in one file.
- **Session integration** (`9e1eaeb9`): `VisualSupportKind` enum + `visualSupport`
  field on `DailySessionBeat`; `StintSequenceOptimizer.visualSupportFor()` stamps
  GRAMMAR_DIAGRAM / SEMANTIC_MAP / ARGUMENT_MAP / LISTENING_FOCUS /
  SPEAKING_SCAFFOLD (or honest `null`) from each beat's payload onto
  `orderedBeats` and `availableBeats`; no weights, EVPM or ordering changed.
  `VisualSessionBeat` renders LISTENING_FOCUS / ARGUMENT_MAP / SPEAKING_SCAFFOLD
  cards; GRAMMAR_DIAGRAM / SEMANTIC_MAP render via the existing deck /
  `VisualMemoryCard`. 4 `VisualBeatSelectionTest` generator tests.
- **Wiring gap (honest):** SemanticMap needs a relation source, WordFormation a
  morpheme source, ArgumentMap/TextStructure an argument/discourse-marker source —
  none exists yet, so those components render honest empty states until curated
  sources are built. Do not mark those tracks' visual learning complete on the
  strength of the components alone.
  **28 Nov 2026 completion run:** superseded for SemanticMap (relation source:
  `VocabularySources`, bank-derived), WordFormation (morpheme source:
  `WordFormationTable`, 154 vetted splits), ArgumentMap/TextStructure (argument
  source: `DiscourseMarkers`, 47-entry catalogue) — all in `960cffb5`, wired into
  the deck/reading beat in `a135d823`. SYNONYM/ANTONYM remain source-less by design.
- **Design-system cleanup** (`5f6bd501`): dead `AppShapes` token removed (repo-wide
  search: exactly 1 reference, its own definition; live shapes are
  `VibeVisualStyle` 8/12/16/22dp).
- **Test fix** (`07dc3c99`): `test_editorial_check.py` seeds FREQ with
  `{"ranks": {}}` instead of `{}` (was `KeyError: 'ranks'`); verified locally
  3/4 pass, remaining error is infra (`c1_repo_bundle.json` unobtainable here).
- **Eight-track audit (28 Nov, detail in workspace `master-exec/session/eight-track-audit.md`):** all 8 tracks (Reading, Vocabulary, Listening, Speaking,
  Writing, Grammar, Discussion, Situational Simulation — MASTER-SPEC §13–20)
  PARTIAL. Strongest: Grammar and Listening; thinnest: Discussion.
- **Design-standard work (same day, separate agent):** contrast scrims
  (`22b1e3c4`), video overlay (`4a6da119`), audio square artwork + Explore/Save
  Moment + pre-rendered waveform (`6d5ccb65`), article section headings
  (`d579e15f`), typography/accent record + post-fix contrast ratios (`af0ecd5a`,
  all 26 recomputed rows pass for the default style, worst DomainHeroBand
  4.51:1 vs 3:1). Zinnober is the exception — see §28 row.



## 28 Nov 2026 — Complete-all-10 run: Discussion producer, CREDITS, video N1, tokens, surprise upgrades

Evidence: staged files reviewed by the run coordinator (base blob SHAs re-verified live before each push; diffs reviewed; brace/paren balance checked with a comment/string-aware scanner; token cross-references verified to resolve; merged files verified by two-way diffs), then pushed one logical change at a time and verified by read-back (byte-identical). Python suites re-run locally at `00d64058` (68 pass + 1 infra error; see the dated-correction blockquote above). Kotlin tests are new and unrun here — CI is the arbiter; no JDK/SDK exists in this workspace and no rendered screen was inspected here. No device pass has happened; `docs/qa/device-pass-checklist.md` is the prepared plan.

- **Discussion producer + durable progression** (`90e6a314`, `674153fe`): `DiscussionBeatProducer.kt` (deterministic rotation over curated topics, skip-completed, wrap), wired into `StintSequenceOptimizer.buildOptimalStint` as an ordinary EVPM candidate (no guaranteed slot, no planner weight); `DiagnosticController` threads `completedDiscussionTopicIds` from stored turns (runCatching fallback to empty); Room v25 `DiscussionTurnEntity` (`discussion_turns`, composite PK topicId+turnIndex) + `MIGRATION_24_25` + DAO methods + `DiscussionProgressPersistence` mapping (completion re-derived, never stored); `SpeakHomeScreen` DiscussionCard loads/saves via the DAO (early turns re-applied, load gate prevents clobbering). Tests: `DiscussionBeatProducerTest` (6, incl. end-to-end stamp-fires) + `AppDatabaseMigration24To25Test` (3, Robolectric) + `@Ignore`d instrumented chain test. What stays open: competence coverage and learner-outcome validation; `recordedAt` is save time, not turn time.
- **CREDITS + LICENSE** (`47bc4ecc`, `00d64058`): `CREDITS.md` recreated from repo evidence only (8 heroes with file/blob/credit verbatim, topic_*/drawable photos, drawn/AI illustrations, 6 font files with blob SHAs; every licence UNVERIFIED, no URLs invented), then renamed to lowercase `credits.md` — AAPT2 rejects uppercase resource names, so the uppercase file could never produce `R.raw.credits`. `LICENSE` now cites `credits.md` and corrects the whisper.cpp line (build-time clone, verified in `download_whisper.sh`). **Not landed: deleting the old uppercase `CREDITS.md` — its approval timed out on 28 Nov 2026 and nothing was deleted; the file still exists at HEAD `00d64058` and the build cannot succeed while it remains. The delete needs a fresh approval; do not retry blindly.**
- **In-app credits reader + hero variety** (`00d64058`): `LegalDocumentScreen` renders `credits.md` (plain-text Markdown-to-lines parser; no Markdown renderer exists in the app); Profile "Bildnachweise" entry via the existing legal route. `variedHero`/`variedDomainHero`/`variedPillarHero` rotate deterministically (`String.hashCode`) over the 8 credited heroes at 6 sites (ReadingLibrary cards + detail, Explore featured/poster/cards, Heute cover); explicit-hero and keyword-mapped contexts unchanged; the rotated photo no longer encodes the domain (stated trade-off), attribution travels with the hero. Tests: `CreditsReaderTest` (7) + `DomainHeroRotationTest` (9).
- **Video N1 + verdicts** (`1d676e71`): Failed → provider embed for approved publisher pages; dead standalone `PUBLISHER_EMBED` branch removed; verdicts in `docs/qa/video-sources-2026-11-28.md`. Publisher page fetches failed in this environment (`destination_unavailable` ×4), so DW/SWR/ARD/tagesschau/deutschlandfunk verdicts rest on search-index evidence + code, not fetched pages; live page/device re-check still needed per source.
- **Token system** (`674153fe`, 52 files): 8 new radius fields, `DsShape.pill` (unifies 99/999dp + percent-50, 52 sites), 2 type tokens; 194/202 radii literals + 4/13 font sizes tokenised; leftovers are dated one-offs (1/4/5/9/26dp radii, 9 font sizes, draw-scope geometry, parameter defaults). Live count correction: 202 radii literals, not 67; 13 font literals, not 8.
- **Repo-consistency check** (`00d64058`): `scripts/repo_consistency_check.py` + 18 tests (all passing locally) — LICENSE citations, raw-file references, drawable references, resource-name validity; warnings only, exit 0. Its local run at HEAD state surfaced the 4 warnings that drove this run's LICENSE/credits fixes (missing `whisper.cpp` + `cpp/LICENSE` citations, unreferenced + invalid-name `CREDITS.md`).
- **SYNONYM/ANTONYM:** fresh repo-wide re-search confirms no source exists (see the dated note in `VocabularySources.kt`); groups stay honestly empty. No second hero set exists in the repo (only the 8 credited heroes; other photos are uncredited), so reuse can only be reduced by rotation, not by substitution.
- **What did NOT land:** R8 gate (still blocks every release; no fix guessed, benchmark task not removed); Phase 5 workflow files (still staged unpushed — GitHub App 403, user chose to leave them for now); the `CREDITS.md` deletion (approval timed out — see above); teacher review (left alone per the user's instruction of 28 Nov 2026 16:58 CET); device pass (not run); CI green (unconfirmed — no workflow-run tool here, private-repo web fetch 404s).
- **Eight-track status after this run:** all 8 tracks PARTIAL (unchanged in status). Discussion is no longer dormant (producer fires the stamp, progression is durable) but competence coverage and learner-outcome validation remain open; Grammar and Listening remain the strongest.

## 28 Nov 2026 — Worker B: the two NOT ASSESSED rows (§25/26 logo, §47.2–47.3)

Evidence: live reads at HEAD `a1a4e36c` (base blob `79e0092a7a4a7f2aa5836fa1d88e04affa411ddb`); MASTER-SPEC §25/26 and §47.2–47.3 re-read from `docs/MASTER-SPEC.md` (blob `8195241ae04405166548fa08757909cdbf4b1bca`) at the same HEAD. No code changed, no tests run, no CI or device evidence claimed. A GitHub API 429 stopped live reads mid-pass: the logo evidence below was fetched in full; the navigation component was not read, and the Type.kt/Color.kt facts are cited from the `d579e15f` dated correction rather than re-read at this HEAD.

- **§25/26 Ä logo rules → PARTIAL** (was NOT ASSESSED): `ic_launcher_foreground.xml` (SHA `df549725`) layers one shared `ic_launcher_mark_letter` under themed `ic_launcher_mark_dots_*`; the three themed foregrounds reuse the same letter and swap only the dots; default dots are two #D5FF55 circles (`ic_launcher_mark_dots_default.xml`, SHA `02ae3455`); per-theme icons switch via manifest activity-aliases + `ThemeAppIcon.kt` (`setComponentEnabledSetting`, `DONT_KILL_APP`), off by default in `MainViewModel`; splash uses `@mipmap/ic_launcher` (`values-v31/themes.xml`). Gaps: default lime dots vs amber in-app default accent; themed icons opt-in; no in-app Ä mark (repo `ic_launcher` search: 19 hits, all res/mipmap, res/drawable, manifest, render test; no `AppLogo`/`BrandMark`); small-size legibility unverified. `LauncherIconRenderTest.renderAllLauncherIcons()` is gated on `BEAT_SCREENSHOTS` and unrun here.
- **§47.2–47.3 Editorial Intelligence identity + navigation → PARTIAL** (was NOT ASSESSED): identity assessed as a coherent de facto system that deviates from the spec (fonts and amber accent vs Literata/Manrope/Inter and lime `#D5FF55`); owner ratification (audit §7 Q9) still unanswered. Five destinations exist per the §47.1 row. The §47.3 behaviors (scroll retention, persistent nav, hidden in immersive, single component, selected-state rules) have no code evidence in this pass and remain the named gap inside this PARTIAL row.
- **Coordinator follow-up — §47.3 navigation behaviors evidenced (same HEAD `a1a4e36c`, after the 429 cleared):** `MainActivity.kt` (blob `3d545dd8`): one component — `FloatingDockNavigationBar` (defined in `UiPolishPrimitives.kt`) for the dock, `NavigationRail` reusing the same `topDestinations` on wide screens; persistent whenever `!isFocusedSubScreen`; hidden when `isFocusedSubScreen` (route starts with `session` or is `ROUTE_PROFILE`); per-tab state retention via `navigateTop` (`popUpTo(ROUTE_HUB) { saveState = true }`, `launchSingleTop`, `restoreState = true`); selected-state rules via per-destination `selectedIcon`/`unselectedIcon` and accent `selectedFg` vs `textSecondary` unselected (rail) plus the dock's spring-animated active pill. `Color.kt` (blob `5fadc9d6`): `primaryAccent = 0xFFE8A33D` confirmed; `Type.kt` (blob `af9c5f2b`): Spectral editorial serif confirmed (owner picked it 22 Nov over Playfair/Lora). Remaining unevidenced: whether the dock hides during full reading / recording / coaching detail (the article reader is an ExploreScreen sub-state, not a route, so the dock likely stays visible — not verified), dock labels never disappearing, and per-tab scroll-position retention specifically. Row stays PARTIAL.
- **Counts after this pass (119 rows):** IMPLEMENTED 39 / PARTIAL 61 / NOT ASSESSED 0 / VERIFIED 19. Nothing else in the file changed status.

## 28 Nov 2026 — Pre-device-pass code work (token one-offs, NOT ASSESSED rows, Discussion firing, competence coverage)

Evidence: four parallel workers staged diffs under `files/pre-device/staging/worker-a|b|c|d/`; the coordinator verified every live base blob before pushing, re-read the §47.3 navigation component and the Type.kt/Color.kt identity facts live at HEAD `a1a4e36c` after the worker-B 429 cleared, and pushed one logical change at a time with read-back (byte-identical). Python suites re-run for real at `2d44fcc9` (68 pass + 1 infra error; see the dated-correction blockquote above). 7 new Kotlin tests (`DiscussionProducerFiringTest`) — unrun here, CI is the arbiter; no JDK/SDK in this workspace, no rendered screen inspected here, no device pass. Teacher review untouched; no workflow files touched; no R8 fix guessed.

- **Token one-offs** (`68a7d9b3`): live recount (52 files) proved every remaining one-off was already justified in code with a dated comment — no new token was warranted (each is a single use, a component's own default, or derived from its own geometry). The 2 missing justification comments were added (`StartupSkeleton` 20/16dp, `PodcastTranscriptPlayer` 22dp) and the consolidated dated note landed in `docs/visuals/themes-and-visuals.md` (8 radii sites, 9 font sites, rule for future literals). Comment-only Kotlin edits.
- **NOT ASSESSED rows** (`703355c6`): §25/26 Ä logo rules → PARTIAL (launcher icon implements §26.2; gaps: lime-default-dots vs amber default accent, themed icons off by default, no in-app Ä mark, small-size legibility unverified). §47.2–47.3 → PARTIAL (identity assessed as a de facto system deviating from spec, owner ratification Q9 unanswered; navigation behaviors now evidenced in code — one `FloatingDockNavigationBar` component, persistent when not focused, hidden on session/profile routes, per-tab save/restore, selected-state rules; remaining unevidenced: hiding during full reading/recording/coaching detail, dock labels, per-tab scroll-position retention). **No row is NOT ASSESSED any more** (0 of 119).
- **Discussion firing** (`1c913d41`): `DiscussionProducerFiringTest` (7 tests, 216-session set) + guaranteed Discussion slot in `StintSequenceOptimizer` (mirrors the Discover swap-in; no EVPM weight changed). Honest gap: the rich-session effect is NOT verified by the new test — rich-fixture extension is the follow-up. This addresses competence-doc gap G10 (no guaranteed slot) as implemented-but-unmeasured.
- **Competence coverage** (`2d44fcc9`): new `docs/qa/track-competence-coverage-2026-11-28.md` (204 lines, 10 gaps G1–G10). Counts after this pass: IMPLEMENTED 39 / PARTIAL 61 / NOT ASSESSED 0 / VERIFIED 19.

## 28 Nov 2026 — Completion run: content sources, Discussion, Zinnober, accessibility, assets

Evidence: staged files reviewed by the completion-run coordinator (brace/paren balance 0 across the merged files; diff changed-line counts matched the worker manifests; live base blobs re-verified before each push), then pushed one logical change at a time and verified by read-back (byte-identical). Python suites re-run locally 28 Nov at `1249ad76` (50 pass + 1 infra error; see the verification paragraph in the dated-correction blockquote above — re-anchored from `d84940df`, scripts unchanged by the completion run). Kotlin tests are new and unrun here — CI is the arbiter; no JDK/SDK exists in this workspace and no rendered screen was inspected here. No device pass has happened; `docs/qa/device-pass-checklist.md` (new file, `1249ad76`) is the prepared plan, ready to run when the user provides the phone.

- **Visual-learning content sources** (`960cffb5`): `VocabularySources.kt` (providers from the verified 750-entry collocation bank: `collocationWebFor`, `semanticMapFor` WORD_FAMILY + REGISTER, `wordFormationFor`), `WordFormationTable.kt` (154 vetted splits, 24 candidates rejected by hand), `DiscourseMarkers.kt` (47-entry catalogue derived from 2,423 repo German texts, runtime extraction on the caller's passage), `DiscussionMap.kt` (`DiscussionMapCard`), `DiscussionFeedback.kt` (`DiscussionFeedbackEvaluator`, `DiscussionProgress`). 33 new tests. What stays honestly empty: SYNONYM/ANTONYM groups (no repo source); headwords with no bank collocations; marker-less paragraphs (no relation, no link, no node).
- **Discussion** (`960cffb5`, `a8f380f2`): own visual (`DiscussionMapCard`, multi-perspective argument map — not the speaking scaffold), progression (`DiscussionProgress` per-topic completion rule + `discussionDone` flag on `PrioritizedPersonalizedExercise`), discussion-specific feedback (`DiscussionFeedbackEvaluator`, transparent detected-move score with the limitation stated on every result). Rendered from `SpeakHomeScreen`'s DiscussionCard with turn input (`a135d823`); stamped as `DISCUSSION_MAP` on beats carrying a topic (`a8f380f2`) — no producer sets `discussionTopic` today, so the stamp stays dormant until a producer lands. Durable discussion progression needs a Room migration (follow-up, not faked).
- **Zinnober** (`886659c3`): accent `#D64B45` → `#F0705F` (`AccentStyle.kt`) + pinning test `everyAccentStylePassesAaAsTextAndPillInk()` (`ThemeContrastTest.kt`). All four accents now pass AA (see the dated-correction blockquote above for the recomputed ratios).
- **Accessibility** (`a135d823`, 15 files): story close 36dp → 48dp; reduced-motion guards in `VoiceWaveformVisualizer`; structural contrast fix for session-stage/story-dialogue text (opaque pills/panels, `DsGhostAction` background parameter); 51 radii tokenised, colours tokenised where a token exists, 1 of 9 font-size overrides tokenised; `contentDescription` verdict 0 genuine gaps. The 67 remaining radii literals have no token (substituting the nearest would change the design); pillar/grammar-role palettes are intentional fixed semantic scales; 8 font-size overrides have no exact token.
- **Assets + video** (`a135d823`, `c2851069`): `hero_editorial_focus.png` wired into the empty-queue Heute cover (`TodayJourney.kt`) — no longer orphaned; `ImageCredit` on the `DsHeroCard` art band and on `SceneStage` `chapter_stage*` plates. Video per-source verdicts (worker C, no code change staged): ZDF native proven (device test); DW/SWR/ARD need live checks; SRF blocked (host not in the direct-media list); tagesschau/deutschlandfunk need the gated N2 allowlist diff + live checks; YouTube cannot go native (channel URLs, no permitted direct media); direct-media curation would go native with no code change. Gated N1 (Failed → provider embed) remains an owner decision; the WebView fallback was not removed and is not called immersive. `docs/CONTENT_MAP.md:14` is stale re the pilot YouTube embed (the live path routes through `VideoLearningPlayer`, never to `PublisherMediaPage`) — dated correction still owed.
- **Device-pass checklist** (`1249ad76`): `docs/qa/device-pass-checklist.md`, preparation only — the pass has not been run, nothing marked done.
- **What did NOT land:** R8 gate — still blocks every release (no fix guessed, benchmark task not removed from CI); Phase 5 workflow files — still staged unpushed (GitHub App 403, user chose to leave them for now); second hero set — needs owner-sourced, owner-licensed photos; `CREDITS.md` missing — bundled photography licences remain unverified; Discussion producer — stamp dormant; durable discussion progression — needs a Room migration; teacher review — left alone per the user's instruction of 28 Nov 2026 16:58 CET (not work done, not a blocker worked on).
- **Count recount note:** recounting the Status column of the requirement tables at `c2851069` gives IMPLEMENTED 38 / PARTIAL 60 / NOT ASSESSED 2 / VERIFIED 19 (127 status-bearing rows; the other 18 table rows are the §48 priority list and carry no status). The 39 recorded at `d84940df` was off by one — no row changed status between `d84940df` and `c2851069` (the §14 row is PARTIAL in both), so the earlier count was the error, not a silent status change.
- **Eight-track status after this run:** all 8 tracks PARTIAL (unchanged in status). Discussion now has its own visual, progression and feedback, but competence coverage and learner-outcome validation remain open and the stamp is dormant; Grammar and Listening remain the strongest; no track meets its spec outright.

## 27 Nov 2026 — Reliability, threading and data-integrity hardening

Evidence: full `:app:testDebugUnitTest --rerun-tasks` after this pass (see commit for
the run summary); new suites `CrashCaptureAndBackupManagerTest` (6 cases),
`AppDatabaseMigrationTest` 21→23 data-preservation case, 5 tier-gate regression cases in
`PsychometricMathEngineTest`, 2 threshold-sweep cases in `PrecisionCalibrationTest`.

- §17 AI evaluation failure handling — writing-evaluation failures keep the draft and
  expose a retry affordance ("Erneut bewerten") instead of a dead end
  (`MainViewModel.retryLastWritingEvaluation`, `WritingEvalUiState.Error(canRetry)`).
- §32 diagnostics — `CrashCapture` report write/trim/clear now under test.
- §30 backup/restore — `BackupManager` Room bridge under test: roundtrip into a fresh
  database, newer-wins merge, malformed-input failure leaves data intact.
- §04 strategy modes — decision logic extracted to `StrategyModeEvaluator`
  (pure, DAO-free); controller call site reduced to load/persist.
- Threading hygiene — no `runBlocking` on the main thread anywhere in `app/src/main`
  (5 sites removed); StrictMode enabled in debug builds.

## 27 Nov 2026 — Ultra-precision calibration pass


Evidence: full `:app:testDebugUnitTest --rerun-tasks` after the pass = **150 classes,
877 tests, 0 failures, 0 errors** (`gradle_exit=0`); new `PrecisionCalibrationTest`
covers every estimator below (41 cases in the current file).

- §04 Core learning engine / §07 adaptive difficulty — measurement precision:
  per-archetype difficulty offsets (`ItemCalibration`), fitted per-tier discriminations,
  likelihood-based (CAT/MAP) mastery updates from individual answers
  (`ResponseLikelihood`), Fisher-information probe ordering with a precision stop rule
  (`FisherItemSelector`), per-format guessing floors (`PrecisionGateways`).
- §04 memory/SRS — per-pillar fitted Ebbinghaus decay rates (`MemoryModel.fitDecayRate`),
  per-learner target retention replacing the fixed 0.90 (`fitTargetRetention`),
  retrievability-aware temporal projection (`projectTemporalPrior`).
- §04 fluency — personal-baseline log-normal RT automaticity (`ResponseTimeModel`) with
  the absolute thresholds demoted to sanity bounds and a bounded speed parameter.
- §07 strategy modes — uncertainty-aware repair/sprint gates (σ-adjusted bounds in
  `StrategyModePolicy.next`), CUSUM change-point detection logged in
  `STRATEGY_MODE_EVALUATION` rationales, and the `ThresholdReplay` harness for
  evidence-tested threshold changes.
- §07 EVPM optimizer — calibration v2 (`EvpmCalibrationV2`): recency weighting,
  per-learner anchor, CI-gated multipliers; `SkillGapPlanner` gap weight now
  outcome-learned (`GapWeightLearner`), shrunk toward 0.14 and clamped 0.05–0.30.

## 27 Nov 2026 — Focus Stage immersion pass

Evidence: `:app:compileDebugKotlin` BUILD SUCCESSFUL after the batch; full
`:app:testDebugUnitTest --rerun-tasks` = **148 classes, 822 tests, 0 failures, 0 errors,
74 skipped**.

Second batch (same day) added the remaining premium items: real waveform hero
(`WaveformMeter` over `android.media.audiofx.Visualizer`), anchor-morph scopes,
`StageBackdrop` glass, quiet `FocusCelebration` debrief, stage launch frame
(`launch_stage.xml`), serif drop-cap lede in the reader, `DsDrawOnBars` weekly evidence
chart, per-anchor `duotoneMatrix` art grading, widget phase ribbon
(`SessionProgressPrefs.TODAY_PHASE_PROGRESS`), `DsStateView` empty/error/offline states,
power-save static fallbacks in `Motion.kt`, two-column session stage at ≥600 dp, and the
3-screen `OnboardingIntroScreen` (first UI caller for `completeOnboarding`). Immersive
components are presentation-layer; sounds, notification icon, bar tint and widget
rendering still need on-device confirmation.
Immersive additions are presentation-layer (Motion.kt tokens, ribbon animation, SceneStage
restaging of existing artwork, stage sounds, debrief bars, reminder deep link, predictive
back, skeletons); they touch no engine logic. Verification status of the immersive
components themselves is IMPLEMENTED — sounds, notification icon and bar tint need
on-device confirmation, which this workspace cannot run.

## 26 Nov 2026 validation note

An earlier focused `:app:testDebugUnitTest --tests com.example.C1ContentExpansionIntegrityTest`
attempt stopped during compilation on unresolved `dp` references in `UebenHubScreen.kt`.
Subsequent validation passed all five new `UebenHubScreenTest` cases and the full unit suite
(660 tests, 0 failures/errors, 46 skipped). The later `:app:lintDebug` attempt is currently
blocked by an unrelated in-progress edit in `UiPolishPrimitives.kt`, where `atmospherePhase`
is unresolved. A later focused ASR/content test run compiled Kotlin but stopped before Java
compilation and test execution: Android Gradle selected a JRE without `jlink` for the
Android JDK-image transform. Rerun the focused tests after the local JDK selection is corrected.

## Implementation pass — 23 Nov 2026 (local, `main`)

Evidence for the rows updated below: `:app:testDebugUnitTest` = **397 tests, 0 failures,
0 errors, 34 skipped** (71 suites); `:app:assembleDebug` builds a signed debug APK with the
Hilt transform. This pass closed the six confirmed omissions:

1. Weekly progress report → Fortschritt (was already wired; re-confirmed).
2. Learner settings (§25.2) present; quiet-hours start/end now user-editable.
3. Learning reminders (§31): runtime `POST_NOTIFICATIONS` gate, startup schedule reconcile,
   editable quiet hours. Worker/scheduler were already present.
4. Writing loop (§17): independent rewrite/reassess hardened (stale-result reset, unchanged
   guard, first-draft save, per-prompt state reset).
5. `AIProvider` abstraction (§36) added with timeout/bounded-retry/token-cost policies + tests.
6. Hilt DI (§32) added (Application, `AppModule`, `@HiltViewModel`); Hilt 2.60.1 required for
   AGP 9 compatibility (2.57.x fails: "Android BaseExtension not found").
7. P0 experience slice (§6/7/8/13): session Pause/Skip/Hint/ETA controls, per-session
   duration picker (10–45), richer completion summary ("Gelernt & geübt"), Heute
   resume-first + insight line + quick-speaking, and adjustable reader text size.
8. Emulator smoke (23 Nov 2026): `german-c1-api35` API 35, APK installed + launched,
   no fatal exceptions in logcat; home/session/reader paths exercised via UI taps.
9. P2 infra/polish pass (§28.6/§36/§37/§38/§39/§40): theme accessibility audit,
   offline capability map, performance measurement (cold start 3.5 s), AI rate-limit/
   validation/multi-provider, and explicit voice-recording consent gate. Stack migration
   (Media3/Retrofit/Serialization) remains an owner decision; the DataStore preferences
   migration was completed on 23 Nov 2026 (all stores in `data/settings/AppPreferenceStores.kt`).
10. P1 learning-depth + prior-caveat closure (23 Nov 2026):
   - §16 speaking reformulation loop (`SpeakingReformulationLoop`): prioritized 1–2 issues,
     mandatory reformulation (unchanged rejected), transfer gate; UI in SpeakHomeScreen.
   - §19/§20 discussion + simulation engines (11 argument moves, multi-perspective topics,
     dynamic characters, turn scripts) with UI cards; 7 new unit tests.
   - Engines now also AI-backed: `GeminiC1Service.generateDiscussionTopic` +
     `generateSimulationTurn` with strict JSON validation and curated fallback; wired via
     MainViewModel flows; surfaces labeled "KI-generiert".
   - Theme-switch device-timed: `ThemeSwitchDeviceTest` (connectedAndroidTest) passed on
     emulator. Honest note: measurement includes harness + 480 ms animation on swiftshader,
     not a frame-level figure. `SpeakingSurfacesDeviceTest` asserts the new cards render
     on-device (passed). Voice input/recording has code paths; real-device ASR and interruption
     behavior remain a manual QA item.

11. Depth-closure pass (23 Nov 2026), 426 tests / 0 failures:
    - §11: `ResourceVerificationState` (DISCOVERED→VERIFIED→AVAILABLE→EXPIRED/UNAVAILABLE)
      derived on `GermanLearningResource`; Entdecken filters for verification state +
      recommended + full filter value object (`ResourceFilters`). 3 tests.
    - §15: shadowing mode wired (`SentenceShadowingDeck` call site in
      `SpeakHomeScreen.ListeningCard`); new `ListeningReconstructionEngine` (gap-fill from
      authentic transcript turns) with UI mode + 3 tests.
    - §18: two new visual modules — Relativsatz (SENTENCE_BRACKET_ARCH) and Passiv/
      Partizipialkonstruktionen (PARTICIPLE_UNPACK_TREE) — using existing renderers.
    - §06: 7-step recommendation order now has home sections for unfinished pathway (4),
      new learning (6), optional exploration (7).
    - §37: Room v19 adds `cached_article_bodies` + `CachedArticleDao`;
      `NativeArticleRepository.loadWithCache` persists fetched bodies and serves them
      offline with an "Offline gespeichert" badge; `ConnectivityMonitor` flow drives a
      non-blocking offline banner in MainActivity. Migration tests pass.
    - Still open (not fabricated): full conversational TTS/voice QA on a real device (§40),
      real-device testing generally, authentic licensed reading/source decisions, and full
      semantic review. TTS was successfully runtime-probed once with an owner-supplied key;
      that does not establish a reliable device-level conversation loop.
12. Architecture audit (23 Nov 2026), source-level, no code changed — honest findings:
    - §00–03 cross-activity learner model: PRESENT functionally — `LearningObservationEntity`
      (cross-session query, 200-row cap), `SkillEvidenceSnapshot` per C1SkillDomain,
      `MasterControlState.skillEvidence`, proficiency gate (count>=2, avg>=70). Caveats:
      no named `LearningEvent` type (MasteryEventEntity/LearningObservationEntity instead),
      9 of §23.2's 12 skills, 200-observation history cap, sufficiency gate in consumers.
    - §34 controller split: PARTIAL as of 25 Nov — `SessionController`
      (`domain/engine/SessionController.kt`) exists and is wired into `SessionPlayerScreen`.
      The 25 Nov wiring audit removed the unused `FlowController` and `ActivityController`
      stubs; their responsibilities were not extracted from the screen. `SessionInterruptionTest`
      covers idempotent restore and stale ids, but does not prove a full controller split.
    - §35 entity mapping: PARTIAL as of 25 Nov — declared parent→child relations
      replace manual joins: `data/local/EntityRelations.kt` defines `LessonWithStages`,
      `AssetWithUsages`, `AdaptiveTaskWithChildren` (@Relation, compile-validated by
      Room) with @Transaction DAO methods (`AuthenticLessonDao.withStages`,
      `ContentAssetDao.withUsages`, `DiagnosticDao.adaptiveTaskWithChildren`).
      `UserProfile`/`ThemePreference` intentionally live in DataStore; FK constraints are
      deferred and a rebuild migration is not device-tested.
    - "UI renders state, not business logic": PARTIAL — `SessionController`,
      `StoryAdvancePolicy`, `ProficiencyTrendEngine`, and `LearningEvidenceRules` move
      selected decisions out of composables. `SessionPlayerScreen` and `VisualSessionBeat`
      still own some state/decision logic; the removed controller stubs did not close that gap.

Device/emulator verification of these changes is still pending; statuses below are bounded
to the dated build/test evidence named in each row.

Second pass 23 Nov 2026 at `a2f07ef` (main), made by Instinct (owner instruction: Instinct changes are dated and labeled; the "Implementation pass" block above and its row updates are by the owner's other tooling, not Instinct): the five primary destinations and four dark accent themes
landed in `7b79120` + `a2f07ef`; compile and the full unit suite were reported passing by the owner on
his machine (not log-verified here). Owner decisions 23 Nov: dark-only product (§27.3 descoped), four
accent themes retained with shared layout/typography/component structure, five primary destinations
(Roadmap contextual, not a tab). Rows updated: §05, §17, §19, §24, §25, §27, §28, §31, §32, §36, §37.
The 24 Nov §47 revision temporarily reinstated light mode; the 25 Nov owner decision descoped it
again. The current theme requirement is dark-only with four accent themes.
Wording rule from this pass: a missing named class or label is not proof of missing user behavior;
unproven coverage stays PARTIAL/NOT ASSESSED, never GAP.

## 00–03 Vision, philosophy, learner, outcomes
| Requirement | Status | Evidence / note |
|---|---|---|
| Connected learning system, not disconnected exercises | PARTIAL | Session engine connects beats within a session; cross-activity learner model not assessed. |
| Active over passive; naturalness; context; visual; personalization; evidence; quality | PARTIAL | Principles applied in pilot unit; not yet enforced as a global bar. |
| B2–C1 targeting | IMPLEMENTED | Content authored at C1 in pilot; the remaining unit corpus is not fully semantically/editorially reviewed. |
| Skills tracked independently when evidence exists | IMPLEMENTED (25 Nov) | Cross-activity skill evidence aggregates `MasteryEventEntity` + `LearningObservationEntity` + error patterns + SRS into a per-skill model with proficiency gate (count>=2, avg>=70); pinned by `CrossActivitySkillModelTest`. |

## 04 Core learning engine (loop)
| Requirement | Status | Evidence / note |
|---|---|---|
| Discover→…→Adapt loop connects every feature | PARTIAL (26 Nov follow-up) | `AuthenticArticleLessonEngine` includes a real spoken prediction before reading and now assigns its article-track stages explicitly to DISCOVER, INPUT, LISTEN, PRODUCE and REFINE. The generic media beat is correctly LISTEN, not DISCOVER. The article path still lacks separate LANGUAGE and RETAIN stages; other session paths do not guarantee the five-stage article path or all seven phases. The optimizer may omit phases without eligible beats. A global composer with a shared source, language focus, assessed production/refinement and delayed retrieval is not implemented. Current PR CI has no runner/zero steps; device verification is pending. |

## 05 Information architecture
| Requirement | Status | Evidence / note |
|---|---|---|
| Five destinations: Heute, Entdecken, Üben, Coach, Profil | IMPLEMENTED | §47 destination update: `UebenHubScreen` and `CoachHubScreen` are the primary hubs; Sprechen/Fortschritt are contextual routes. Device behavior remains only partially verified. |
| Session survives navigation/interruption | VERIFIED | Force-stop/restart resume verdict PASS in device smoke (persist_verdict). |
| Predictable nav, no duplicates, no interruption | PARTIAL | Code audit 23 Nov at a2f07ef: single NavHost; dock has the five primary destinations; roadmap/profile routes contextual; no duplicate routes found. Interruption restore now unit-tested (`SessionInterruptionTest`, 25 Nov: resume without loss/double-count, stale ids ignored); still NOT verified on a real device. |

## 06 Heute
| Requirement | Status | Evidence / note |
|---|---|---|
| Answers the 5 questions; featured session; adaptive focus; vocab preview; progress insight; prominent resume; quick speaking | VERIFIED (code) | 25 Nov: vocab-review preview on home now exists — "Fällige Wiederholungen" card with due count, up to 3 due expressions as pills, and "Wiederholen im Training" CTA (`CoachHomeScreen.kt:218-243`). Weekly insight, resume CTA, "Kurz sprechen", featured session + focus + duration all present in the same file. |
| Recommendation order (resume > urgent review > weakness > …) | VERIFIED (code) | 25 Nov: full order enforced in `CoachHomeScreen.kt` — resume CTA first (line 200), urgent review second (218), critical weakness third (245), unfinished pathway fourth (270), featured session fifth, "Entdecke etwas Neues" last (line 410). |
| Visual: one dominant area/CTA, restrained accent, no clutter | PARTIAL | Inspected home frame clean; full rule set unaudited. |

## 07 Unified daily session
| Requirement | Status | Evidence / note |
|---|---|---|
| Multi-format connected journey (story/infographic/real-media) | VERIFIED (pilot) | Pilot session beats render populated on emulator; formats combinable. |
| Flexible durations 15–60 min, adaptive plan | IMPLEMENTED (content estimate; execution pending) | UI options are 15/25/35/45/60. The seven-stage mission composer scales transcript excerpt, collocations, probes, audio plays and output targets against the requested 5–60-minute budget. Per-activity configured seconds are summed; the selected journey is an ordered prefix of whole stages, and the UI reports underfill rather than inventing duration. Estimate-to-observed elapsed-time calibration and device validation remain open. |
| Full controls: back/continue/pause/resume/skip/hint/exit/progress/ETA | IMPLEMENTED | 23 Nov P0 pass: SessionPlayerScreen control bar adds Pause/Resume (state-preserving scrim), Hint (controller reason), Skip (advances without recording completion evidence), and estimated-remaining-minutes pill; back/continue/exit/progress already present. On-device feel unverified. |
| State persists immediately | VERIFIED | Restart resume verdict PASS. |
| Completion summary (learned/used/next step), not a score screen | IMPLEMENTED | 23 Nov P0 pass: StintCompletedCard gains a "Gelernt & geübt" card (practiced pillars, expressions encountered + actively repeated, key correction) alongside the existing coach-observed / decision / next-time cards. Not a bare score screen. **29 Nov 2026:** the coach-evaluating state in `StintCompletedCard` is now a designed skeleton state instead of a spinner (`DailyBeatTransferCards.kt:348-349`, `DsSkeletonLine` ×2 under the existing label; `CircularProgressIndicator` import removed). Row stays IMPLEMENTED — no compile, no test run, no device/CI verification (no JDK/SDK in this workspace; CI minutes exhausted). |
| §7.8 Seven-phase connected loop (Discover→Input→Language→Listen→Produce→Refine→Retain) around one topic + one authentic anchor | IMPLEMENTED | Updated 27 Nov 2026: `DailySessionPlanner.kt` builds the phase blueprint; `StintSequenceOptimizer` composes a real source-grounded Discover beat, stamps phase/profile/objective/anchor onto beats, then sequences them through the phase loop, per-phase budgets, `JourneyComposer` dependency gating and an urgent-repair lift. `SevenPhaseJourneyTest` verifies all seven phases with sufficient content and explicit omissions on repair days. **28 Nov 2026:** `StintSequenceOptimizer.visualSupportFor()` now stamps an explicit `VisualSupportKind` (GRAMMAR_DIAGRAM / SEMANTIC_MAP / ARGUMENT_MAP / LISTENING_FOCUS / SPEAKING_SCAFFOLD, or honest `null`) onto `orderedBeats`/`availableBeats` from each beat's payload; `VisualSessionBeat` renders the support. No weights/EVPM/ordering changed. Before this, no visual beat was ever selected — beats were picked by EVPM and the player only mapped beat types to labels. 4 generator tests (`VisualBeatSelectionTest`). CI is the arbiter; device verification pending. |
| §7.8 Seven-phase loop, AI lesson engine path (Discover→Input→Language→Listen→Produce→Refine→Retain) around one trust-gated anchor | IMPLEMENTED (code; execution pending) | `AuthenticLessonEngine` composes all seven concrete tasks around one trust-gated listening mission. `AuthenticLessonStore` persists the seven ordered stages; legacy three-stage lessons migrate while retaining completed evidence. `DiagnosticController` gates Refine on scored Produce evidence, injects the answer/feedback for revision and clears all source/answer context from Retain. `AuthenticLessonQueuePolicy` selects an ordered complete-activity prefix; acute repair/override can intentionally use the ordinary queue. Regression tests are authored; the current branch head has not been built/tested. |
| §7.9 Duration variants 15/25/35/45–60 with complete short loop | IMPLEMENTED | `SessionDuration` 15/25/35/45/60 with exact phase budgets; 15-min is its own Input→Learn→Produce→Feedback→Retrieve loop. Tests confirm every profile/duration sums exactly. UI still offers 10/15/25/35/45 pills. |
| §7.9 Duration variants, AI lesson engine path | IMPLEMENTED (content estimate; execution pending) | `AuthenticLessonEngine` adapts transcript length, language targets, probe count, audio replay count and response depth to the selected target. `SessionActivityDurationEstimator` totals configured seconds; `AuthenticLessonQueuePolicy` stops before the first complete activity that would exceed the target and preserves the remaining persisted stages for resume. The UI reports estimated available time and phase coverage. It never adds filler to claim the target was met. These are configured-work estimates, not measured elapsed time; actual-time telemetry and device calibration remain open. |
| §7.9 Activity composition (26 Nov 2026): anchor-first journey, content dependencies, calculated duration, honest underfill | IMPLEMENTED | `JourneyComposer.kt` composes actual activities per phase around one anchor: dependency-gated phases (strict map; relaxed `OPTIMIZER_DEPENDENCIES` for the optimizer's self-contained bursts), depth variants (COMPACT/STANDARD/DEEP for 15–25/35/45–60 min), duration = sum of surviving activities with `underfilled`/`shortfallMinutes` when material is thin. Wired into `StintSequenceOptimizer` queue composition. `JourneyComposerTest` 12 tests green (coverage, dependencies, durations, underfill, short, 60-min, interruption/resume); full suite 781 tests, 0 failures. |
| §7.10 Session profiles (reading/listening/speaking/writing/Sprachgefühl/immersion) | IMPLEMENTED | `SessionProfile` 7 profiles with phase reallocation; `profileForSkill` maps adaptive need; `forWeekday` maps weekly rhythm. |
| §7.11 Weighted planner (30/25/20/15/10) + no-overcorrect rule | IMPLEMENTED | `primarySkill()` weights weaknesses (halved when <2 observations), recent performance, SRS due, weekly focus, interests; test verifies a single dip does not override weekly focus while recurring weakness does. |
| §7.12 Weekly rhythm with adaptive override | IMPLEMENTED | `SessionProfile.forWeekday` + planner: adaptive need overrides the weekly rhythm when weakness evidence exists. |
| §7.13 Authenticity + no fabricated transcripts | PARTIAL | Real RSS feeds + honest labels + in-app study cards for video/reference sources; authentic licensed reading still open. 26 Nov 2026: `ContentTrustGate` accepts live-verified feed provenance (`PodcastRssClient.feedForId`) alongside direct approved-host URLs; all 10 bundled missions now carry registered `podcastFeedId`s + `authenticityVerified: true` and pass the gate into the daily AI lesson composer (`docs/changes/2026-11-26-trust-gate-feed-provenance.md`). |
| §7.14 Anti-patterns forbidden | ADOPTED | Design rule in MASTER-SPEC §7.14; planner avoids vocab lists/AI texts/forced equal skills; audit pending. |
| §7.15–7.20 AI Coach Debrief after every session (evidence-based, 6 elements, "Mein Plan für dich", learner can respond, daily vs weekly) | IMPLEMENTED | 24 Nov 2026 (Instinct): `CoachDebriefEngine.kt` + dedicated `CoachDebriefScreen` + `ROUTE_DEBRIEF` from `StintCompletedCard`. Six elements, visible plan, Ja/Anpassen/Feedback with data-preserving recalculation. 6 unit tests green. Weekly review via existing `WeeklyProgressCard`. Device verification pending. **29 Nov 2026:** `CoachDebriefScreen` redesigned (see the dated correction at the top of this file): four-concept readings replace the six FeedbackRows, the plan is the next three steps, skill % bars and the decorative ring are deleted. The four-concept split is fed by proxy `CoachFeedback` elements and per-item dates need an engine change (`CoachPlanItem` has no date field) — those gaps are recorded, not fixed here. Row status unchanged (code read + push only; no compile/test/device/CI). |

## 08 Session player shell
| Requirement | Status | Evidence / note |
|---|---|---|
| Minimal shell; activity-owned layout; accurate progress | VERIFIED (scope: pilot walk) | Beats own their layouts; progress reflects session state in emulator walk. |
| Subtle fast transitions; accessibility-safe animation | PARTIAL | Animation primitives exist (UiPolishPrimitives.kt); accessibility-safety audit pending. **29 Nov 2026:** the session-player "theater glow" (`rememberInfiniteTransition` 0.03↔0.07) and both `particleDrift` calls are deleted from `SessionPlayerScreen.kt` — the stage keeps a static 0.05-alpha tint (`:275`), so reduced-motion and full-motion render identically; the beat slide transition is kept, still gated via `reducedDuration` (`:419,430`); the `sessionSkipRevision` read is preserved as a plain read (`:265`) so skip invalidation still re-renders. Row stays PARTIAL — no compile, no test run, no device/CI verification (no JDK/SDK in this workspace; CI minutes exhausted). |

## 09 Story scenes
| Requirement | Status | Evidence / note |
|---|---|---|
| Illustrated scene, dialogue, decisions, extraction, natural German | PARTIAL | Story beats exist with dialogue + audio; narrative-quality bar applied during content validation (not started for 35 units). **29 Nov 2026:** G9 dialogue contrast re-verified live in code (opaque `canvasBg` panel, scrim to 0.92 alpha; recorded ratios textPrimary 16.40:1, karaoke 8.77:1, hint 7.24:1); close-button chrome 0.85 → 0.92 alpha (`StoryPlayerScreen.kt:177-179`); branch scenes rewritten as a fork (`StorySceneView.kt:538`), testTags preserved; decorative `auroraWash`/`particleDrift` deleted. Row stays PARTIAL (narrative-quality bar for 35 units still open; no device verification). |
| Audio failures must surface, not stall | VERIFIED | Silent-stall fix; error text shown; green in automated checks. |

## 10 Infographic lessons
| Requirement | Status | Evidence / note |
|---|---|---|
| ~5-min swipeable visual-first editorial lessons; reusable engine | VERIFIED (pilot) | Pilot deck frames inspected clean; screenshot suite green. Reuse across library: PLANNED. |
| Card purposes, minimal text density, no generic quiz cards | PARTIAL | Holds for pilot; global bar not enforced. |

## 11 Real-media engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Authentic podcasts/articles/videos | PARTIAL | 26 Nov source check: all 46/46 configured lesson audio URLs returned HTTP 200/206 to a one-byte Range request with an audio MIME type. The entries whose pages exposed no verified exact-episode audio (livestream-only or manuscript-only DLF/SWR pages) were replaced with DLF Kultur / SWR Wissen / DW Top-Thema episodes that carry their own playable audio and a reviewed transcript (Instinct, a553a7c). `PublisherMediaPage` embeds approved publisher pages in-app, but page playback is publisher-controlled and does not provide audio to Whisper. Local Whisper now decodes/transcribes in bounded chunks with no fixed duration limit; work still depends on device capacity and available download storage. Explore captions remain separate; lesson video pages have an in-app publisher-player surface, but no lesson video transcript is implied. Article reader/cache exists; licensed-source breadth and end-to-end reading quality remain open. |
| Player: title/source/duration/seek/speed/segments | PARTIAL | Direct-audio player has seek slider, ±10-second jumps, 0.75–1.45× speed, transcript-cue seek, and bounded replay for curated segment ranges. 25 Nov 2026 physical-device probe verified +10-second seek, speed cycling to 1.25×, and 6-second segment pause/resume on a live RSS episode. Page-only entries use embedded publisher pages; control parity depends on the publisher. Slider, audible output, and publisher-page controls remain unverified. **29 Nov 2026 (push lane P4 — MEDIA, "Lesen contextual drawer + Hören sentence-synced transcript + video title (29 Nov 2026)", commit `dc6a3b9f`):** `VideoLearningPlayer.kt:776-782` adds defaulted `title`/`sourceLine` params to `VideoOverlayControls`; `VideoStage` passes the real title and `posterCredit ?: posterHero?.credit` (`:691-695`); rendered top-centre on the frame as `video_title` (`:818`) + `video_source` (`:827`), inside the auto-hiding overlay. No source is invented (source line hides when null). NOT verified: no compile, test, device, or CI run — title legibility over varied frames and auto-hide timing need the device lane. Row stays PARTIAL. |
| Podcast stream actually plays | VERIFIED (bounded physical-device probe) | 25 Nov 2026: `PodcastPlaybackProbeTest` fetched and streamed a live Moove RSS episode on the Galaxy S23 Ultra (SM-S918B, Android 17/API 37); playback started and position advanced. The player UI probe also verified seek, speed, and bounded segment pause/resume. Audible output was not captured. |
| Transcript readable, tappable words | VERIFIED (bounded physical-device probe) | 25 Nov `PodcastTranscriptPlayerDeviceTest`: local cached-transcript notice/provenance rendered and a word tap forwarded the expected text/source; quiz first-answer reporting and summary mode also rendered. The physical-device UI test used a synthetic local cache, not a publisher transcript or live Whisper output. **29 Nov 2026 (push lane P4 — MEDIA, same commit `dc6a3b9f`):** `PodcastTranscriptPlayer.kt:1775-1821` — `ListeningTimeline` canvas 48dp → 96dp (`:1802`); cue bars now show progress (slice behind the playhead amber, ahead muted, from real `positionMs`); the separate progress track and the amber→secondary gradient progress line are deleted. The active cue row gains a fixed 3dp amber rail (`:1261`); sync still derives `activeCueIndex` from real controller `positionMs` vs cue `startMs`/`endMs` (`:465`); cue granularity is the transcript's own — no sentence segmentation exists, so "sentence" here means one cue. NOT verified: no compile/test/device/CI; sentence-sync device proof belongs to the device lane. Row status unchanged (VERIFIED rests on the 25 Nov device probe of the earlier player, not on this change). |
| Listening workflow steps | PARTIAL | Direct-episode player offers optional Hören/Fragen/Transkript/Zusammenfassen/Argumente/Reagieren modes without enforcing an order; the first-listen mode now captures an optional main-idea note. The existing on-device test covers quiz reporting and summary rendering; its new main-idea assertion has not run. Legacy media quiz options are shuffled during loading while keeping the answer key attached. Free responses remain ungraded. Shadowing/reconstruction exist in SpeakHomeScreen. Page-only playback, complete source coverage, adaptive feedback, and real-device interruption QA remain open. |
| No fabricated sources/transcripts | VERIFIED (scope: podcast facts) | Quiz facts checked against own transcription of the actual episode. |

## 12 Entdecken
| Requirement | Status | Evidence / note |
|---|---|---|
| Categories, filters, rich cards, actions (save/resume/discuss) | PARTIAL | Podcast discovery exists; full library GAP/NOT ASSESSED. **29 Nov 2026:** Entdecken front page rebuilt as an editorial publication (commit "Redesign Entdecken as an editorial publication (29 Nov 2026)"): `ExploreScreen.kt` now composes one featured story (`FeaturedStory`, :870), a podcast story with square artwork + static waveform hint (`PodcastStory`, :996), a video story with on-frame play affordance (`VideoStory`, :1147), verbatim "Aus dem Inhalt" sentences from the resources' own German text (`expressionSentenceFor`, :1450) and one dated topic stream (`ExploreStreamEntry`, :1277) replacing the four identical card sections; the `DsCard`-based `ExploreStoryCard`/`ExploreCardBody`/`ExploreFeedCard`/`OriginBadge` are deleted. Tabs, filters, save/complete actions, sheets and `openResource` routing are unchanged. Row stays PARTIAL — no compile, no test run, no device/CI verification (no JDK/SDK in this workspace; CI minutes exhausted). |
| Verification states DISCOVERED→VERIFIED→AVAILABLE→EXPIRED | PARTIAL | `ResourceVerificationState` exists and is tested; not every resource/source is populated and verified end-to-end. **29 Nov 2026:** the Entdecken redesign surfaces provenance as quiet metadata text ("Live" / "Zwischenspeicher" in `exploreMetaParts`, `ExploreScreen.kt:1410`) instead of pills; no verification-state model change. Row stays PARTIAL. |

## 13 Reading engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Editorial reader (serif, hierarchy, progress, text size) | PARTIAL | 24 Nov: article parsing crashed on structured data without an @type (NullPointerException shown to the user as "Nicht als Volltext verfuegbar"); fixed in NativeArticleRepository with two regression tests, CI green, not yet checked on a device or against the specific article that failed. 23 Nov P0 pass: adjustable text size (A−/A+, 80–160%), reading-progress bar (hoisted scrollState), bookmark toggle (persisted per article), and notes field (auto-saved per article) all added to ArticleReaderOverlay. Serif/hierarchy present; reading-progress indicator now live. Notes/bookmark persist via SharedPreferences. **29 Nov 2026:** the reading library (`ReadingLibraryScreen.kt`, same commit "Redesign Entdecken as an editorial publication (29 Nov 2026)") is rebuilt as a publication back catalogue: type-led `LibraryMasthead` (:264, real passage/domain counts, aurora plinth deleted), annotation-rail passage cards (:363), reader hero zoom-settle animation deleted (:446), `LibraryEmptyFrame` (:700) now offers a next step (retry / clear filter). Reader, margin questions, word-tap and progress hairline unchanged. Row stays PARTIAL — no compile, no test run, no device/CI verification. **29 Nov 2026 (push lane P4 — MEDIA, same commit `dc6a3b9f`):** `ArticleReader.kt:863` adds end-anchored `ArticleContextDrawer` (max 360dp / 88% width, `article_context_drawer` `:913`), opened from the new `article_context_btn` (`:425`); the three-row header is now one quiet row (Zurück · Kontext · Original öffnen) with text size, Merken, Notizen and Immersiv moved into the drawer, all test tags unchanged. Tap handler hoisted to `onReaderWordTapped` (`:310`), behaviour unchanged. NOT verified: no compile/test/device/CI; drawer width/gesture feel and scrim legibility need the device lane. Row stays PARTIAL. |
| Tap-word contextual panel (collocations/register/synonyms/mistakes) | PARTIAL | Tap lookup exists (precision verified); panel depth NOT ASSESSED. **29 Nov 2026 (push lane P4 — MEDIA, same commit `dc6a3b9f`):** the drawer (`ArticleReader.kt:863`) is the contextual panel: *Wortschatz* (`:946`, from the existing `WordLookupUiState` — lemma, register pill, translation, meaning, example, speak, save), *Satz* (`:1021`, tapped word highlighted in its sentence, `article_context_sentence` `:1027`, plus host-owned sentence translation on demand, never auto-fetched), *Lesen* (reader tools). Grammar analysis is NOT built: no grammar-analysis backend (part-of-speech/clause/case source) exists in the app, so no grammar verdict is shown rather than an invented one; the drawer surfaces only the grammatical information the app actually has (register pill, word in sentence). NOT verified: no compile/test/device/CI. Row stays PARTIAL (panel depth still to be judged on device). |
| Comprehension question types (11 listed) | PARTIAL | Structural audit covers all 36 unit readings: 600–858 words, 3–4 questions each, valid unique options, correct-index/explanation checks, and reader/adaptive-pool mapping (`C1ContentExpansionIntegrityTest.substantialUnitReadingsAndEveryQuestionReachTheReaderAndQuizPool`). This does not certify semantic answer/evidence alignment or the full 11-type distribution. The standalone library has 8 passages across 7 domains with six task types per passage; it remains original/fictional by design, so real licensed texts remain a human content decision. **28 Nov 2026:** `ReadingStructure.kt` adds `ArgumentMap` (claim → evidence → counterpoint, dangling links render no link) and `TextStructure` (tappable structure strip + paragraph list, reusing the reader's split/heading rules), 27 tests with `VocabularyMaps`. No curated argument/discourse-marker source exists yet — components render honest empty states until one does. **28 Nov 2026 completion run:** `DiscourseMarkers.kt` (`960cffb5`) supplies the 47-entry catalogue + runtime extraction, and `VisualSessionBeat` now renders `ArgumentMap`/`TextStructure` from the passage text on ARGUMENT_MAP beats (`a135d823`) — the 'no curated source' sentence above is superseded; the row stays PARTIAL (semantic answer/evidence alignment and licensed texts remain open). |

## 14 Vocabulary engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Rich item structure (11 fields — audit-phase1 §14 claimed 14; verified 28 Nov 2026: `C1VocabCard` has 11) | PARTIAL | Model carries meaning/context/example/etc. **28 Nov 2026:** `VocabularyMaps.kt` adds `SemanticMap`, `CollocationWeb` (verified against the 750-entry collocation bank: NOMEN_VERB 376 / ADJEKTIV_NOMEN 218 / VERB_ADVERB 156, all with example + gloss), `WordFormation`; 6-stage ladder verified. No relation/morpheme source exists yet — SemanticMap/WordFormation render honest empty states until curated sources exist. **28 Nov 2026 completion run:** `VocabularySources.kt` + `WordFormationTable.kt` (`960cffb5`) supply the sources — `SemanticMap` (WORD_FAMILY/REGISTER from the bank), `CollocationWeb` (bank collocations), `WordFormation` (vetted 154-split table) — and the SRS deck renders them on SEMANTIC_MAP beats (`a135d823`); SYNONYM/ANTONYM stay honestly empty (no source). **29 Nov 2026:** the SYNONYM/ANTONYM gap is now wired, not just sourced: the bank (`c1_synonym_antonym_bank.json`, blob `106d9497`, 30 entries, landed `99b763b1`) is loaded once per beat in `renderVisualMemoryBeat` (`VisualSessionBeat.kt:1397-1400`, `context.assets.open(...)` — the `YearExpansionLoader.readAssetFile` pattern), parsed by `parseSynonymAntonymBank`, and passed at the only production `semanticMapFor` call site (`:1494`). The "no source" sentence above is superseded for the wiring. Row stays PARTIAL — no compile, no test run, no device/CI verification (no JDK/SDK in this workspace; CI minutes exhausted); the bank is AI-curated, review pending, and no SYNONYM/ANTONYM node has been seen rendered. |
| Mastery ladder NEW→…→RETAINED | PARTIAL | Instinct, 23 Nov 2026 16:58 Berlin: persisted item-specific evidence drives all six stages. Independent production is assessed across three fixed contexts; naturalness requires multiple contexts and retention delayed evidence. Self-ratings never establish production/naturalness/retention. Eligible session cards open hidden-target recall before showing the word, after at least 48 hours since recorded word-panel exposure/review; prior answers are hidden. Revealing the target downgrades to practice. Cued practice is assisted and excluded from independent evidence. Per-context drafts persist with save-failure warning and delete-all cleanup. Combined with remote 117946f: full local suite 413 total / 375 passed / 38 skipped / 0 failures; 7 policy and 4 native UI tests passed separately. Delayed-recall PNG inspected at 411×891. Limits: exposure elsewhere is not tracked, contexts are fixed, evaluator accuracy/live AI and physical-device force-stop/error behavior remain unverified. Written responses do not prove pronunciation. This is implementation plus bounded local verification, not full §14 certification. See docs/changes/2026-11-23-instinct.md. |
| Adaptive SRS with priority rules | PARTIAL | Instinct, 23 Nov 2026 16:33 Berlin: cb31aae orders overdue, repeated failures, recurring errors, important weak expressions, upcoming reviews, then new expressions, with adaptive urgency within tiers. Unit policy tests and saved-word injection regressions pass; full local suite 409 total / 373 pass / 36 skipped / 0 failures. Production-accuracy, broad contextual evidence and device behavior remain unverified; no whole-SRS certification. **29 Nov 2026:** FSRS rollout landed behind a flag (`VocabularySrsRollout.FSRS_ROLLOUT_PERCENT = 0`, stable per-install cohort; `PersonalVocabularyRepository.review()` branches to `FsrsScheduler` when enabled, mapped onto existing card fields, no schema change; 9 new `VocabularySrsRolloutTest` tests). Scope is saved-vocabulary review only — `DiagnosticController` still scores the same card table with the legacy retrievability curve, so FSRS cards in the diagnostic path are scored slightly inconsistently until that path is scheduler-aware; `DiagnosticController` unchanged here. FSRS off (0%) pending device validation. Row stays PARTIAL. |
| Don't overwhelm; saved ≠ mastered | IMPLEMENTED | Burst sizing exists; rule audit pending. |

## 15 Listening engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Content variety incl. colloquial/regional | PARTIAL | Podcast feeds (5) span categories; content audit 23 Nov found colloquial/regional coverage in units (Swabian dialogue in s2-summarise listening). |
| Modes: pure/transcript/replay/segments/shadowing/reconstruction | PARTIAL | `PodcastPlayerCard` provides blind-first listening with an optional main-idea note, transcript mode, cue seek, ±10-second jumps, speed control, and bounded replay for curated segment ranges. Shadowing remains in `SpeakHomeScreen.ListeningCard`; reconstruction uses authentic transcript turns via `ListeningReconstructionEngine`. Direct-audio/device reliability and parity on publisher-page fallback remain unverified. **28 Nov 2026:** `ListeningSupport.kt` adds `ListeningSupportCard` (speaker/context, focus cues before playback, per-segment transcript reveal, post-attempt key-phrase strip; replay wired to `HybridC1AudioController`). 21 pure-logic tests with writing/speaking. Rendered from `VisualSessionBeat` for LISTENING_FOCUS beats. **29 Nov 2026 (push lane P4 — MEDIA, same commit `dc6a3b9f`):** `PodcastTranscriptPlayer.kt` — the waveform is now the centrepiece (`ListeningTimeline` `:1775`, 96dp canvas `:1802`, per-cue progress split `:1818-1821`) and the current cue is marked with a fixed 3dp amber rail (`:1261`) in addition to the existing wash; sync uses real `positionMs` (`activeCueIndex` `:465`). NOT verified: no compile/test/device/CI; waveform legibility and cue-sync timing feel need a real listening session on device. Row stays PARTIAL. |
| Activities: summarize/arguments/reconstruct/infer/respond | PARTIAL | The player offers optional content-grounded questions, ungraded main-idea/summary/argument/response prompts, and no forced sequence; shadowing/reconstruction exist separately. Legacy media quiz answers are now shuffled without detaching the answer key. Automatic evaluation, adaptive activity selection, semantic review of all media questions, and full activity-type coverage remain open. |

## 16 Speaking engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Modes (conversation/discussion/professional/roleplay/…) | PARTIAL | Spontaneous-speaking beats exist; AdaptiveRemediationPlanner lists LIVE_ROLEPLAY and SPONTANEOUS_SPEAKING (code audit 23 Nov); full mode set not audited. 25 Nov device smoke rendered discussion, simulation, and naturalness-coach surfaces; interaction depth remains unverified. **28 Nov 2026:** `SpeakingScaffold.kt` adds `SpeakingScaffoldCard` (conversation structure, turn-taking, stage phrases, sentence starters; visual structure only, no chatbot). Rendered from `VisualSessionBeat` for SPEAKING_SCAFFOLD beats. **29 Nov 2026 (P6, commit "Sprechen as a conversation + exam/placement redesign + G15 fixture (29 Nov 2026)"):** SpeakHome is now conversation-first: the live-conversation unit (persona grid, „Dein Fokus‘, `LiveVoiceRoleplayDeck` with the microphone as primary control) moves from last to first under a `LIVE-GESPRÄCH` kicker (`SpeakHomeScreen.kt:157`); the „Zum Live-Gespräch‘ scroll button is deleted (comment :153). No transcript/chat-bubble wall existed to delete. All `testTag`s unchanged. Code read only — no compile, device render, or screenshot. Row stays PARTIAL. |
| Workflow: context→speak→analyze→prioritize→reformulate→transfer | PARTIAL (26 Nov follow-up) | Spontaneous speaking now requests the five shared production dimensions (grammar, lexical range, coherence, communication, naturalness); naturalness is retained separately, while the persisted overall score is the five-dimension mean. The controller now preserves per-task observations before debrief aggregation. A single response cannot establish a stable weakness/mastery. Prompt/rubric accuracy, live-AI reliability, microphone permissions and the full device journey remain unverified. **29 Nov 2026 (P6, commit "Sprechen as a conversation + exam/placement redesign + G15 fixture (29 Nov 2026)"):** `NaturalnessCoachCard` is recomposed as a focused correction: `DEIN SATZ` beside `NATÜRLICHERE FASSUNG` (`SpeakHomeScreen.kt:616,626`) with the differing element quoted, then `VIER BLICKWINKEL — KEINE NOTE` (:643) — grammar, naturalness, precision, C1 alternative — each in its own words. `NaturalnessGuidance` carries naturalness + register options only, so grammar is labelled „Nicht geprüft‘ and precision is reported only as understood / not-clearly-understood from `understoodIntent`; no grammar verdict or precision score was invented. REFORMULATE→TRANSFER loop, test tags and stage transitions unchanged; feedback still renders only after submit. Code read only — no compile/test/device. Row stays PARTIAL. |
| Generated voice playback (TTS) | VERIFIED (runtime, key-holder) | 23 Nov runtime pass with owner-supplied Gemini key: `gemini-3.8-flash-tts` via the app's exact `/v1beta/interactions` request shape returned HTTP 200 in 3.6 s — valid `audio/wav` 261,148 bytes / 5.4 s German speech (confirmed with ffprobe). Text-model accuracy checked alongside: full DiagnosticController orchestration prompt returned contract-valid JSON (pillar tiers 1–4, valid prune IDs, 2 probes with in-range correctIndex) in 45.3 s, within the app's 90 s read timeout (GeminiApiClient.kt:45); German C1 register judgment PASS in 16.3 s. Caveat at the time: default `TEXT_MODEL` gemini-3.8-flash was 503-capacity-throttled; checks passed on gemini-3.5-flash with no client fallback. **UPDATED 24 Nov 2026 (Instinct):** `GeminiApiClient.kt` now has `withTextFallback()` for text (503/429 retry to `TEXT_MODEL_FALLBACK`) and `ttsFallbackChain()` + `generateSpeechWithModel()` so `generateSpeech()` retries TTS on the `TTS_MODEL_FALLBACK` model (`gemini-3.5-flash-tts`). Full conversational playback loop still needs a real device (§40). |

## 17 Writing engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Formats; DRAFT→ANALYZE→FEEDBACK→REFINE→REWRITE→REASSESS | PARTIAL | 23 Nov implementation pass hardened the in-session writing beat (VisualSessionBeat): independent rewrite/reassess, per-prompt state reset (no stale-result leak), unchanged-revision guard on the complete action, and first-draft save before revision. WritingRevisionLoop domain logic exists; the beat's two-round UI flow now enforces REFINE→REWRITE→REASSESS. **UPDATED 24 Nov 2026 (Instinct):** `MainViewModel.evaluateWriting` now routes round 1 through `diagnosticController.submitWritingDraft()` (`WritingRevisionLoop.firstRound`) and revisions through `submitWritingRevision()` (`revisionRound`) with tracked `WritingRevisionRound` state and per-prompt reset — no more blind one-shot evaluator. Format breadth and multi-round (>2) journey coverage still unverified. **28 Nov 2026:** `WritingStructure.kt` adds `WritingStructureCard` (argument planner, cohesion strip, register compare after evaluation only, revision checklist over rubric-v2 dimensions). Rendered from `VisualSessionBeat` for ARGUMENT_MAP beats. **29 Nov 2026:** writing-eval feedback reframed (commit "Üben one-task-one-focus + session-beat compositions + G9 legibility record (29 Nov 2026)"): the collapsed `STRUKTUR- UND FEHLERFEEDBACK · ${c1Score}/100` headline is demoted to a quiet `Bewertung: X/100 · <level>` line (`VisualSessionBeat.kt:1922-1924`), `diagnosticFeedback` leads, and `WritingStructureCard(data = writingStructureFromPrompt(prompt), diagnostic = result)` is now called (`:1785`) — planner + register compare + five-dimension revision checklist; the flat transformations list is removed (same content now renders as `RegisterCompareCard` inside the structure card). The authentic-assessment score headline is demoted the same way (`:1557`). Row stays PARTIAL — no compile, no test run, no device/CI verification (no JDK/SDK in this workspace; CI minutes exhausted). |

## 18 Grammar engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Topic coverage (16 listed) | PARTIAL | Distinct modules now exist for `Adjektivdeklination` and `Verben mit Präpositionen`; the latter covers verb/preposition/case pairings, da-/wo-compounds, and argument use with checkpoints. Deterministic rotation exposes modules within the pillar; `DailySessionLoopMilestoneTest` checks both topics and module rotation. Full editorial coverage and application of all 16 listed topics across the curriculum remain to be audited. **28 Nov 2026:** `GrammarDiagrams.kt` + `SentenceBuilder.kt` add `SentenceDiagram` (colour-coded roles from `grammarRoleColor`, clause brackets, verb-position markers), `ClauseStructure` (main/subordinate/relative, Passiv + Konjunktiv I/II markers), `TransformationCompare` (Aktiv→Passiv, Indikativ→Konjunktiv II, word-order moves, triple-highlighted changes) and interactive `SentenceBuilder` (tap-to-build, per-slot feedback, `rememberSaveable`, TalkBack semantics, no infinite animations); 16 §18.1 topics as `GrammarTopic`; 12 tests. GRAMMAR_DIAGRAM beats render via the existing deck/`VisualMemoryCard`. |
| Visual learning cycle RECOGNIZE→…→RETRIEVE | VERIFIED (pilot) | Diagrams, transformations, color roles green in screenshots/frames. |

## 19 Discussion engine / 20 Situational simulation
| Requirement | Status | Evidence / note |
|---|---|---|
| Argumentation competence set; multi-perspective topics | PARTIAL | `DiscussionEngine` provides curated topics and argument moves and is wired in `SpeakHomeScreen`; full competence coverage and learner-outcome validation remain open. **28 Nov 2026 eight-track audit:** Discussion is the thinnest track — no own visual, progression, or feedback. All 8 tracks PARTIAL; none meets its spec outright. **28 Nov 2026 completion run:** Discussion now has its own visual (`DiscussionMapCard`), progression (`DiscussionProgress` + `discussionDone` flag) and discussion-specific feedback (`DiscussionFeedbackEvaluator`), all in `960cffb5`, rendered from `SpeakHomeScreen`'s DiscussionCard (`a135d823`) and stamped as `DISCUSSION_MAP` on beats carrying a topic (`a8f380f2`) — no producer sets a topic today, so the stamp stays dormant. The 'thinnest track' note above is superseded for visual/progression/feedback; the row stays PARTIAL (competence coverage and learner-outcome validation remain open). **28 Nov 2026 complete-all-10 run:** the stamp is no longer dormant — `DiscussionBeatProducer` (`90e6a314`) sets topics from the curated engine and the stamp fires; `DiagnosticController` threads stored completed ids and the DiscussionCard persists turns via Room v25 (`674153fe`). The 'no producer' sentence above is superseded; the row stays PARTIAL (competence coverage and learner-outcome validation remain open). **28 Nov 2026 pre-device pass:** firing evidence (`1c913d41`): the producer offers the discussion beat in 100% of sessions by construction, but as an ordinary EVPM candidate (17.8 vs 20–28) it is predicted to be selected ~0% in rich sessions — a guaranteed Discussion slot now swaps it in for the lowest-EVPM non-urgent beat (only when topSelected.size >= 4); no EVPM weight changed. New `DiscussionProducerFiringTest` (7 tests, 216-session set) measures rates in CI; the rich-session effect is NOT verified by that test (sparse fixtures already make the cut) — rich-fixture extension is the follow-up. Competence coverage mapped in `docs/qa/track-competence-coverage-2026-11-28.md` (`2d44fcc9`). Row stays PARTIAL. **29 Nov 2026 (P6, commit "Sprechen as a conversation + exam/placement redesign + G15 fixture (29 Nov 2026)"):** G15 rich fixture landed: `DiscussionProducerFiringTest` gains `RICH_SESSION_SET` — 30 sessions (goals 15/25/35/45/60 × offsets 0–2 × OPTIMAL/FATIGUED), each with a personalised exercise, repo unit, 3 SRS cards, media + listening + writing missions (`DiscussionProducerFiringTest.kt:405-419`) — and 4 new tests (:633 offer 100%, :644 rank-below-cut on base EVPM, :668 `DISCUSSION_MAP` stamp on offered/selected beats, :690 select rate MEASURED via println, not asserted). The „rich-fixture extension is the follow-up‘ sentence above is now done as code; the rich-session effect of the guaranteed slot is still UNMEASURED — the fixture is unrun (no JDK/SDK here, CI minutes used up), no select rate claimed, and the guarantee can still be defeated downstream (`applyPhaseBudgets`/`JourneyComposer`). DiscussionCard shell only: topic title as a large Spectral situation headline (`SpeakHomeScreen.kt:764`); the map's `%` feedback head lives in `DiscussionMap.kt`, outside this lane — NOT done. Row stays PARTIAL. |
| Scenario structure with dynamic characters | PARTIAL | `SimulationEngine` provides curated scenarios/turn scripts; AI generation has curated fallback. Dynamic adaptation and full device interaction are not yet verified. |

## 21 Visual learning system
| Requirement | Status | Evidence / note |
|---|---|---|
| Visual formats incl. diagrams/transformations | VERIFIED (pilot) | See §18. **28 Nov 2026:** full visual-learning library landed (`ui.components.visuallearning`: GrammarDiagrams, SentenceBuilder, VocabularyMaps, ReadingStructure, ListeningSupport, WritingStructure, SpeakingScaffold; 60 tests) + generator stamping + `VisualSessionBeat` rendering (commits `3f4e0650`, `023b18ba`, `50effa6b`, `9e1eaeb9`). CI is the arbiter; no rendered-screen inspection in this workspace. **28 Nov 2026 completion run:** the wiring gap is closed for the components with sources — SEMANTIC_MAP beats render `SemanticMap`/`CollocationWeb`/`WordFormation` from the deck's real cards and ARGUMENT_MAP beats render `ArgumentMap`/`TextStructure` from the passage text (`a135d823`); DISCUSSION_MAP beats render `DiscussionMapCard` when a topic is carried (`a8f380f2`). **29 Nov 2026:** session-beat feedback is now a lesson, not a verdict (`VisualSessionBeat.kt`, commit "Üben one-task-one-focus + session-beat compositions + G9 legibility record (29 Nov 2026)"): the three `InteractiveExercise` call sites (`:1158,2273,2796`) frame correct as `Warum das stimmt` + explanation and incorrect as `Nicht ganz · Richtig ist: …` + explanation, with letter prefixes and a first-letter scaffold after a wrong pick; loading spinners become `DsSkeletonLine` skeletons (`:1581-1582,1866-1868`); task sentences render in Spectral `DsArticleTitle`. Row status unchanged — no compile, no test run, no device/CI verification (no JDK/SDK in this workspace; CI minutes exhausted). |
| One concept per visual, editorial quality | PARTIAL (26 Nov structural sweep) | All 46 repo decks have three ordered teaching steps, six context transforms, a prompted micro-check, a clause puzzle and a before/diagnosis/after transformation. A blank visual prompt was fixed and a structural test added. The global conceptual, linguistic and rendered-screen quality bar is not teacher/device signed off. |

## 22 AI coach
| Requirement | Status | Evidence / note |
|---|---|---|
| Feedback hierarchy; no artificial praise; errors vs preferences; follow-ups | PARTIAL (26 Nov follow-up) | Writing evaluation now uses rubric v2 with an explicit naturalness dimension, and the Socratic tutor prompt separates genuine errors from valid stylistic alternatives and limits claims to the submitted sample. The 110-case evaluation set remains unreviewed by independent teachers; prompt/output accuracy is not validated. **29 Nov 2026 (P6, commit "Sprechen as a conversation + exam/placement redesign + G15 fixture (29 Nov 2026)"):** `AiTrainingScreen` redesigned to one-task-one-focus: the drill prompt is the centrepiece (Spectral `titleLarge`), the session tally is a quiet `Aufgabe X/Y` line with the · N richtig count removed (`AiTrainingScreen.kt:104`); the post-submit explanation is labelled `WARUM DAS STIMMT` (:147); the Socratic coach's single current turn renders under `DIE FRAGE DES COACHS` (:182,190) with a `Deine Antwort …` placeholder and an `Antworten` button. `TutorStreamUiState` holds a single current turn — no turn history / chat wall existed to delete. The button-text change is a test risk; CI is the arbiter. Code read only — no compile/test/device. Row stays PARTIAL. |
| German output, labeled AI content | IMPLEMENTED | "KI-generiert" badge preserved; German strings audit fixed remaining English errors. |

## 23 Adaptive learner model
| Requirement | Status | Evidence / note |
|---|---|---|
| Profile + skills + evidence tracking; adaptation of content/difficulty/review | PARTIAL | Adaptive session queue exists and behaved correctly tonight; full model NOT ASSESSED. |
| Mastery requires repeated evidence across contexts | PARTIAL (26 Nov follow-up) | `DiagnosticController` now passes separate scored task observations into `CoachDebriefEngine`; a single observation no longer creates persistent weakness/mastery actions. Two or more observations in one skill, or an explicit recurring flag from comparable prior evidence, are required for stable planning. This is a threshold safeguard, not yet a full multi-week cross-context validation. |

## 24 Progress system
| Requirement | Status | Evidence / note |
|---|---|---|
| Skills dashboard (10 dimensions) | IMPLEMENTED | Coach Lernprofil (`CoachHubScreen.kt:202-240`) renders all ten `C1SkillDomain` dimensions (`C1Models.kt:63-73`) with evidence line, confidence and training line (`SessionPriorityPlanner.evidenceLineDe`/`trainingLineDe`); unrated dimensions are named, never zero-filled. Pinned by `LernprofilEvidenceTest` (6 tests, incl. the ten-dimension check at :137) and `SessionPriorityPlannerTest` (13 tests). Fortschritt (`FortschrittScreen.kt`) adds weekly per-skill bars and `CurriculumCoverageMeter` (:160). Physical-device presentation remains unverified. **29 Nov 2026:** `FortschrittScreen` redesign — header `auroraWash` and the `MiniRing` composable deleted; the level leads in words and the weighted-overall % is no longer shown separately (it duplicated the per-skill bars); weekly per-skill bars and `CurriculumCoverageMeter` (`:149`) unchanged. Row status unchanged; no compile/test/device/CI. |
| Insights: strengths/weaknesses/trends/recommendations | IMPLEMENTED (25 Nov, code/tests) | `ProgressionReportEngine` provides confidence-weighted weekly buckets, an R² noise gate, an evidence-based focus, and thin-data caveats; `ProgressionReportMapper` and the windowed DAO feed `ProfileScreen.ProgressionCard`. `LearningInsightEngine` also feeds a separate insight card on Fortschritt. Pinned by 7 engine and 4 mapper tests; physical-device presentation remains unverified. |
| Never invent proficiency percentages | PLANNED AUDIT | Current progress displays not yet audited against this rule. |

## 25 Profile / 26 Brand
| Requirement | Status | Evidence / note |
|---|---|---|
| Learning profile + full settings list | PARTIAL | Instinct, 23 Nov 2026 16:33 Berlin, correcting stale status after 499b095: exposed/persisted controls retained. Feedback intensity now changes request instructions; speaking focus/formats reorder optional practice without breaking connected lessons; cadence filters early optional review only, never overdue/weak vocabulary. Independent compile and full local suite passed at 499b095 (403 total / 368 pass / 35 skipped); native motion component render inspected. Owner decision (26 Nov 2026): the app-level reduced-motion preference was removed and animations now use standard timings. Save-recordings behavior, text-scaling control and end-to-end/device/live-AI proof remain open. This is not full §25.2 completion. See docs/changes/2026-11-23-instinct.md. |
| Ä logo rules; theme-accent umlaut; consistent body | PARTIAL | **28 Nov 2026 (worker B, live code @ `a1a4e36c`):** §26.2 is implemented in the launcher icon and **not** as an in-app mark. `app/src/main/res/drawable/ic_launcher_foreground.xml` (SHA `df549725`) layers one shared letter (`@drawable/ic_launcher_mark_letter`, "Approved folded-ribbon letter (raster, exact)") under one themed dots layer (`@drawable/ic_launcher_mark_dots_default`), inset 40dp into the adaptive safe zone; the three themed foregrounds (`ic_launcher_theme_{safran,zinnober,lagune}_foreground.xml`) reuse the **same** letter layer and swap only the dots — the body is never distorted, replaced or re-proportioned by a theme change. Default dots are two #D5FF55 circles (`ic_launcher_mark_dots_default.xml`, SHA `02ae3455`). Per-theme icons switch via `AndroidManifest.xml` activity-aliases (`.IconDefault`, `.IconZinnober`, …) driven by `ui/theme/ThemeAppIcon.kt` (`setComponentEnabledSetting`, `DONT_KILL_APP`, exactly one alias enabled); `MainViewModel` keeps the themed icon **off by default** (`themeIconEnabled = false`, Standard icon). Splash uses the default icon (`res/values-v31/themes.xml`: `windowSplashScreenAnimatedIcon` `@mipmap/ic_launcher` on `#050607`). Pinned only by `LauncherIconRenderTest.renderAllLauncherIcons()` (gated on `BEAT_SCREENSHOTS`, unrun here). Gaps: (1) default dots are lime #D5FF55 while the in-app default accent is amber #E8A33D — the default icon's umlaut does **not** match the in-app default accent; (2) themed icons are opt-in, so most installs show lime dots regardless of accent; (3) no in-app Ä mark exists — repo search for `ic_launcher` (19 hits @ HEAD) returns only res/mipmap, res/drawable, the manifest and the render test, no Compose usage, and no `AppLogo`/`BrandMark` component exists; (4) §26.1 legibility at small sizes / recognisability is unverified — no rendered icon was inspected here and no device pass has run. "Consistent body" (body text) is carried by the §27 typography row (PARTIAL), not this row. |

## 27 Visual design system
| Requirement | Status | Evidence / note |
|---|---|---|
| Dark palette #101214 / #D5FF55 etc. | VERIFIED | Obsidian/editorial-white/lime system in use; frames inspected. |
| Light palette | DESCOPED | Owner decision 25 Nov restores dark-only; §47.13 is descoped. The 24 Nov implementation note is historical, not the current requirement. |
| Typography Manrope/Inter + serif | PARTIAL | Spectral serif in use; UI family mapping NOT ASSESSED. |
| Spacing/radius/shadow/icon/button/card/animation tokens | PARTIAL | Design system exists; token audit not done. **28 Nov 2026 design-system audit:** `AppShapes` (12/18/24/30dp) was dead — zero references outside its definition; removed in `5f6bd501` (live shapes are `VibeVisualStyle` 8/12/16/22dp). Remaining inconsistencies found, not fixed: 17 literal corner radii (pills 99dp vs 999dp), 18 hard-coded colours outside theme, 9 ad-hoc font-size overrides. **28 Nov 2026 completion run:** 51 radii tokenised across 9 files, colours tokenised where a token exists, 1 of 9 font-size overrides tokenised (`a135d823`); 67 radii literals remain with no token (substituting the nearest would change the design), pillar/grammar-role palettes are intentional fixed semantic scales, 8 font-size overrides have no exact token. The row stays PARTIAL (token audit not done). **28 Nov 2026 complete-all-10 run:** the token audit is now done — 202 radii literals found live (not 67), 194 tokenised, 4 of 13 font-size overrides tokenised (`674153fe`, 52 files; 8 new radius fields, `DsShape.pill`, 2 type tokens); leftovers are dated one-offs. The row stays PARTIAL (functional device QA and the remaining one-offs are open). |

## 28 Theme system
| Requirement | Status | Evidence / note |
|---|---|---|
| 4 themes (Standard lime, Safran, Zinnober, Lagune), instant, persistent | IMPLEMENTED | Four dark accent themes share layout/typography/structure; ProfileScreen exposes accent selection. `ThemeSwitchDeviceTest` on 25 Nov selected Lagune and confirmed UI settling under 5s; persistence after relaunch and frame-level performance remain unverified. |
| Token-driven accent everywhere; semantic colors distinct | PARTIAL | Accent tokens exist; audit pending. **28 Nov 2026:** Zinnober accent fails WCAG — pill ink 4.24:1, accent-as-text 4.46:1 on canvas / 3.99:1 on card; no ink colour passes on `#D64B45`, so no one-line token fix exists. DEFAULT/Lagune/Safran pass. Needs a design decision. **28 Nov 2026 completion run:** Zinnober revised `#D64B45` → `#F0705F` (`886659c3`) — all four accents now pass AA as text and pill ink (Zinnober pill ink 6.74:1, accent-as-text 6.47:1 canvas / 5.79:1 card / 4.95:1 elevated, tinted DsPill 4.76:1), pinned by `ThemeContrastTest.everyAccentStylePassesAaAsTextAndPillInk()`. The 'needs a design decision' note above is closed by this fix; the row stays PARTIAL (token audit pending). |
| Theme accessibility checks | PARTIAL | Contrast and color-blindness audits are documented; no app-specific reduced-motion option is provided. TalkBack order/labels, touch-target verification and large-font physical-device QA remain open. **28 Nov 2026:** `contentDescription = null` is 21×, not the 30× the audit claimed (7 image nulls genuine gaps, 14 icon nulls correct decorative use); story close button is 36dp (`StoryPlayerScreen.kt:181`); unguarded reduced-motion in `VoiceWaveformVisualizer.kt:91,176`. **28 Nov 2026 completion run:** story close button 36dp → 48dp (`StoryPlayerScreen.kt:190`), reduced-motion guarded in `VoiceWaveformVisualizer.kt` (mic phase loop + pulse ring), `contentDescription = null` re-verified: 0 genuine gaps (7 image nulls are decorative, each with a dated comment; real alt text would need a content-model addition) — the '7 image nulls are genuine gaps' sentence above is superseded. The row stays PARTIAL (TalkBack order/labels, touch-target verification and large-font device QA remain open). **29 Nov 2026 (G9 legibility, commit "Üben one-task-one-focus + session-beat compositions + G9 legibility record (29 Nov 2026)"): no dedicated G9 row exists, so the record is here:** the beat radial scrim's fixed pixels are replaced by size-relative Canvas geometry (`VisualSessionBeat.kt:2684-2688`, `SessionAmbientBackdrop`); the legibility contract is recorded in the new `docs/qa/session-stage-legibility-2026-11-29.md` and as KDoc on `ThemedSessionWrapper.kt:47-51,137-140` (art ≤0.12, 0.92-opaque header surface, scrim 0.00 → 0.15 → 0.35). Correction recorded in that doc: "art ≤0.12 alpha" does not hold repo-wide — `SceneStageMotif` strokes in `ui/ds/SceneStage.kt` draw at 0.16 alpha; open item for that file's owner, not edited here. NOT done: the DiscussionMap % headline demotion lives at `DiscussionMap.kt:297`, outside this lane. Row stays PARTIAL — no compile, no test run, no device/CI verification (no JDK/SDK in this workspace; CI minutes exhausted); pill contrast figures are carried from code comments, not re-measured. |

## 29 Screen-by-screen visuals
| Requirement | Status | Evidence / note |
|---|---|---|
| Per-screen visual requirements (10 screens) | PARTIAL | Home/player/infographic/media inspected on emulator; remaining screens NOT ASSESSED. |

## 30 Content quality
| Requirement | Status | Evidence / note |
|---|---|---|
| Linguistic validation of all content | PARTIAL | The current mapped corpus has 46 units. The per-unit quality audit has 46 entries, but all seven dimensions for every unit remain `unverified`/`pending`; the earlier 35-unit semantic audit is not a sign-off for the current corpus. Grammar, naturalness, redundancy, difficulty, task-answer integrity and pedagogical value still require unit-by-unit editorial review. |
| Exercise validation (clear instructions, valid answers, difficulty) | PARTIAL | Source/transcript grounding checks and structural tests exist. They do not establish linguistic accuracy or difficulty calibration for all 46 units; current per-unit answer integrity and difficulty statuses remain unverified. |
| No fake links/transcripts/B1-as-C1/filler | PARTIAL | Reviewed-source provenance is recorded and, as of the 26 Nov check, all 46/46 lesson entries have a verified direct audio URL and transcript-derived key terms; the corpus has still not had a fresh full authenticity/level audit. |

## 31 Notifications
| Requirement | Status | Evidence / note |
|---|---|---|
| User-controlled notifications, quiet hours, no manipulation | IMPLEMENTED | 23 Nov implementation pass: `LearningReminderWorker` + `LearningReminderScheduler` (WorkManager periodic), enable/hour toggles, editable quiet-hours start/end in Profile, startup schedule reconcile, and a `POST_NOTIFICATIONS` settings gate before enabling. Copy is pressure-free ("Ohne Druck, in deinem Tempo"). Device delivery not yet verified. |

## 32–35 Technology, architecture, session engine, data model
| Requirement | Status | Evidence / note |
|---|---|---|
| Kotlin/Compose/M3/MVVM/Coroutines/Flow/Room | VERIFIED | Codebase stack; builds green. |
| Hilt, Navigation Compose, DataStore, Media3, WorkManager, Retrofit/OkHttp | PARTIAL | 23 Nov implementation pass: **Hilt 2.60.1 added** (`GermanC1App` @HiltAndroidApp, `di/AppModule` provides AppDatabase, MainViewModel @HiltViewModel, MainActivity @AndroidEntryPoint); **WorkManager added** for reminders. Navigation Compose 2.8.9 + OkHttp in use. **DataStore 1.1.7 added (23 Nov 2026 pass): all user preferences migrated to DataStore** (`data/settings/AppPreferenceStores.kt`: content/commander/onboarding/session/reader/drafts stores, each with automatic SharedPreferences migration; `gemini_credentials` stays on SharedPreferences by design — Keystore-backed, synchronous callers per §38). Media3/Retrofit remain descoped (OkHttp is the HTTP client; MediaPlayer+MediaCodec retained for PCM-level VAD/ASR/waveform) — owner decision if spec is strict. |
| Session/Flow/Activity controller split; idempotent completion; validated transitions | PARTIAL | `SessionController` is wired and interruption behavior is unit-tested. `FlowController`/`ActivityController` were removed as unused stubs on 25 Nov; some transition/lifecycle logic remains in `SessionPlayerScreen`. |
| Data model entities as specified | PARTIAL | Room relations (`LessonWithStages`, `AssetWithUsages`, `AdaptiveTaskWithChildren`) and transactional DAO methods exist; foreign-key constraints remain deferred and migration/device behavior is not verified. |
| UI renders state, no business logic in UI | PARTIAL | Selected state/evidence decisions are in domain engines, but session and presentation-stage logic remains in `SessionPlayerScreen`/`VisualSessionBeat`; this is not fully achieved. |

## 36 AI architecture
| Requirement | Status | Evidence / note |
|---|---|---|
| Provider abstraction, model-per-task, retries, rate limits, cost tracking, timeouts | IMPLEMENTED | 23 Nov P2 pass: `ai/AIProvider.kt` gains **429 rate-limit handling** (Retry-After parsing, capped backoff), **structured-output validation** hook on `AIRequest.validate` (failed validation is retried, not accepted), and **multi-provider routing** via `AIProviderRegistry` (`providerId` on `AIRequest`, default "gemini"). Covered by `AIProviderTest` (5 tests). **UPDATED 26 Nov 2026:** `AINetworkConditionTest` (8 tests, mocked transport) pins the §5.4 network-condition contract: blank output rejected + retried, malformed output failing validation retried then exhausted as `IOException`, Retry-After hint honoured (virtual-time asserted) and capped at 8 s, rate-limit exhaustion surfaces the 429, timeout exhaustion surfaces as `IOException` naming attempts (never a cancellation). Live-call sanity probes against the real endpoint remain a separate manual pass. Additional providers still need to be registered. |
| AI evaluation dataset reviewed (QA plan §5.1–5.3) | PARTIAL | 27 Nov 2026 AI consistency review: 107/110 benchmark cases were `ai-reviewed`; 3 were `contested` (writing-008 and reading-004/011). **28 Nov 2026:** the 3 contested cases were resolved to PASS from their recorded AI review notes (`3ce0aa4`); all 110/110 benchmark cases are now `ai-reviewed` (`docs/qa/ai-evaluation-cases.json` `reviewStatusCounts`). Ten objectively contradictory expected verdicts were corrected and grammar-011's malformed learner answer was repaired. The 12 golden seed cases remain AI-reviewed. No case has independent teacher sign-off and no blind live-model run is recorded; `C1ContentExpansionIntegrityTest` guards review labels/counts. |
| TTS request/response contract | VERIFIED (bounded runtime) | One owner-key runtime probe returned valid German WAV audio; model fallback exists. Repeated reliability and the complete conversational playback loop remain unverified on a real device (§16/§40). |
| Validation of AI outputs | PARTIAL | Structured parsing + error surfacing exist; systematic validation NOT ASSESSED. |
| Failure handling preserves progress | VERIFIED (one instance) | Story silent-stall fixed; systematic audit pending. |
| No secret keys in APK; secure backend for keys | PARTIAL / OWNER DECISION | Test install carries no key; user's key encrypted on device only. Backend key holding needs research + owner approval; not started. |

## 37 Offline
| Requirement | Status | Evidence / note |
|---|---|---|
| Offline reading/vocab/reviews/history/settings | PARTIAL | 23 Nov depth pass: Room v19 `cached_article_bodies` + `CachedArticleDao` + `loadWithCache` now cache fetched article bodies for offline reading with an "Offline gespeichert" badge; `ConnectivityMonitor` flow shows a non-blocking global offline banner. Room + bundled curriculum + SRS + grammar + saved words + settings + podcast cache work offline; AI/media fail honestly. Gap: systematic cancellation/retry audit. Scope note: spec requires reading/vocab/reviews/grammar/history — not audio/video downloads. |
| Recovery/persistence/migrations/cancellation/retry/no silent failures | PARTIAL | Persistence verified; migrations exist; silent-failure audit found+fixed one instance. |

## 38 Privacy
| Requirement | Status | Evidence / note |
|---|---|---|
| Recording consent, data deletion, transparency, no undisclosed tracking | PARTIAL | 23 Nov P2 pass: explicit, revocable voice-recording consent added — `MainViewModel.voiceRecordingConsent` (persisted), Profile toggle (§38), and a consent gate in `LiveVoiceRoleplayDeck` (dialog) + `VoiceWaveformVisualizer`/`SentenceShadowingDeck` (gate before mic permission). `deleteAllLearnerData` path exists; no analytics/tracking SDK found. Recording-consent state is per-device prefs, not yet in the data-deletion path. |

## 39 Performance
| Requirement | Status | Evidence / note |
|---|---|---|
| Cold start <2s, smooth scroll, instant theme switch, low memory | PARTIAL | 23 Nov P2 pass: cold start measured on emulator `german-c1-api35` = 3.5 s (TotalTime 3501 ms); skeleton shows immediately while controlState loads. Target <2 s is for real devices; emulator cold start is 2–5 s typical. Scroll/theme-switch/frame-stats not yet measured (`docs/qa/performance-measurement.md`). |

## 40 Testing strategy
| Requirement | Status | Evidence / note |
|---|---|---|
| Unit tests (engine, SRS, state, validation, theme) | VERIFIED (scope: current suites) | 25 Nov 2026 worktree: `:app:testDebugUnitTest` — 654 tests, 0 failures/errors, 46 skipped; `:app:lintDebug` passed with 59 warnings. **UPDATED 26 Nov 2026:** new `SessionJourneyAuditTest` (QA plan §4, JVM-checkable part) drives the real `StintSequenceOptimizer` → journey queue across 3 learner profiles × 4 durations (15/25/35/45 min) × 3 stint rotations (36 queues) and asserts: every surviving phase carries real positive-minute activities, phase dependencies hold, flexible (non-mandatory) activities respect the requested duration — overshoot comes only from each phase's mandatory first beat (`applyPhaseBudgets` keeps it so the phase stays represented), no duplicate beats, and interruption/resume via `SessionResumePlanner` keeps completed work, resumes at the next beat, and starts fresh on a stale signature or a new day. The on-device "is the journey fun/natural" audit remains separate. |
| Integration tests (DB, repo, AI, session, audio, nav, persistence) | PARTIAL | 25 Nov physical-device run: 9/9 instrumented tests passed on a Galaxy S23 Ultra (SM-S918B, Android 17/API 37), covering in-memory DAO paths, live podcast streaming and controls, synthetic cached-audio/transcript UI, speaking-surface rendering, theme recomposition, and weakness-review UI. On-disk migrations, live AI, real Whisper, and the full persistence journey remain unverified. |
| UI/E2E (first-run→session→interrupt→resume→review→recover) | PARTIAL | Physical smoke covers Üben navigation, speaking cards, theme recomposition, and seeded weakness-review rendering. It does not cover first-run, a complete scored session, interruption/resume, or recovery. |
| Real-device testing (audio, voice, media, performance, permissions) | PARTIAL | Authorized physical-device evidence recorded 25 Nov 2026: live podcast progress, seek/speed/segment controls, workflow quiz reporting, and bounded UI probes passed on SM-S918B/Android 17/API 37. Voice/microphone permissions, audible output, performance targets, offline handling, and accessibility remain pending; see `device-checklist.md`. |

## 41 Progressive personalization & diagnostic system (revised per owner decision 23 Nov; section rewrite by Instinct, 23 Nov 2026)
| Requirement | Status | Evidence / note |
|---|---|---|
| No mandatory onboarding questionnaire/entry wizard | IMPLEMENTED | Owner decision 23 Nov replaced §41; code audit 23 Nov found no entry wizard — matches the revised requirement. |
| Diagnostic engine retained, baseline via progressive assessment | IMPLEMENTED | DiagnosticController + s0-diagnose content exist; owner decision keeps them. Depth of progressive integration into early sessions unverified. |
| Profile built progressively from evidence; manual adjust via Settings | PARTIAL | Bayesian learner model + Settings exist; full progressive-population coverage unverified. |

## 42 Gamification
| Requirement | Status | Evidence / note |
|---|---|---|
| Minimal learning-focused only; no XP/coins/leaderboards/guilt | PARTIAL | Streak display exists; code audit 23 Nov found no XP/coins/leaderboard mechanisms (rule respected in code so far); guilt-pattern audit pending. |

## 43–44 Roadmap, MVP priorities
| Requirement | Status | Evidence / note |
|---|---|---|
| Build vertically; complete experiences over many shallow screens | ADOPTED | Work order follows this; see the owner-facing checklist File. |

## 45 Definition of Done
| Requirement | Status | Evidence / note |
|---|---|---|
| Feature complete = interaction+nav+state+persistence+loading+error+empty+content+AI validation+theme+a11y+tests+no regressions+device where relevant | ADOPTED | Applied to statuses from 23 Nov onward; retrofit across features pending. |
| Placeholders never reported as complete | ADOPTED | Reporting rule in force (evidence-bounded statuses). |

## 46 Final product experience
Vision statement; realized through the sections above. No separate implementation claim.

## 48 Feature review work order (owner 24 Nov 2026 — see docs/changes/2026-11-24-feature-review.md)
| Accepted priority | Status | Evidence / note |
|---|---|---|
| 1 Source-teaching visuals: diagram must teach the actual source, not decorate | IMPLEMENTED | 24 Nov 2026 (Instinct): `SourceInsightExtractor` + `SourceInsightVisual` render labelled nodes from the real source title, source role and objective (plus verbatim first body sentence when available), with provenance and a strict no-context gate. Wired into `AdaptiveProductionPracticeCard` ahead of the generic genre template; existing genre tests untouched. 4 unit tests. |
| 2 Native podcast segments for listen → record → compare | IMPLEMENTED | 24 Nov 2026 (Instinct): `NativeShadowingCard` fetches the real RSS episode + publisher/local transcript cue, plays native MP3 from the cue start, records via the existing recognizer and scores honest text coverage with `ShadowingCoverageScorer`. Added as "Native Folge" mode in `SpeakHomeScreen`; existing TTS deck kept as explicit fallback. No fake waveform similarity claimed. |
| 3 Speaking conversations reuse saved / failed words | IMPLEMENTED | 24 Nov 2026 (Instinct): `SpeakingWordReuse.buildHint` builds a bounded, untrusted-data target list from `controlState.savedVocabularyWords` and unresolved saved-word mistakes (`correctForm`, never the translation); injected via the existing `scenarioContextHint` → `customContextPrompt` → system-instruction seam. 3 unit tests. |
| 4 Controller transparency "You're practising this because…" with evidence | IMPLEMENTED | 24 Nov 2026 (Instinct): inline "Warum diese Empfehlung?" toggle on Heute renders the real `decisionFeed` (EV/min, latency, SRS due, mistakes, rotation) and an in-session "Warum dieser Schritt?" toggle renders the evidence-backed `controllerReason`. Deliberately does NOT render the three hardcoded-English `directive.rationale` branches. |
| 5 Short workplace-themed 5-day mini-paths | IMPLEMENTED | 24 Nov 2026 (Instinct): `ThemedMiniPathCatalog` defines two 5-day paths over existing graded ids (disagree in a meeting, explain a fault); `MiniPathCard` in Coach plan shows DONE/NEXT from existing four-step repo progress and story-arc progress. No new schema, no invented scenarios, no tap-as-completion. 3 unit tests. |
| Later 1 Finish-date estimate (predict completion, not C1 mastery by a date) | IMPLEMENTED | 25 Nov 2026 (Instinct): `FinishDateEstimator` predicts unit completion from dated active-day evidence with explicit `InsufficientData`; `finish_date_estimate_card` in Coach Lernplan states "keine Aussage über dein Sprachniveau oder eine Prüfung". No invented percentage or C1 promise. |
| Later 2 Saved-word collections (group the flat list) | IMPLEMENTED | 25 Nov 2026 (Instinct): `SavedVocabularyGrouping` groups by source / register / practice status via `SegmentedPillMenu` in `SavedWordsCard`; no persistence change, no fake mastery stage, all save/rate/remove behavior preserved. |
| Later 3 Short module checks (real ability, not exam prep) | IMPLEMENTED | 25 Nov 2026 (Instinct): `ModuleCheckEngine` assembles tasks from the module's own slide checkpoint + pillar quiz probes; `ModuleCheckCard` records first-choice answers via existing quiz/checkpoint callbacks, neutral feedback, no Goethe framing, no fake score, no repo-unit step credit. Hosted in Üben. |

## 47 UX & Visual Redesign (owner 24 Nov 2026)
| Requirement | Status | Evidence / note |
|---|---|---|
| §47.1 Five destinations: Heute, Entdecken, Üben, Coach, Profil (Sprechen/Fortschritt replaced) | IMPLEMENTED | 24 Nov 2026 (Instinct): dock labels Üben/Coach with `ROUTE_UBEN`/`ROUTE_COACH` primary destinations; new `UebenHubScreen` and `CoachHubScreen`; old speak/progress routes kept as sub-screens. 25 Nov physical UI tests navigated Üben → spontaneous speaking and rendered the practice surfaces; the other destinations and full navigation-retention behavior were not covered by this run. |
| §47.2–47.3 Editorial Intelligence identity + navigation behavior (scroll retention, persistent bottom nav, hidden in immersive) | PARTIAL | **28 Nov 2026 (worker B, live evidence @ `a1a4e36c`):** the identity half is assessed, the navigation-behavior half is not — the row is PARTIAL, not IMPLEMENTED. Identity: what ships is a coherent dark Editorial Intelligence system (obsidian/graphite/slate surfaces, off-white text, scarce accent — §27 dark-palette row VERIFIED, frames inspected), but it **deviates from §47.2/§27 as written**: serif Spectral, sans Plus Jakarta Sans + Space Grotesk, mono JetBrains Mono (`ui/theme/Type.kt`) vs spec Literata/Manrope/Inter (§27.5), and amber accent `#E8A33D` (`ui/theme/Color.kt`, `primaryAccent`) vs spec acid lime `#D5FF55` (§27.2, §47.2) — re-read live at this HEAD by the coordinator after the 429 cleared (`Color.kt` blob `5fadc9d6`: `primaryAccent = 0xFFE8A33D`; `Type.kt` blob `af9c5f2b`: Spectral editorial serif, owner-picked 22 Nov over Playfair/Lora). The uploaded design reference's warm gold matches the shipped amber, not the spec lime. Audit §7 Q9 (keep the substitution or switch to the spec families) still has no recorded owner answer — the deviation needs owner ratification or a switch; until then the identity is de facto, not spec-conformant. Navigation: the five destinations exist with one dock (§47.1 row IMPLEMENTED: dock labels Üben/Coach, `ROUTE_UBEN`/`ROUTE_COACH`, `UebenHubScreen`/`CoachHubScreen`; 25 Nov physical UI tests navigated Üben → speaking). The §47.3-specific behaviors are now largely evidenced in code (`MainActivity.kt` blob `3d545dd8`): one consistent component (`FloatingDockNavigationBar`, `UiPolishPrimitives.kt`, reused via `NavigationRail` on wide screens with the same `topDestinations`); persistent whenever `!isFocusedSubScreen`; hidden when `isFocusedSubScreen` (route starts with `session` or is `ROUTE_PROFILE`); per-tab state retention via `navigateTop` (`popUpTo(ROUTE_HUB) { saveState = true }`, `launchSingleTop`, `restoreState = true`); selected-tab accent (`selectedFg` on accent) vs muted unselected (`textSecondary`) plus the dock's spring-animated active pill. Still unevidenced within this PARTIAL row: hiding during full reading / recording / coaching detail, dock labels never disappearing, and per-tab scroll-position retention specifically. Do not mark this row IMPLEMENTED until those behaviors are evidenced in code and the identity deviation is ratified. |
| §47.4 Heute editorial dashboard (hero ≈40%, resume, coach insight, review, editorial, weekly) | IMPLEMENTED | 24 Nov 2026 (Instinct): hero + resume + coach insight + review + "Entdecke etwas Neues" editorial strip (≤2 cards) + weekly insight; duration picker aligned to 15/25/35/45/60. |
| §47.5 Entdecken editorial library (categories, 3 content formats, 7 filters, save) | PARTIAL | ExploreScreen has tabs (Magazin/Artikel/Videos/Podcasts/Abgeschlossen), save, study cards, editorial featured block. 25 Nov: added §47.5-backed Thema (sourceTags) and Quelle (sourceName) filter pills (`ExploreScreen.kt`, second filter row). Schwierigkeit/Dauer filters remain unbuildable: GermanLearningResource has no difficulty or duration fields — needs content data before they can exist. **29 Nov 2026:** front page rebuilt as an editorial publication (commit "Redesign Entdecken as an editorial publication (29 Nov 2026)"): featured story / podcast story / video story / "Aus dem Inhalt" quotes / one dated stream list replace the four identical card sections (`ExploreScreen.kt:870,996,1147,1277`); tabs, filters, save and routing unchanged. Reading library rebuilt as a back catalogue in the same push (`ReadingLibraryScreen.kt`: type-led `LibraryMasthead` :264 with real passage/domain counts, aurora plinth deleted; `LibraryEmptyFrame` :700 is now an invitation with a next step; entry/rail/question motion gated on reduced motion). Row stays PARTIAL — no compile, no test run, no device/CI verification (no JDK/SDK in this workspace; CI minutes exhausted). |
| §47.6 Üben practice hub | IMPLEMENTED | `UebenHubScreen`: spontaneous speaking lead + Hören/Lesen/Dialoge/Schreiben/Grammatik categories. Five Robolectric Compose tests verify every destination/back callback, empty and >4 module-list behavior, honest empty-check state, checkpoint/quiz evidence callbacks, and completion (5/5 passed on 26 Nov 2026). **29 Nov 2026:** hub recomposed one-task-one-focus (commit "Üben one-task-one-focus + session-beat compositions + G9 legibility record (29 Nov 2026)"): the `categories.chunked(2)` two-column `DsCard` grid is a single-column list of text-led rows (`UebenHubScreen.kt:218-220`); the first due collocation renders large in Spectral `DsArticleTitle` with example + drill button (`:128,170`); spontaneous speaking is a quiet row; module check is ghost-action rows. All five category testTags kept. Row stays IMPLEMENTED — no compile, no test run, no device/CI verification (no JDK/SDK in this workspace; CI minutes exhausted); the 26 Nov Robolectric result above is not re-run here. |
| §47.7 Coach adaptive intelligence center (Rückblick/Lernprofil/Lernplan/Gespräch) | IMPLEMENTED | `CoachHubScreen`: four sections using real `coachDebrief`, `decisionFeed`, `skillEvidence`, `nextStintPreviewTitles`; no invented assessments. **29 Nov 2026:** RÜCKBLICK rewritten as an editorial summary (`CoachHubScreen.kt:118-135`); KI-Training promo card and content-library count card deleted; Lernprofil/Lernplan/Gespräch unchanged. Row status unchanged; no compile/test/device/CI. |
| §47.8–47.9 Immersive session layouts + debrief ending | IMPLEMENTED | 24 Nov 2026: `ThemedSessionWrapper.SessionHeader` now renders DEINE SESSION + phase label + NN/07 position + profile pill + session objective from beat metadata; duration picker aligned to planner budgets. |
| §47.10 Profil library + settings + 4 style presets | IMPLEMENTED | "Meine Bibliothek" is distinct from settings; four accent presets share the dark-only interface. **29 Nov 2026:** "Meine Bibliothek" photo-tile grid replaced by four quiet `DsGhostAction` rows (`ProfileScreen.kt:213-222`); `ProgressionCard` now names a "Nächster Fokus" (`:1250`) from the lowest-level skill in the report window; credits reader and all legal wording untouched. Row status unchanged; no compile/test/device/CI. |
| §47.11–47.12 Shared components + motion 150–250 ms | PARTIAL | Ds* component system uses standard motion timings; no app-specific reduced-motion option is provided. Full token spec/audit pending. **29 Nov 2026:** `ui/theme/Motion.kt` provides system-scale-based reduced motion (`rememberReducedMotion()` reads animator + transition scales, observes changes, honors power-save; `LocalReducedMotion` app-wide) — the missing piece is an app-level preference (removed by owner decision 26 Nov), not the mechanism. Correction: `RoadmapPathScreen` does not reuse that check; it has its own one-shot animator-scale-only `rememberEditorialMotionEnabled()`. **29 Nov 2026:** `SuccessReward` burst and snap animations are now gated on `LocalReducedMotion`, read once per function (`ui/components/SuccessReward.kt:47`, `:94`); KDoc corrected lime → amber. Row stays PARTIAL. |
| §47.13 Light mode (warm paper/ivory/charcoal, Dark/Light/System) | DESCOPED | Owner decision 25 Nov 2026 restores dark-only. The 24 Nov implementation is not a product requirement; see `docs/MASTER-SPEC.md` and `docs/README.md`. |
| §47.14–47.15 Density rules, final menu map, 5-phase roadmap | ADOPTED | Requirements recorded; execution sequencing pending. |

---
Prepared 23 November 2026; reconciled 25 November 2026. This document rates only what it names; "NOT ASSESSED" means
exactly that. Update rule: a status changes only with the proof named in the row.

## 2026-11-26 — Seven-stage session composer and playable-duration reconciliation

**Implementation status: source updated on PR #3; tests are authored but not yet executed on this head. Do not read this entry as a passing build.**

- `AuthenticLessonEngine`: compose Discover → Input → Language → Listen → Produce → Refine → Retain from one source mission. Every stage has its own content/task and ordered persisted stage identity.
- Eligibility uses `ContentTrustGate` and requires verified audio provenance, a non-empty transcript of at least 80 words, comprehension probes, two distinct collocations and a production prompt. A missing eligible mission is not replaced with synthetic phase labels.
- Duration depth responds to the selected 5–60-minute target by varying transcript excerpt, collocations, comprehension probes, audio replays and output depth. `SessionActivityDurationEstimator` calculates configured work in seconds. This is not measured elapsed learner time.
- `AuthenticLessonQueuePolicy` preserves a contiguous sequence of whole activities. It selects only those that fit; later persisted stages resume on the next entry. The UI shows available estimated minutes and phase coverage against the target.
- `DiagnosticController` prevents Refine from appearing before scored Produce evidence, injects the learner's response and coach feedback into the revision task, and projects Retain without the source or earlier answers.
- Legacy three-stage records map completed reading → Input, production → Produce and collocation precision → Language during transactional seven-stage migration. Completed evidence is retained under its original observation identity.
- Tests added/updated: `AuthenticLessonEngineTest`, `AuthenticLessonGeneratorTest`, `AuthenticLessonPersistenceTest`, `AuthenticLessonQueuePolicyTest`, `SessionActivityDurationEstimatorTest`, `SessionInterruptionTest`, `DailySessionPlannerTest`.
- Open verification: compile and execute the tests on this head, inspect the real repository mission eligibility result, verify AI generation/review and Compose renderer on device, compare estimates to observed elapsed time, and test database migration/recovery on device. CI must execute steps before this is marked verified.

## 2026-11-26 — Screenshot-test repair after listening-quiz move (Instinct)

- 61a01e9 moved the listening-step quiz into the PodcastPlayerCard "Fragen" workflow tab; BeatCardScreenshotTest pilot flows now open "Fragen" before option taps, pass an audioController in renderPilot/pilotUnitSessionS4Argument so the player composes, and assert the per-question explanation instead of the retired "Richtig/Nicht ganz" labels (workflow quiz locks after first selection, shows the transcript-grounded explanation).

- Content fix (0d4cada, Instinct): c1x-data-percent listening task reworded so it no longer contains the quiz-answer term (integrity test listeningTaskDoesNotGiveAwayItsQuizAnswer passes).

## 2026-11-26 — Expansion units c1x-exp-01..10 integrated (Instinct)

- 10 new units (SWR Kultur "Das Wissen"; pages HTTP 200, audio HTTP 206 audio/mpeg re-verified by integrator 2026-11-26): 45->46 total units/decks/episodes. Readings are original AI text; exp-10 marks its Jan-2023 source and 2021-2023 numbers as historical.
- Answer-balance fixes by integrator: reading-question correctIndex rebalanced to exactly 41/41/41/41 (was spread 9), deck microCheck positions to 16/15/15 (was new-deck skew 1/8/1), new-unit listening-quiz positions spread 10/10 (workflow quiz does not shuffle).
- Count tests updated: unit/deck/passage totals 36->46; microCheck per-position assertion is now a <=1 spread check.

## 2026-11-26 — 24-point upgrade list status (greps over ui/ + MainActivity, this tree)

| # | Point | Status | Proof |
|---|---|---|---|
| 1 | Playable unit dialogues, labelled voices | DONE | `DialogueTtsController.kt`, tests in `6c09751` |
| 2 | Listen → repeat → respond loop | DONE | `VisualSessionBeat.kt` Blindhören/Notizen/Antworten phases, `6c09751` |
| 3 | Speaking/interaction/transfer cards | DONE | `VisualSessionBeat.kt` Sprechen/Interaktion/Transfer cards, `6c09751` |
| 4 | Collocations + active vocab into review, reuse in unfamiliar situations | DONE | `CollocationReviewBuilder.kt` + Üben-hub card (this change, 7 tests) |
| 5 | Mistakes return with fresh attempt | DONE | `ErrorPatternEngine` wired via `DiagnosticController.kt`; `AdaptiveRemediationPlanner` ui-referenced |
| 6 | Missing lesson visuals + generated-content labels | DONE | visual specs per unit; provenance notes in expansion units and curriculum map |
| 7 | German C1 grammar starting profile | IMPLEMENTED (bounded) | `PlacementEngine` + 15-item `c1_placement_bank.json` cover six grammar pillars, 2–3 items each. Calibration requires at least two answers in each pillar. The result is explicitly a grammar-profile index, not a general CEFR level; it does not assess reading, listening, speaking, writing or productive grammar. Unit tests cover score direction, priors, clamps and coverage; latest PR CI has not run. **29 Nov 2026 (P6, commit "Sprechen as a conversation + exam/placement redesign + G15 fixture (29 Nov 2026)"):** `PlacementScreen` redesigned one-question-one-focus: the German prompt is the centrepiece with the pillar as a quiet kicker; the centred `X / 100` headline is deleted and the result now leads with `Dein Startpunkt für Heute` (`PlacementScreen.kt:43`) + a line tying it to Heute's composition, the index demoted to a quiet label (`Orientierungsindex: X / 100 · Keine GER-Gesamteinstufung.`, :51). `PlacementEngine` and the 15-item bank are unchanged — the engine row status is unchanged. Code read only — no compile/test/device. |
| 8 | Learner model | DONE | `LearnerEvidenceEngine` ui-referenced via CoachHubScreen |
| 9 | Adaptive daily plan with reasons | DONE | `StintSequenceOptimizer` + coach decision feed |
| 10 | Targeted reviews when ready, else normal path | DONE | `AdaptiveRemediationPlanner` ui-referenced |
| 11 | Demonstrated abilities vs completion | DONE | `ProficiencyTrendEngine`/`ProgressionReportEngine` in Fortschritt; no invented C1 % |
| 12 | Curriculum map unit↔C1 abilities | DONE | `c1_curriculum_map.json`, `CurriculumCoverageTest` 46/46 |
| 13 | Grammar/function gap fill vs syllabus | DONE | `SkillGapPlanner` wired in `StintSequenceOptimizer`; coverage analyzer reports gaps |
| 14–17 | Reading evidence, difficulty ladder, mediation, workplace scenarios | DONE (depth, 26 Nov) | 10 scenario tracks with categories incl. 4 coworker tracks (`DiscussionSimulationEngine.kt` scenarios: IT-Störung, nicht verstanden, Kaffeeküche, Zeitdruck); free-answer mediation scoring `MediationPracticeEngine.kt` + UI in `SpeakHomeScreen.kt` (11 depth tests in `DepthUpgradeTest.kt`) |
| 18–21 | Free-answer speaking, writing feedback, pronunciation, AI with fallback | DONE (depth, 26 Nov) | 10 discussion topics with 3 perspectives each; quick-reply drill catalog with deterministic scoring (`SimulationEngine.quickReplyDrills` + `checkQuickReply`); targeted phoneme catalog seeds drills from first session (`PronunciationDrillEngine.phonemeCatalog`, `MainViewModel` seeding); existing `WritingFeedbackEngine`+rubric and `GeminiC1Service` fallback chain unchanged |
| 22–24 | Visual polish, recurring characters, delayed recall/transfer | DONE | ui-redesign merged; `StoryAdvancePolicy`; `SavedWordSessionInjection` wired in `StintSequenceOptimizer` |

Update rule: each row names the code path that proves it; on-device visual verification of the new Üben card is still open (no emulator on this machine — see memory `local-emulator-blocked`).

## 2026-11-26 — Depth upgrade rows 14–21 (wired → real training material + free-answer scoring)

- **Scenario tracks (17):** `SimulationEngine.scenarios` grew 2 → 10, each with a `categoryDe`
  track chip. New coworker tracks cover explaining a problem to IT, politely not having
  understood an instruction, coffee-machine small talk and a boundary-setting favour
  (`it_stoerung`, `kollege_nicht_verstanden`, `kaffeekueche_smalltalk`, `kollege_zeitdruck`).
- **Mediation (17):** new `MediationPracticeEngine` scores a learner-written mediation of each
  `MediationScenarioItem`: key-info coverage vs the model reformulation, verbatim-translation
  warning on content-word overlap with the source, recipient-address check, length check;
  free-answer field + feedback checklist wired into the mediation cards in `SpeakHomeScreen.kt`.
- **Free-answer speaking (18):** `DiscussionEngine.topics` grew 4 → 10 (media, health, climate,
  city/country, language/identity, consumption added). New quick-reply drill catalog
  (`SimulationEngine.quickReplyDrills`, 8 coworker situations) scores a spontaneous short reply
  against natural reply stems via `checkQuickReply` (best stem coverage, ≥50 % = pass).
- **Pronunciation (20):** `PronunciationDrillEngine.phonemeCatalog` adds 14 targeted-sound
  drills (ü/ö rounding, ich/ach, uvular + vocalized r, sp/st clusters, -ig/-icht endings) with
  IPA and articulation tips; `catalogDrills`/`mergeCatalog` seed the drill queue from the first
  session without overwriting practiced evidence (`MainViewModel._pronunciationDrills`).
- **Honest boundaries:** mediation/quick-reply scoring is word-coverage based, not a CEFR grade;
  the free-answer mediation input is text-first, voice input goes through the existing speech
  pipeline. Tests: `DepthUpgradeTest` (11 tests).

## 2026-11-27 — Post-merge session-composition repairs (after feat/universal-platform-hardening merge)

- **§7.4 session depth vs duration:** restored the minimum beat-count tier in
  `StintSequenceOptimizer` (≤8 min → 2 beats, ≤12 → 3, ≤18 → 4, ≤28 → 5, ≤38 → 6, else 7), lost
  when the seconds-exact `applyPhaseBudgets` became the single budget authority in the merge.
  Backfill joins a beat only when its phase dependencies are already covered
  (`JourneyComposer.OPTIMIZER_DEPENDENCIES`), so the honest-short-session contract still holds.
  Tests: 5/15/35-minute stint sizes in `ExampleRobolectricTest`.
- **Repair vs consolidation differentiation:** the urgent-beat lift prefers
  `beat_probe_repair_*` (mistake-driven probes carry no `remediationPlan`; their id is the
  marker) and also lifts `ADAPTIVE_PRODUCTION` beats. Tests: `ThreeLearnerProfileAdaptationTest`.
- **§6 speaking-stage evaluation:** the authentic-lesson stage routes through the SPEAKING
  production rubric (`C1AssessmentRubric.productionDimensionsFor`), which requires
  `communication`; the assessment mock now supplies it. Tests: `AuthenticLessonAssessmentTest`.
- **§7.19 debrief requests:** "mehr Sprechen" & co. are explicit learner intent and are now
  guaranteed a queue slot after sequencing (`buildOptimalStint`, both the ordinary and the
  connected-lesson-journey path; journeys insert after the Produce stage). Reason: the EV bonus
  (MAX_BONUS = 2.5) cannot overcome the ~26 EV/m candidate spread, and journey queues contain
  no adaptive beats to boost.
- **Test repair per spec:** `CoachFeedbackPlanImpactTest` no longer requires a speaking beat in
  every baseline session (contradicted MASTER-SPEC §7.3 "must not force all activities into
  every session"); it asserts the request introduces or promotes a speaking beat instead.
- **Verification:** `./gradlew :app:testDebugUnitTest --rerun-tasks` — 148 classes, 816 tests,
  0 failures, 0 errors.

## 2026-11-27 — Challenge-gate bypass fix + repair-mode recalibration (Instinct)

- **Tier challenge gate:** `computeBayesian3PlUpdate`'s `else -> targetTier` fallback let one
  correct answer jump two tiers (2 → 4) below the 3-streak requirement, and could demote a
  learner on a correct answer; the scored-evidence tier path (`DiagnosticController`) had no
  gate at all. Both paths now route through `PsychometricMathEngine.gateTierMovement`
  (streak ≥ 3 to promote, one tier max, no demotion on correct, ≤ one-tier drop on wrong).
  Response speed is not an input to the gate.
- **Repair recalibration (`StrategyModePolicy`):** entry is accuracy-led (window < 0.60) with
  a two-signal mistake-list trigger (window < `ACCURACY_REPAIR_VETO` = 0.75 AND mastery <
  `MASTERY_REPAIR_CEILING` = 72). Recovery: empty ledger earns 2 points/evaluation,
  strong accuracy 1, mid-band holds; exit still needs 3 points (LEAVE_REPAIR_SESSIONS), so
  persistence is kept. After 8 unrecovered evaluations `requiresReassessment` flags the plan
  for difficulty/support re-grading instead of trapping the learner in the same loop.
- **Diagnostics:** every evaluation persists a `STRATEGY_MODE_EVALUATION` decision record
  (mastery, observed accuracy, window, unresolved mistakes, repair/sprint requests,
  requiresReassessment) — the evidence base required before touching mastery or
  `EXAM_SPRINT` thresholds, which are deliberately unchanged in this pass.
- **Simulations extended to the AI/scored-evidence path:** `scoredEvidencePathClimbsGatedAndReachesExamSprint`
  drives 40 scored sessions (no quiz answers) through `updateFromScoredEvidence` →
  `gateTierMovement` and asserts gated climbing + EXAM_SPRINT arrival;
  `highAccuracyLearnersSpendNoSessionsInRepair` guards the 83-95% profiles (4 × 5 seeds × 40
  sessions) against whole-plan repair.
- **Persistence:** Room schema 22 → 23 (`repairStuckSessions`), `MIGRATION_22_23`.
- **Tests:** new `TierGateRegressionTest` (streaks 0-3, high-mastery/no-streak, speed
  invariance, one-tier cap, scored grid); `StrategyModePolicyTest` updated to the
  recalibrated semantics + 5 new cases.

### 27 Nov 2026 — §47.7 Coach hub gaps closed

- **Lernprofil (spec: "what the coach knows → evidence → confidence → what is being trained",
  ten dimensions):** `CoachHubScreen` renders all four parts per dimension through
  `SessionPriorityPlanner.evidenceLineDe` / `trainingLineDe`; `C1SkillDomain.COLLOCATIONS`
  supplies the tenth dimension. Unrated dimensions are named, never zero-filled.
- **Lernplan (spec: "priorities for the next 3 sessions — flexible priorities, not fixed
  appointments"):** `SessionPriorityPlanner.nextThree` builds exactly three priorities from
  evidence; five-day paths are labelled "THEMENPFADE" and no longer sit under the plan heading.
- **Coach priority (spec: priority with "Warum das wichtig ist"):** `SessionPriorityPlanner
  .currentPriority` feeds the Gespräch card's "WARUM DAS WICHTIG IST" block.
- **Tests:** `SessionPriorityPlannerTest` (13), `LernprofilEvidenceTest` (6); full suite
  154 classes / 912 tests / 0 failures / 0 errors.
