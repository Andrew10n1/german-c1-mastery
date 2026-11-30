# Sonare — German C1 Mastery

**Sonare** (Latin: "to sound, to ring out") is the brand for all languages; German C1 is the first product under it. An immersive, visual-first Android app for advanced German (C1) mastery — controller-driven adaptive sessions, an editorial reading and listening experience, and an AI coach that teaches from real evidence.

The governing product spec is the **experience direction** ([`docs/design/experience-direction-2026-11-29.md`](docs/design/experience-direction-2026-11-29.md)): ten experiences — Today, Discover, Reading, Listen, Train, Speak, Write, Coach, Profile — under one quiet navigation. The master specification ([`docs/MASTER-SPEC.md`](docs/MASTER-SPEC.md)) is the requirements baseline; [traceability](docs/qa/master-spec-traceability.md) records verified implementation status.

Four primary destinations: **Heute · Entdecken · Studio · Bibliothek**. Coach, progress, profile and settings are contextual destinations, not competing tabs. Reading, listening, speaking and writing open from Studio; saved material lives in Bibliothek.

## Current status (30 Nov 2026)

**Current branch:** `main`. The current shell has four destinations: Heute, Entdecken, Studio and Bibliothek. Coach and Profil are reached contextually from Heute; practice routes remain under Studio.

**Sonare identity:** lowercase Sonare wordmark, the original flowing sound mark, Obsidian `#111214`, Graphite `#252528`, Editorial Paper `#EEE9DF`, Antique Gold `#D2A452`, Spectral + Plus Jakarta Sans + Space Grotesk. Paper remains a reading surface, not a second app-wide theme.

**Experience changes on 30 Nov:** one-time welcome introduction (no questionnaire), separate Studio compositions, source-backed Bibliothek, placement redesign, exam-entry redesign, Premium page aligned to the actual exam entitlement, and reduced decorative glow/shimmer in primary actions. The existing learning engines and billing offers remain the data and action sources.

**Verification status:** the latest Android CI attempts on the self-hosted runner fail during the “Use Android Studio SDK and Java 17” setup step. Gradle, unit tests and Android test compilation are skipped, so there is no new compile result. No current device screenshot review has been completed. Do not treat source edits or queued CI as visual approval.

**Latest implementation commit:** `f2fbae7e9d25bf160264c5e49be34de7aa5a02b3`.

---

## Historical status snapshot (29 Nov 2026; frozen, not current)

> **Status update (29 Nov 2026, ~14:30 CET, HEAD `c3ea05e6`):** Progress **65%**. Scores (out of 15, evidence-based): visual 11, consistency 12, pedagogy 11, content 9, interactive 11, media 11, eight-track 10, accessibility 11, performance 7, QA 10, release 5. **Deadline (fast plan): publishable on the Play Store by 20 Jan 2027** — lanes run in parallel; the DaF reviewer is OFF the launch path (launch at content 9/15 with automated checks, the reviewer lifts it in the first update); the hard floor is Google's 14-day closed test. **Palette DECIDED** 29 Nov 2026 ~14:26 CET: Antique Gold `#D2A452` on Obsidian `#111214`; amber `#E8A33D` superseded as the accent, lime `#D5FF55` out. **Taxonomy DECIDED** 29 Nov 2026 ~14:29 CET: add ADJEKTIV_NOMEN + VERB_ADVERB to `C1Pillar` (fixes the last unit-test error; the fix is with the 7-item coordinator). **Fux mascot:** redrawn in the soft fluffy 3D-plush style of the reference image the user sent; the user approved the plush style ~14:30 CET; the video + Compose rebuild is in progress, staged, and lands with the experience-direction staging. **Gaps + roadmap:** [gap-closure plan](docs/qa/gap-closure-plan-2026-11-29.md) (Phases 0–6) and [traceability](docs/qa/master-spec-traceability.md) (recount 39/64/0/16, 29 Nov 2026). **In flight:** the 7-item batch and the experience-direction implementation (all 10 sections + design system, 52 files staged 29 Nov 2026 ~14:27 CET, NOT pushed — landing is held until this docs push lands, to avoid parallel-push clobbers). The G1 transcript word-tap fix landed as `c3ea05e6` (up observed in the Main pass; new `WordTapGestureTest` unrun; the device re-run of `PodcastTranscriptPlayerDeviceTest` decides G1).

