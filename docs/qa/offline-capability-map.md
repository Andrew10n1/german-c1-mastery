# Offline capability map (§37)


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **27 Nov header is a frozen snapshot.** Since then: TTS timeouts landed (`7390b9a5`) and
  RSS cancellation landed (`d9459e50`).
- **NOT verified in this pass:** no compile, no test run, no CI, no device.

> **Last status (27 Nov 2026):** the offline behaviour audited below is unchanged in scope; the
> only relevant code change since the audit date is session warm-up now having an overall 8 s
> timeout so a stalled flow cannot block the session start (`d8aa421`). Re-run the audit on the
> v1.2.5 release build before trusting the FAIL rows on a device.

Audit date: 23 Nov 2026. Native Android app (Kotlin/Compose). Data layer: Room
(`AppDatabase`), bundled curriculum assets, SharedPreferences, RSS cache.

## What works offline today
- **Bundled curriculum & units** — all 46 units, quizzes, vocab, grammar decks load
  from assets (no network). ✅
- **Room persistence** — learner progress, SRS states, writing/speaking submissions,
  learning observations, mistake ledger, saved words. ✅
- **Vocabulary reviews (SRS)** — due-card queue + rating works fully offline. ✅
- **Grammar / infographic lessons** — bundled, no network. ✅
- **Saved words & reading highlights** — local Room + prefs. ✅
- **Settings, theme, profile, notifications prefs** — DataStore (`data/settings/AppPreferenceStores.kt`). ✅
- **RSS/podcast cache** — `PodcastRssClient` caches feeds; cached transcripts readable. ✅
- **Whisper inference** — runs locally when the verified model is installed; generating a
  transcript still requires fetching the episode's direct audio URL, and page-only sources
  cannot be transcribed by this path.
- **Authentic article reader** — requires network to fetch the original; fails honestly
  with "Nicht als Volltext verfügbar" + external fallback link. ✅ (honest failure)
- **Offline assessment queue** — `OfflineAssessmentQueueEntity` + retry path. ✅

## What requires connectivity
- **Gemini AI evaluation** (writing/speaking coaching, adaptive drills, orchestration)
  — fails with a user-facing error; progress preserved. ✅ (honest failure)
- **TTS / Gemini Live voice** — requires network. ✅ (honest failure)
- **Fresh podcast feed refresh** — uses cached feed when offline.
- **Native article full-text fetch** — now cached: Room v19 `cached_article_bodies`
  + `CachedArticleDao` + `NativeArticleRepository.loadWithCache()` persist fetched
  bodies and serve them offline with an "Offline gespeichert" badge. ✅
- **Media playback** — streams; no download. Spec does NOT require media downloads
  (§37 lists reading/vocab/reviews/grammar/history/settings/exercises only).

## Gaps vs §37
1. **Article body cache** — CLOSED 23 Nov 2026: Room v19 table + DAO + cache-first
   load path; migration 18→19 verified by the test suite.
2. **Offline state surface** — CLOSED 23 Nov 2026: `ConnectivityMonitor.onlineFlow()`
   (ConnectivityManager/NetworkCallback) drives a non-blocking global banner in
   `MainActivity` with an honest "offline — KI functions need connection" label.
3. **Cancellation/retry coverage** — still open: systematic audit of in-flight
   AI/media jobs on disconnect not done (one instance fixed: story silent-stall).

## Recommendation
No further infrastructure is recommended for the two closed items above. Continue the
cancellation/retry audit for in-flight AI and media jobs. No media-download requirement exists
in §37.
