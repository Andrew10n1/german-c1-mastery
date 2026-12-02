# Sonare: current product truth (30 November 2026)

> **Update 2 Dec 2026 (Berlin), Instinct:** the reduced-motion feature (setting, `LocalReducedMotion`, all code paths and tests) was removed app-wide on the owner's directive. Mentions below are historical. See `docs/changes/2026-12-02-reduced-motion-removal.md`.

This document consolidates the live product shape and the evidence known on 30 Nov 2026. It is not a substitute for checking current `main`; it is a navigation aid and a deliberate anti-staleness record.

## 1. Identity and purpose

Sonare is the language-learning brand; German C1 is the first product. The promise is **Languages for real life**: improve advanced German through culture, authentic content, reading/listening, active production, deliberate vocabulary retention and evidence-informed coaching.

This is not a gamified streak app, a grammar worksheet catalogue or a generic AI chat wrapper. AI should augment the learning loop, not replace the authored curriculum, provenance, practice logic or learner evidence.

## 2. Current primary navigation

The live shell uses four destinations:

| Destination | Responsibility | Not its responsibility |
|---|---|---|
| Heute | Daily direction, next learning action, learner-specific context and entry to Coach/Profile | A second full analytics dashboard |
| Entdecken | Discover authentic topics, sources and editorial content | A random feed with unlabelled generated material |
| Studio | Skill spaces and purposeful entry into reading/listening/speaking/writing/training | A generic exercise grid |
| Bibliothek | Saved vocabulary and saved source/learning items; return to context | A duplicate Explore catalogue |

Coach, Profile, progress and settings are contextual surfaces. They should not compete with the four main destinations.

### Navigation ownership

Navigation visibility belongs to the app shell, not individual screen padding or ad hoc cover composables. Route state and overlay state both matter.

**Dock bug:** commit `467ff19` updates the dock-visibility predicate in `MainActivity.kt` to include the article reader overlay (ArticleReaderUiState non-Idle) and immersive routes. The code was fetched again after the update and the expected conditions were present. This is **source-verified only**. Build, route-transition regression and device verification are pending.

Expected visibility:
- Dock visible at Heute, Entdecken, Studio and Bibliothek roots.
- Dock hidden while Article Reader overlay owns the viewport.
- Dock hidden in Session Player, Lesen/Reading Room, Listening, Writing and Speaking experiences, plus other existing focus flows (exam, placement, story, debrief, paywall).
- On dismiss/back/exit, normal dock visibility resumes from the underlying destination.

A route must not be added to the hide list simply because it has a back button. Determine whether it is a focused experience or a contextual screen first.

## 3. Experience inventory and acceptance direction

### Heute
Purpose: establish a clear reason to learn now, present the next action and avoid burying it in a dashboard.

Acceptance:
- A single primary action is obvious.
- The hero and text establish context, not decoration.
- The learner can see why the recommendation is relevant.
- Secondary routes (Coach, Profile, settings) are reachable without making the dock crowded.
- The page remains legible and usable on short screens, large text and reduced motion.

### Entdecken
Purpose: give the learner a reason to explore real German content.

Acceptance:
- Strong editorial masthead, intentional hierarchy and topic/source provenance.
- Images must have a reason and appropriate attribution; source images are preferred when legally/technically available.
- Source titles, descriptions, categories and availability must reflect the actual source record.
- Cards should vary by content role and should not become a uniform grid of decorative photos.
- Opening content should have an obvious, reliable in-app route where supported; external sources remain clearly external.

### Studio
Purpose: a focused practice environment with distinct skill experiences.

Acceptance:
- The four learning skill paths (reading, listening, speaking, writing) have clear purpose and individual composition.
- Each entry tells the learner what they will do and why.
- Practice, assessment, remediation and content selection retain the existing engines and state contracts.
- Do not simulate progress or create decorative waveform/activity indicators that are not tied to real data.

### Bibliothek
Purpose: retain useful vocabulary, source material and learning discoveries, then return to them.

Acceptance:
- Saved word retains its sentence/context when available.
- Saved sources are clearly distinguished from saved vocabulary.
- Empty states provide a useful next action and are not dead ends.
- Saving/removing is persistent and reversible where the existing contract supports it.
- Library content does not falsely claim publisher or source provenance.

### Article Reader
Purpose: an uninterrupted publication-style reading surface.

