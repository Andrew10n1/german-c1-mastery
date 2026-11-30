# Sonare — German C1 Mastery

Sonare is a visual-first language-learning product brand. German C1 is its first Android product. The app combines structured C1 learning, source-based reading and listening, adaptive practice, speaking and writing, vocabulary retention, and AI-assisted feedback.

**Product identity:** Languages for real life.  
**Product:** Sonare German C1.  
**Platform:** Android, Kotlin, Jetpack Compose.  
**Primary language:** German.  
**Target learner:** advanced German learners working toward confident C1-level use in real contexts.  
**Repository branch for active implementation:** `main`.

## Start here

This README is the concise, current repository guide. The documents below have distinct purposes; older reports are date-stamped snapshots and should not be read as live implementation truth.

| Document | What it is for |
|---|---|
| [Current product and implementation truth](docs/CURRENT-STATE-2026-11-30.md) | Current routes, design direction, verified changes, limitations and immediate backlog |
| [Experience direction](docs/design/experience-direction-2026-11-29.md) | Visual and experiential target. Acceptance requires rendered review, not source-only claims |
| [Master specification](docs/MASTER-SPEC.md) | Requirements baseline and owner decisions; historical requirements are superseded explicitly, not silently |
| [Master-spec traceability](docs/qa/master-spec-traceability.md) | Requirement-level status with dated evidence. It is not a new end-to-end audit |
| [Gap-closure plan](docs/qa/gap-closure-plan-2026-11-29.md) | Prioritized gaps, owners, evidence and exit criteria |
| [Build/device verification](docs/qa/device-build-verification-2026-11-29.md) | Recorded build, test and device outcomes. No result should be inferred beyond the run recorded |
| [Documentation index](docs/README.md) | Architecture, UI, content, engine, data and QA guides |

## Product architecture and navigation

The current primary shell contains four destinations:

1. **Heute** — personal daily entry point, next action, session entry and contextual access to Coach/profile.
2. **Entdecken** — authentic sources, cultural topics, reading/listening discovery and editorial content.
3. **Studio** — the four skill spaces and entry points for reading, listening, speaking and writing/practice.
4. **Bibliothek** — saved vocabulary, source material and retained learning items.

Coach, Profile, progress and settings are contextual surfaces rather than additional primary dock tabs. Immersive experiences are entered from these surfaces and should own the viewport: the dock must not overlay article reading, session, listening, reading-room, writing or speaking experiences.

**Navigation bug 4d814883:** the dock was reported visible over Article Reader and player screens. The shell-level visibility predicate was updated in commit `467ff19` to account for the article reader's overlay state and immersive routes, then the source was fetched again to verify the change. This is source verification only. The Android app has not yet been compiled or device-checked after the fix.

## Design direction

Sonare should not resemble a generic language-learning dashboard. It should feel like a premium editorial publication and a focused learning studio.

- **Photography and typography lead.** Content should be organized as stories, scenes, publications and learning experiences, not a stack of interchangeable cards.
- **Composition varies by purpose.** Today, discovery, reading, audio, speaking and writing must not share one generic template.
- **Dark editorial base:** Obsidian `#111214`, Graphite `#252528`, warm editorial paper `#EEE9DF`, Antique Gold `#D2A452`. The paper tone is a reading surface; it does not imply a global light theme.
- **Typography:** Spectral for editorial emphasis, Plus Jakarta Sans for interface text, Space Grotesk for selected technical or compact labels.
- **Gold is restrained.** Use it for meaningful emphasis, active state and important action, not decoration.
- **Interaction is quiet and clear.** Avoid needless shimmer/glow, pill-heavy controls, gratuitous borders and redundant metrics.
- **Immersive means full screen ownership.** Reading, audio, video and practice players should not be obstructed by persistent navigation.

The current implementation is a work in progress. These principles are acceptance criteria, not a claim that every screen already satisfies them.

## Learning experiences

The app's experience areas include:

- **Daily learning:** a prioritized, duration-aware session selected from learner evidence and available content.
- **Discovery:** source-based topics and authentic German media with clear source provenance.
- **Reading:** article-like reader, contextual word lookup, vocabulary saving, sentence-level translation/TTS where supported, reading progress.
- **Listening:** audio and transcript experiences with playback, comprehension and transcript-linked learning. Synthetic audio must be labelled honestly.
- **Speaking:** roleplay, spontaneous response and pronunciation practice; feedback must distinguish deterministic checks from AI judgments.
- **Writing:** structured prompts, drafts, revision and AI-assisted feedback; generated evaluation is not certified or teacher-validated.
- **Vocabulary:** saved words, sentence context and spaced retrieval.
- **Coach/progress:** actionable priorities and evidence summaries. Mastery and CEFR estimates are learning signals, not official certification.

