# Premium media experience — implementation status (28 Nov 2026)

Branch `feat/premium-media-experience`, started from `main @ aaebed0` after fetching latest main.

## Implemented

### Native video, reachable from production
- `ZdfVideoStreamResolver.kt` reads the real `schema.org VideoObject.contentUrl` published on an approved ZDF video page and re-validates it with `VideoSourcePolicy` before use. No media URL is invented; non-approved pages keep the honest embed/external fallback.
- `VideoSourcePolicy` now permits `.m3u8` on the allowlisted ZDF CDN hosts (`zdfvod.akamaized.net`, `zdfvod-rwrtr.akamaized.net`) and exposes `isPermittedDirectMedia` / `isApprovedPublisherPage` so a fetched URL cannot bypass the allowlist.
- `VideoLearningPlayer.kt` uses Media3 ExoPlayer (HLS-capable) instead of `VideoView`: theatre/fullscreen, seek, speed, tappable reviewed transcript, transcript-to-seek, contextual word capture, position persistence in DataStore, lifecycle pause/resume, buffering/loading/error/offline/retry states.
- Production call sites (`ExploreScreen`, `VisualSessionBeat`) reach the native path automatically when the publisher declares a permitted stream.

### Audio player
- Artwork-led editorial hero from real episode metadata; cue-timestamp timeline (no fabricated waveform), elapsed/remaining time, real seek, ±10 s, speed, working sleep timer, synchronized highlighted transcript, tap-to-seek, word-context continuity, loading/offline/retry states, German labels, 48 dp targets.

### Article reader
- Editorial masthead, serif headline, capped reading column, drop cap, honest credited artwork, hairline progress, grouped controls, `DsStateView` loading/failure, and preserved word lookup, translation, save-word, bookmark, notes, immersive mode and text size.

### Session chrome and shared media layout
- Header/rows consolidated into one contextual line + quiet phase indicator; reason moved to an on-demand disclosure; telemetry footer and duplicate progress row removed; pause/tip/skip retained.
- Fixed the wrapped “Transkript” tab in the session media beat (`FlowRow`, single-line labels).

## Verification evidence

- `assembleDebug`: BUILD SUCCESSFUL.
- Targeted suites: `VideoMediaReliabilityTest`, `PodcastTranscriptPlayerTest`, `ArticleReaderInteractionTest`, `SessionChromeInteractionTest` — BUILD SUCCESSFUL (28 tests, 0 failures).
- Full `:app:testDebugUnitTest` at `aaebed0`: 1061 tests, 85 skipped, **2 failures** — `PodcastRssUrlValidationTest.feedParserSkipsEpisodeWithInsecureEnclosure` (Robolectric `XmlPullParserFactory` not mocked) and `MigrationChainTest.migration_15_to_23...` (missing Room schema 15 asset). Both were reproduced on an untouched `aaebed0` baseline worktree. The two newer `main` commits moved `MigrationChainTest` to `androidTest` and added the RSS test's Robolectric qualifier, so those two failures are resolved upstream.
- After merging current `main` (`9e2bbd4`), targeted suites remain green. The full suite becomes flaky under its 5-minute task timeout with `AppNotIdleException` in several untouched Compose tests (`CoachHomeScreenTest`, `StoryBranchSceneInteractionTest`, `UebenHubScreenTest`) and is not a trustworthy gate in this headless workspace; those tests pass in isolation.
- Rendered screenshots captured and inspected at realistic widths: `article_reader_editorial_390.png`, `article_reader_failed_390.png`, `podcast_player_editorial_320/390/840.png`, `listen_00_initial.png` (session media beat, after the wrapped-tab fix), `video_fallback_320/390/840dp.png`.
- Two compile blockers on `main` were fixed minimally: `GeminiApiClient.kt` used non-local `return@withContext` inside a non-inline lambda; `GeminiLiveSessionQueueTest.kt` called `Flow.toList` with an invalid argument.

## Status and remaining gaps

- **Native video:** implemented and wired to a real publisher stream declaration; **not device-verified** (no emulator/phone available, no real playback observed). Only the honest fallback and chrome were rendered headlessly.
- **Audio / article / session:** implemented, rendered screenshots inspected at 320/390/840 where captured; still **not device-verified** and not a full accessibility/TalkBack pass.
- The wider mission checklist (all hubs, second art set, global state system, global accessibility/reduced-motion sweep, credits everywhere, device-level validation) is **not complete** in this branch. This change focuses on the three media surfaces plus session chrome and one verified layout defect.
- Pre-existing test failures above remain on `main`; they were not weakened or deleted.