Acceptance:
- The article is the visual priority. Reading width, title, source, cover/lead image and body typography are controlled.
- The reader supports existing word-tap lookup, save, contextual translation/TTS and progress behavior only where wired.
- Source image credits and fallback-image labels are honest.
- The app dock is hidden while the reader is active, including when the reader is an overlay over Entdecken or another route.
- Back/dismiss returns to the previous context without losing the underlying selection.
- Scroll, word-tap, keyboard/dialog and system navigation insets are verified on a device.

### Listening / Session Player
Purpose: listening with active comprehension, not a passive audio decoration.

Acceptance:
- Playback state reflects the real player; pause, stop, replay, speed and seek actions (where available) work.
- Audio source type is labelled honestly: publisher source, cached source, TTS or generated.
- Transcript synchronization and word tap work when supported by the selected player. Do not imply word-level sync when timestamps are absent.
- Waveform/meters are real playback/session measurements or are explicitly decorative and never described as live measurements.
- The dock is hidden for immersive player routes.
- Audio lifecycle is tested on route exit, app background, interruption and resume.

### Speaking
Purpose: produce spoken German with context, feedback and repeat opportunities.

Acceptance:
- The prompt has a real situation and audience.
- Record, playback and evaluation states are visible and distinct.
- Deterministic rubric checks are not presented as human judgments.
- AI feedback is labelled as AI-assisted and is not certified CEFR assessment.
- Errors and permissions are recoverable; audio is not silently discarded.

### Writing
Purpose: compose, revise and learn from targeted feedback.

Acceptance:
- Prompt, draft, revision and feedback are clearly separate.
- A draft survives the intended lifecycle and retries where persistence is specified.
- AI feedback points to evidence from the submitted text and explains corrections.
- Feedback never claims teacher review unless a named reviewer actually reviewed it.

### Coach and progress
Purpose: make evidence useful and choose a next step.

Acceptance:
- Show observed evidence, interpretation, confidence/limits and next action.
- Mastery is based on the implemented evidence model, not an arbitrary score.
- Weakness or mastery promotion thresholds must be tested for recurrence and transfer.
- Estimates are labelled as estimates, not official CEFR scores.
- Avoid duplicate charts and metrics without a decision purpose.

## 4. Visual system

Current design direction is dark editorial, photographic and typographic rather than card-stack UI.

Palette direction (verify against live tokens before changing):
- Obsidian: `#111214`
- Graphite: `#252528`
- Editorial Paper: `#EEE9DF`
- Antique Gold: `#D2A452`

Typography direction:
- Spectral: editorial display / titles
- Plus Jakarta Sans: interface and body
- Space Grotesk: selected compact technical labels

Gold should be scarce. Photographs supply color and atmosphere. Paper is a reading surface, not a global theme. Do not add a new palette, typography family, rounded-card treatment or glow effect without updating the design tokens and showing a rendered comparison.

Visual quality is accepted only after:
1. A real build is produced.
2. Screens are captured at representative phone dimensions.
3. Captures are compared with reference images and this direction.
4. Large text, accessibility, reduced motion and interaction states are checked.
5. The evidence and exact build/commit are recorded.

Source code alone is not visual evidence.

## 5. Learning engine and content trust

The project contains significant existing curriculum, vocabulary, adaptation, session, SRS, assessment, media and Coach logic. UI redesign must preserve it unless the task specifically changes behavior.

Critical integration question for every experience: does the selected real content and learner evidence flow through selection, rendering, interaction, evaluation, persistence and resume? A screen that looks correct but displays fake/static state is not accepted.

Content trust requirements:
- Record source and attribution where applicable.
- Keep generated content distinguishable from authentic source content.
- Transcript-derived questions must be grounded in the transcript.
- Do not invent transcripts or claim transcript synchronization without evidence.
- External/rights-protected content must obey the route contract and source restrictions.
- Evaluation data and model outputs remain fallible. Independent DaF review status is explicit.

## 6. Implementation and verification state

### Source changes verified by fetch on 30 Nov
- Heute cover source: full-bleed framing, spacing and type adjustments.
- Studio source: copy and photographic composition adjustments.
- Bibliothek source: copy refinement.
- Article Reader source: progress label refinement.
- Entdecken masthead source: larger editorial stage and layout changes.
- Session player source: stage background and waveform sizing changes.
- App shell source: dock hide predicate includes Article Reader overlay and immersive routes.