The exact implemented feature and content coverage is governed by code and test evidence, not this high-level list. See the [content map](docs/CONTENT_MAP.md), [content pipeline](docs/content/content-pipeline.md), [adaptive engine guide](docs/engine/adaptive-engine.md), and traceability report.

## Technical stack

- Kotlin and Jetpack Compose
- Android Navigation Compose
- MVVM and domain controllers
- Room persistence and migrations
- Coroutines and Flow
- Gemini API integration for supported AI tasks
- Native Android audio/video surfaces with provider fallback where source playback cannot be resolved
- Local-first saved learning data, with explicit network dependency for AI and live sources

This is a broad codebase. Do not assume a feature is wired merely because a model, engine, route or screen exists. Validate the entire user path: source/data → state → UI → action → result → persistence → resume behavior.

## Build, test and evidence

Use the repository's configured Android SDK/JDK/Gradle versions. Common local command:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

These are separate gates. A successful KSP or source check is not equivalent to Kotlin compilation. A unit-test count is not evidence that the app runs on device. CI setup failure before Gradle begins is an infrastructure failure, not a pass or an app compile failure.

For docs/scripts-only validation:

```bash
npm run lint
npm test
npm run build
```

The script suite and docs-link check do not compile Android. See [verification records](docs/qa/device-build-verification-2026-11-29.md) before citing any pass count.

**Current QA caveat (30 Nov 2026):** the most recent CI attempts reported in the project notes failed during the self-hosted Android Studio SDK / Java 17 setup. The current redesign commits have not been verified by a completed Kotlin compile, Android test run or fresh device screenshots. Do not describe the current UI as device-approved.

## Release and security notes

- Do not commit Gemini API keys, signing keys, credentials, personal diagnostic exports or secrets.
- Live Gemini usage requires the user's own configured API key and quota; do not imply that AI calls are free or guaranteed.
- The release workflow and signing configuration are defined in the repository. Read the actual workflow and Gradle config before creating or publishing a release.
- Never create a release from an unverified build.
- Treat generated AI learning content as fallible. Source provenance, transcript accuracy, evaluation validity and human review status must remain explicit.

## Status language

Use these labels consistently in issues, docs, PRs and reports:

- **Implemented:** code path exists. This label alone does not imply compile, test or device validation.
- **Source-verified:** fetched code or configuration confirms a specific implementation detail.
- **Tested:** named test actually ran and passed; cite the run, command and commit.
- **Device-verified:** the specific behavior was observed on a named device/build, with evidence.
- **Partial:** some behavior exists but the stated acceptance criteria are not met.
- **Not assessed:** no current evidence is available.
- **Blocked:** a named dependency prevents verification or completion.

Do not turn stale historical test counts into current results. Preserve dated snapshots and add corrections with dates.

## Working rules for contributors and agents

1. Read the relevant screen, state owner, controller, repository and tests before editing.
2. Preserve existing learning engines and business logic unless a change explicitly targets them.
3. Make the smallest coherent change that solves the underlying issue; avoid superficial overlays or duplicated state.
4. For navigation and immersive screens, reason about route and overlay state at the shell level.
5. Every meaningful behavior change should have a regression test where practical.
6. Re-fetch the changed file/commit to verify it landed on the intended branch.
7. Do not claim compilation, tests, screenshot review or device behavior without running the corresponding check.
8. Update the current-state doc and the relevant focused guide when behavior or architecture changes.
9. Keep historical QA documents as snapshots; append corrections instead of rewriting their evidence.
10. User-facing visual work requires real rendered screenshots and a reference comparison before acceptance.

## Repository history

The repository contains older product names, navigation structures, palette decisions, test counts and status reports. They are retained as history. When two documents disagree, use the following order:

1. Current code on `main` for what exists.
2. The latest dated owner decision for intended product direction.
3. Current-state documentation for consolidated context.
4. Traceability and QA records for evidence, respecting their dates.
5. Older snapshots for historical context only.

The project is under active redesign. This README intentionally avoids claiming a completed product transformation.
