# Offline capability map (§37)

Audit date: 23 Nov 2026. Native Android app (Kotlin/Compose). Data layer: Room
(`AppDatabase`), bundled curriculum assets, SharedPreferences, RSS cache.

## What works offline today
- **Bundled curriculum & units** — all 35 units, quizzes, vocab, grammar decks load
  from assets (no network). ✅
- **Room persistence** — learner progress, SRS states, writing/speaking submissions,
  learning observations, mistake ledger, saved words. ✅
- **Vocabulary reviews (SRS)** — due-card queue + rating works fully offline. ✅
- **Grammar / infographic lessons** — bundled, no network. ✅
- **Saved words & reading highlights** — local Room + prefs. ✅
- **Settings, theme, profile, notifications prefs** — SharedPreferences. ✅
- **RSS/podcast cache** — `PodcastRssClient` caches feeds; cached transcripts readable. ✅
- **Authentic article reader** — requires network to fetch the original; fails honestly
  with "Nicht als Volltext verfügbar" + external fallback link. ✅ (honest failure)
- **Offline assessment queue** — `OfflineAssessmentQueueEntity` + retry path. ✅

## What requires connectivity
- **Gemini AI evaluation** (writing/speaking coaching, adaptive drills, orchestration)
  — fails with a user-facing error; progress preserved. ✅ (honest failure)
- **TTS / Gemini Live voice** — requires network. ✅ (honest failure)
- **Fresh podcast feed refresh** — uses cached feed when offline.
- **Native article full-text fetch** — cached? Currently re-fetches; no offline cache
  of article bodies. GAP.
- **Media playback** — streams; no download. Spec does NOT require media downloads
  (§37 lists reading/vocab/reviews/grammar/history/settings/exercises only).

## Gaps vs §37
1. **Article body cache** — `NativeArticleRepository` does not persist fetched bodies;
   offline re-open re-fetches and fails. Recommended: cache body in Room keyed by URL.
2. **Offline state surface** — no global "offline" indicator; individual features fail
   honestly but the app doesn't announce connectivity loss. Recommended: a small
   connectivity banner in the session shell.
3. **Cancellation/retry coverage** — systematic audit of in-flight AI/media jobs on
   disconnect not done (one instance fixed: story silent-stall).

## Recommendation
Add a Room table `cached_article_bodies (url PK, body, fetchedAt)` and a connectivity
flow feeding a non-blocking banner. No media-download requirement exists in §37.