Additional repair/redesign changes made during the 30 Nov follow-up: Heute now exposes Coach and Profile actions in its masthead (stable semantics/test tags) and its hero spacing was tightened to accommodate the controls; Studio’s four disciplines were reframed with a clearer headline/intro and adjusted plate heights; Explore topic plates were reduced from 18dp to 8dp rounding; Bibliothek’s hero framing was changed to square full bleed; Gradle was configured for lower memory pressure (`-Xmx4g`, 1g metaspace, two workers, no parallel project build/tooling). Commits: `3ec807b`, `31ce5aa`, `8c5b0cb`, `468c7c5`, `7baeb476`, `3226ad7`, `a13be74`, `8adeff7`.

Follow-up overhaul repairs after the initial source pass: Today’s Coach/Profile masthead actions are now wired to the previously unused callbacks and expose stable test tags; the hero gap was reduced to accommodate them. Studio’s hierarchy and room sizing were adjusted; Library and Explore topic plates were simplified toward squared editorial framing. Explore topic photography no longer rotates unrelated images by index: only three tags have defensible mapped images and remaining tags intentionally use typographic tiles without false credits. Immersive dock logic was extracted to the pure helper `shouldHidePrimaryNavigation(route, articleReaderActive)`, and `MainActivityNavigationTest` now covers focused routes, Article Reader overlay on root destinations and navigation restoration. Gradle concurrency/memory was changed to `-Xmx4g`, `MaxMetaspaceSize=1g`, two workers, parallel builds disabled. Commits: `eacc0ba`, `f97202c`, `fa37f23`, `7baeb476`, `3ec807b`, `31ce5aa`, `8c5b0cb`, `468c7c5`, `3226ad7`, `a13be74`, `8adeff7`.

These are scoped source changes, not a full app transformation. They have not been Kotlin-compiled, device-rendered or accepted visually. The source checks only prove the relevant text/code exists in the fetched file.

### Verification status
- **Source-verified:** the app-shell dock predicate in commit `467ff19` was fetched after update and contains the article overlay and immersive-route checks.
- **Not currently verified:** Android compile, unit/instrumented tests for the current redesign, fresh screenshots, screen reader/touch target audit, audio lifecycle and full route regression.
- CI setup failure reported previously occurs before Gradle during Android SDK / JDK setup. That does not count as a Kotlin build result.
- Historical test counts must be referenced with their commit and date, never as current baseline.

## 7. Priority backlog

### P0: Prevent regressions and establish executable evidence
1. Build the current `main` using a reliable Android JDK/SDK runner.
2. Add/adjust tests for dock visibility: article overlay Idle/Loading/Ready/Failed; route list; transition/dismiss restoration.
3. Verify shell navigation, back-stack restoration and overlays.
4. Render screenshots of Today, Explore, Studio, Library, Reader, Listening and Session at phone size.
5. Record failures honestly and fix them before visual acceptance.

### P1: Complete experience redesign
1. Replace generic screen structures with role-specific editorial compositions.
2. Rebuild Explore content hierarchy and card variety.
3. Rebuild reader/player interaction and insets, not just styling.
4. Redesign speaking/writing interaction states.
5. Rework Library into a useful collection and return-to-context flow.
6. Redesign Coach/Profile/Progress to reduce dashboard noise.
7. Implement loading, empty, error, permission, offline, retry, completion and interruption states for each surface.

### P2: Quality and release readiness
1. DaF/human content review for designated units and AI evaluation samples.
2. TalkBack, font scale, contrast, keyboard, touch target and reduced-motion review.
3. Audio/video source and lifecycle regression.
4. Performance/startup/frame benchmarks with valid device conditions.
5. Release signing, privacy, licensing and store listing verification.

## 8. Reporting rules

Each task report must include:
- Scope and paths changed.
- Commit SHA and branch.
- Source verification performed.
- Tests actually run and exact outcomes.
- Build/device evidence if available.
- Remaining limitations.

Avoid these inaccurate equivalences:
- route exists ≠ experience complete;
- source updated ≠ build passed;
- unit tests pass ≠ device behavior verified;
- screenshot test ≠ device screenshot;
- AI-reviewed ≠ independently teacher-reviewed;
- authentic source link ≠ content/transcript fully verified.

## 9. Document ownership

This file is the current-state consolidation. Update it when navigation, product scope, experience acceptance or verification state materially changes. The README links here. Historical audit files retain their original dated evidence; append dated corrections rather than silently editing their historical conclusions.