- **Current version:** v1.2.6 (versionCode 8) on `main`. The latest published releases are
  v1.2.4 and v1.2.5 on GitHub Releases (signed, R8-minified `app-release.apk`, 12.8 MB).
  The upload keystore was generated on 27 Nov 2026 and must be kept forever — it is stored
  outside the repository.
- **Crash fixed:** the session-start crash reported on v1.2.4 (tap Start → app closes) was
  root-caused and fixed in `d8aa421`: `onReady` now runs on every warm-up path, with an 8 s
  overall timeout; `9659fd4` adds the crash report text and a `session_screen_shown` checkpoint
  to the in-app Diagnose export. **v1.2.5 ships the fix.**
- **Engine:** ultra-precision calibration batch (`a39b898` — per-item IRT, likelihood mastery
  updates, Fisher-information probe selection, personal RT baseline, CUSUM drift, EVPM v2,
  learned gap weights); the 3-answer tier gate is enforced on every promotion path (`205ead4`);
  reliability pass (`8be3e7c`) removed main-thread blocking and added migration/crash tests.
- **Main compiles:** `41dfc4c6` (Codemagic build #3, 29 Nov 2026) was the first green main
  compile. The 24 Phase 2 bug-fix batches (`e656c39a`) and the Entdecken / visual-maps /
  visual-first lanes (`6721e415`) landed after it and are **uncompiled** — the next Codemagic
  build is the arbiter. A Codemagic build from `fe65fe90` started 14:09 CET 29 Nov 2026, but
  sign-in was stuck at the emailed authentication-key step (the automatic code entry failed
  its destination check every time and no approval card appeared); the user is completing
  sign-in in the browser now, so there is no build result yet. HEAD has since moved to
  `c3ea05e6` (G1 word-tap fix), so the pending build is one commit behind. No device
  verification of the new work yet.
- **Visuals:** Focus Stage immersion batches (`5ef748c`, `04564c5`); photography-first surfaces
  (Entdecken card heroes, Heute visual session cover, Üben scenario artwork) and the §47.7
  Coach-hub compliance are on `main`. **Premium visual/UX mission** (`a60263c`, `3f8ba4b`,
  `291f323`): Heute starts from the cover, Üben opens on an actionable review block, Entdecken
  has a designed fallback cover, `DsStateView`/`DsIconAction` carry states and 48 dp targets,
  German session labels. Per-item status:
  [visual/UX audit](docs/qa/audits/product-visual-ux-audit.md#implementation-status--27-nov-2026-evening).
- **Design system:** dark editorial identity — Spectral + Plus Jakarta Sans + Space Grotesk +
  Antique Gold `#D2A452` — with a light reading mode ("paper mode") for reading surfaces only.
  No theme picker, no colour customisation. Colours are exact: Obsidian `#111214`,
  Editorial Paper `#EEE9DF`, Graphite `#252528`, Antique Gold `#D2A452`.
  The spec's Literata/Manrope/Inter + acid lime `#D5FF55` do not apply (see the dated
  correction below); lime references in older docs are being removed.

> **Dated correction (29 Nov 2026):** "Standard acid lime" in the header above and in the
> theme lists below describes the spec palette, not the shipped code. What ships is amber
> `#E8A33D` (`primaryAccent`, "Stage amber"); Zinnober is `#F0705F` since `886659c3` (was
> `#D64B45`). The substitution is ratified for redesign purposes in the redesign directive §1.4
> (`8e8b955b`, 29 Nov 2026): Spectral + Plus Jakarta Sans + Space Grotesk + amber is the
> shipped system; the spec's Literata/Manrope/Inter + acid lime `#D5FF55` do not apply.
> The "Verified" bullet above was also corrected in this pass (see the frozen-snapshot note
> there). The "What's new" sections below are dated history and are left as written, except
> for the two dated notes added in this pass.
>
> **Dated correction (29 Nov 2026, ~14:26 CET):** the "What ships is amber `#E8A33D`" sentence
> in the correction above is SUPERSEDED — the owner decided Antique Gold `#D2A452` on Obsidian
> `#111214` as the accent; amber is superseded and lime `#D5FF55` is out. The Antique Gold
> change is not yet in code (the 7-item coordinator is applying it); until it lands, the
> shipped accent is still amber `#E8A33D` (`ui/theme/Color.kt:127`, HEAD `c3ea05e6`).
- **Verified:** `:app:testDebugUnitTest` = 159 classes, 929 tests, 0 failures, 0 errors,
  79 skipped (27 Nov 2026, `main` @ `291f323`, `--rerun-tasks`) — that figure is frozen at its
  27 Nov snapshot, not a current result. The unit-test suite has exactly 1 known error at
  current HEAD (`VocabularySourcesTest.kt:48/53`, `col_ges_095`), whose fix is a `C1Pillar`
  taxonomy change — DECIDED 29 Nov 2026 ~14:29 CET (add ADJEKTIV_NOMEN + VERB_ADVERB); the
  fix is with the 7-item coordinator and still needs a JDK/compile check. Python suites were last
  re-run for real at `e656c39a`: **73 pass + 2 infra errors** (29 Nov 2026; 9 of 23 files
  were mirrored from the `0ef71cae` mirror during a GitHub rate-limit window — re-run pending).
  Traceability recount (29 Nov 2026, HEAD `c3ea05e6`): IMPLEMENTED 39 / PARTIAL 64 /
  NOT ASSESSED 0 / VERIFIED 16 (119 rows; the §27 dark-palette row moved VERIFIED → PARTIAL —
  its "lime system in use" claim was wrong, the shipped accent is amber `#E8A33D`).
  CI is not running (minutes used up). Device evidence:
  an automated pass ran 28–29 Nov 2026 on an emulator and a physical SM-S918B
  ([summary](docs/qa/device-pass-summary-2026-11-28.md)); the instrumented suite was
  interrupted at 5/22, no device row is marked done. The `PodcastPlayerCard` finding is no
  longer open as written: the scroll fix landed at `2396fd8f` and the play-button move at
  `b95dbf21`; device verification of both is still pending. The user's S23 Ultra run of
  build #3 (29 Nov 2026) found no crashes but major visual/content gaps; the Entdecken,
  visual-maps and visual-first fixes for those gaps landed at `6721e415` and are not yet
  device-verified.

## What's new (26 Nov 2026)

### Playable dialogues, listening loop, new lesson cards
- **All 46 unit dialogues playable** with German TTS: play/stop, replay, three speeds, synthetic voices clearly labelled (`DialogueTtsController.kt`)
- **Listening-to-speaking loop**: Blindhören → transcript reveal → key terms → answer, wired into the listening step of every unit
- The existing **Sprechen / Interaktion / Transfer** activities now render as session cards (they were authored but never displayed)

### Deeper speaking, mediation and pronunciation training
- 10 discussion-simulation tracks with category chips, including four coworker situations (IT-Störung, nicht verstanden, Kaffeeküche, Zeitdruck)
- `MediationPracticeEngine` scores your written mediation against the model reformulation: key-info coverage, verbatim-translation warning, recipient address, length
- Quick-reply drill catalog for spontaneous replies with deterministic scoring, plus 14 targeted pronunciation drills (ü/ö, ich/ach, sp/st, -ig) seeded from your first session
- Story player renders **roleplay branch scenes**: pre-written quick replies plus a free-text own answer with deterministic feedback

### Curriculum map and content expansion
- `c1_curriculum_map.json`: all 46 units mapped to 18 C1 grammar topics and 25 CEFR language functions, each with a can-do statement written from the unit's real content; coverage pinned by `CurriculumCoverageTest` (46/46)
- Writing prompts 26 → **53** (Erörterungen, Grafikbeschreibung, Forumsbeitrag, Sprachbausteine, and more); collocation bank 500 → **750** entries across 10 Goethe domains
- All 7 thin listening episodes finished: reviewed transcripts, key terms, transcript-grounded quizzes; two dead/wrong audio links fixed and re-verified
- Roadmap images for the 10 expansion units; source citations on adapted readings

### Media and immersive reading (v1.6 content sources)
- Explore and the daily session fetch live content from tagesschau and Deutschlandfunk news RSS plus the existing DW/DLF/SWR/Quarks/bpb/ZDF catalog
- Article reader upgraded: immersive reader mode, sentence translation + TTS in the word sheet, transcript auto-follow; tap-vocab gives the AI translation of the word **in its sentence**, not just the lemma
- Build: 929 unit tests pass (0 failures, 0 errors, 79 skipped) — updated 27 Nov 2026 evening from
  746 tests (74 skipped) at the time this 26 Nov section was written
- AI evaluation dataset: all 110 benchmark + 12 seed cases carry a German-C1 review verdict
  (97 + 12 agree; 13 contested cases flagged in `docs/qa/ai-evaluation-cases.json` for
  correction before evaluator-accuracy claims)
  > **Dated correction (29 Nov 2026):** of the 13 contested cases flagged in the v1.6 section
  > above, 3 (writing-008, reading-004, reading-011) were resolved to PASS from their recorded
  > AI review notes in `3ce0aa4` (28 Nov 2026), and 10 objectively contradictory expected
  > verdicts were corrected; all 110/110 benchmark cases are now `ai-reviewed` (traceability
  > §36 row). Still no independent teacher sign-off and no blind live-model run.

## v1.2.3 (25 Nov 2026)

### Theme renaming and polish
- Accent themes renamed to neutral German color names: **Safran** (saffron yellow), **Zinnober** (vermilion red), **Lagune** (lagoon cyan) — same colors and visuals, no brand references
- Renamed launcher-alias icons, foreground drawables and hero photography to match; users who had a themed accent selected fall back to Standard once and re-pick in Profil
- UI logic extracted from composables into domain controllers (`SessionController` / `FlowController` / `ActivityController`); traceability report reconciled with the code
  > **Dated correction (29 Nov 2026):** `FlowController`/`ActivityController` were removed as
  > unused stubs on 25 Nov 2026; transition/lifecycle logic still lives in `SessionPlayerScreen`
  > / `VisualSessionBeat` (traceability §34 stays PARTIAL — a minimal slice, `SessionPlayerTransitions.kt`,
  > landed at `f3636695`; the full split is TOO-RISKY and needs its own design + device verification).

## What's new in v1.2.2

### Connected daily session + AI Coach Debrief
- One topic, one authentic anchor, seven-phase loop (Discover → Input → Language → Listen → Produce → Refine → Retain), with a `DailySessionPlanner` that respects duration and learner weaknesses
- Dedicated Coach Debrief after every session with six evidence-based feedback elements, a visible "Mein Plan für dich", and Ja/Anpassen/Feedback response
- Inline "Warum?" rationale on Heute and in-session, built from the real decision feed and beat reasons

### Redesigned navigation (dark-only)
- Five destinations: **Heute · Entdecken · Üben · Coach · Profil** (Sprechen/Fortschritt replaced by Üben/Coach; Sprechen is a sub-screen of Üben and Coach, Fortschritt a Coach sub-screen)
- The app is dark-only: the 24 Nov light-mode requirement (§47.13) was removed again by owner instruction on 25 Nov 2026; stored "light" preferences migrate to dark
- Premium visuals: theme-aware editorial photography, particle drift, icon chips and progress graphics, using standard animation timings

### Feature-review completions
- Source-grounded teaching visuals (labelled nodes from the real source, not decoration); native podcast listen → record → compare with honest text coverage
- Speaking conversations reuse saved/failed words; two completable 5-day workplace mini-paths
- Honest finish-date estimate, saved-word collections, and short module checks (real ability, no exam framing)

## What's new in v1.2.1

### Immersive ambience on every screen
- Aurora washes behind headers and drifting accent motes over scenes (Heute, Entdecken, Lesesaal, Sprechen, Fortschritt, Profil, Roadmap, session player, story player) — all from the shared kit in `ui/theme/ImmersiveEffects.kt`
- Shimmer sheen on primary CTAs and a rebuilt paywall using the immersive design tokens

### Premium & content infrastructure
- Content drops: versioned, SHA-256-verified packs installed atomically (`ContentDropManager.kt`)
- Backup & restore: JSON export/import of words, SRS, mastery, error ledger and daily activity with newer-stamp-wins merge (`BackupManager.kt`)
- Local-only funnel analytics (`FunnelLog.kt`) and an expanded Explore resource catalog (DWDS, Deutschlandfunk Nova, Hörspielpark and more in `c1_content_sources.json`)
- Exam simulation (full timed Goethe-C1 mock), pronunciation drills, writing feedback, expanded reading passages

### Earlier releases
- v1.1.0: five primary destinations (Heute · Entdecken · Sprechen · Fortschritt · Profil), four dark accent themes, 8 interactive grammar diagrams, Bayesian diagnostic engine

### Five primary destinations (master spec §47)
- **Heute · Entdecken · Üben · Coach · Profil** — Roadmap stays contextual, not a sixth tab
- The diagnostic controller auto-selects your next lesson; you tap one button to start
- Inline **"Warum?"** toggle shows the controller's evidence-backed decision feed on Heute and the beat's reason in-session, without leaving screen
- Speaking practice lives as session beats and in the Sprechen sub-screen (opened from Üben and Coach)

### Visual-first learning experience
- Four **accent themes** — Standard (amber `#E8A33D`), Safran (saffron yellow), Zinnober (vermilion `#F0705F`), Lagune (lagoon cyan) — sharing the same layout, typography and component structure. The app is dark-only (owner instruction 25 Nov 2026, superseding the 24 Nov §47.13 light-mode requirement).
  > **Dated correction (29 Nov 2026):** the theme decision changed after this section was written. The shipped system is now the dark editorial identity only (Spectral + Plus Jakarta Sans + Space Grotesk + amber `#E8A33D`), plus a light reading mode ("paper mode") for reading surfaces only. There is no theme picker and no colour customisation. The four accent themes above are history, not the current product.
- **8 interactive grammar diagrams**: NominalTransformFlow, KonjunktivSpectrum, ParticipleUnpackTree, SentenceBracketArch, ModalParticleMatrix, ArgumentPyramid, CollocationNetwork, TekamoloPipeline
- **Imprint-style SRS cards** with visual memory battery instead of abstract intervals
- **6 visual metaphor types**: transform flow, spectrum, matrix, pipeline, pyramid, network

### State-of-the-art diagnostic engine
- **3-point calibration sweep** aligned to Goethe/Telc exam structure (L1–L3)
- **Bayesian mastery tracking** with learner confidence sigma
- **Response-time automaticity classification** (FAST_CORRECT / MODERATE / LONG / RAPID_INCORRECT)
- **5-step scaffolded remediation paths** per pillar: Diagnostic Probe → Core Theory → Visual Application → Speaking Transfer → Delayed Probe
- **Persona-aware error strategies**: 5 error archetypes × 4 context tracks = 20 tailored interventions
- **Non-binary evidence**: response time, hesitation markers, self-correction patterns fed into mastery calculation
- **Dynamic AI content generation** across 8 C1 domains (Politics, Culture, Environment, Science, Economy, Law, Health, Education)

## Architecture

- **Navigation**: Five primary destinations — Heute, Entdecken, Trainieren, Coach, Profil (Sprechen and Fortschritt are contextual sub-screens, not tabs)
- **Theming**: dark editorial identity (Obsidian `#111214`, Graphite `#252528`, Antique Gold `#D2A452`) with a light paper mode (`#EEE9DF`) for reading surfaces only; no theme picker
- **Audio**: PCM-based voice activity detection, speech-boundary timing, pronunciation evidence
- **Data**: Room persistence with migrations from schema version 3 → 26
- **AI**: Gemini API for adaptive quiz generation, speaking evaluation, and dynamic domain content

## Learning & assessment

- Evidence-driven controller selects targeted remediation across 6 pillars
- Spaced retrieval (SRS) with custom power-law retrievability model
- Delayed-transfer tasks verify retention at 24h+ intervals
- Progress displays are personal estimates, not certified CEFR results

### Vocabulary scheduling rollout (FSRS)

Saved-vocabulary reviews can use FSRS-style per-item scheduling (`domain/engine/FsrsScheduler.kt`) instead of the legacy model. It is controlled by `VocabularySrsRollout.FSRS_ROLLOUT_PERCENT` in `domain/engine/VocabularySrsRollout.kt`, which defaults to `0` (legacy only for everyone). Each install has a stable cohort key, so a learner never switches schedulers mid-stream. Raise the percentage only after the unit tests pass on a device and review results have been checked. Other review surfaces (diagnostic and remediation) still use the legacy model.

## Run locally

View the app in AI Studio: https://ai.studio/apps/266e85b4-361e-499a-b485-3f4345ef0e9d

**Prerequisites:** [Android Studio](https://developer.android.com/studio)

1. Install the Android SDK, NDK, CMake 3.22.1, and Ninja through Android Studio's SDK Manager.
2. For on-device Whisper transcription, open Git Bash, set `ANDROID_NDK_HOME` to your installed NDK and add the SDK's CMake `3.22.1/bin` directory to `PATH`, then run:

   ```bash
   bash app/src/main/cpp/download_whisper.sh
   ```

   This fetches the pinned whisper.cpp v1.5.4 source (ignored by Git). Without it, Gradle warns that JNI transcription is omitted and the app hides local-transcription controls.
3. Open Android Studio → **Open** → choose this project directory, then run on an emulator or device.
4. The project uses its `debug.keystore` signing config for local installs. If the file is absent, create a standard local debug key (do not remove the signing config):

   ```bash
   keytool -genkeypair -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
   ```

5. Tests: `:app:testDebugUnitTest`

Live Gemini requests go directly from the app to Gemini API using your own key. Firebase and App Check are not used. Users bear their own Google AI project quota.

## Building releases

A GitHub Actions workflow builds and publishes APKs when a `v*` tag is pushed. The tag must
match `versionName` in `app/build.gradle.kts` (currently `v1.2.6`), and CI plus the
android-quality and screenshots gates must have passed on the tagged commit — otherwise the
release job refuses to build:

```bash
git tag v1.2.6
git push origin v1.2.6
```

The release job builds `app-personal.apk`, signed with the stable project key (kept as the
`ANDROID_STABLE_KEYSTORE_B64` repository secret and placed as `debug.keystore` for the build),
and attaches it to the GitHub Release page.

For production Play Store upload, sign with the upload keystore:

```bash
./gradlew bundleRelease \
  -Pandroid.injected.signing.store.file=my-upload-key.jks \
  -Pandroid.injected.signing.store.password=<STORE_PASSWORD> \
  -Pandroid.injected.signing.key.alias=upload \
  -Pandroid.injected.signing.key.password=<KEY_PASSWORD>
```

Outputs: `app/build/outputs/bundle/release/app-release.aab`

## Content status

Previously listed gaps are now closed:
- **P0** Mediation speaking module (Goethe T2 format) — shipped (15 tasks + 10 speaking scenarios)
- **P0** Formal writing templates (Stellungnahme, Brief) — shipped (53 prompts with model answers, 26 Nov 2026)
- **P0** Long-form reading texts (600–1000 words) — shipped (`c1_reading_passages_long.json`)
- **P0** Mock exam audio — shipped (exam listening plays via cached TTS with transcript toggle)
- **P1** Relativsatz visual module — shipped (`mod_relativsatz`)
- **P1** Passiv/Partizipialkonstruktionen module — shipped (`mod_passiv`)
- **P2** General C1 collocations across Goethe domains — shipped, extended 26 Nov to 750 entries in 10 domains (`c1_collocations_bank.json`), wired into the vocab pipeline via `YearExpansionLoader`, pinned by `C1ContentExpansionIntegrityTest`.

The [experience direction](docs/design/experience-direction-2026-11-29.md) is the governing product spec; the [master specification](docs/MASTER-SPEC.md) is the requirements baseline; [traceability](docs/qa/master-spec-traceability.md) records verified implementation status. See the [project documentation index](docs/README.md) for architecture, content, engine, UI, visuals, data flow, and QA guides.
