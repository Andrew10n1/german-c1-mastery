# Immersive Content & Learning Audit — Ä German C1 Mastery

**Repository:** https://github.com/Andrew10n1/german-c1-mastery  
**Branch:** main (clean, up to date with origin/main)  
**HEAD:** 891e60b "Index core product experience requirements"  
**Audit date:** 27 Nov 2026  
**Auditor:** Learning engine & integration agent (parallel to visual-design agent)  
**Constraint honored:** No application code edited during this initial audit.

---

## 1. Executive verdict

Ä does **not yet deliver** a genuinely exceptional, end-to-end immersive German-learning experience. The codebase contains **real, working, and in several cases device-verified subsystems** (authentic RSS/podcast discovery and playback, article text extraction, tap-to-save vocabulary with SRS, a content trust gate, coach debrief with visible adaptation). However, these subsystems are **partially disconnected, partially mocked, and partially superficial** when measured against the product vision in `docs/MASTER-SPEC.md`.

The gap is not in ambition — the spec and much of the architecture are excellent — but in **integration completeness, media-surface parity, and honest rendering of what is actually implemented vs. merely planned.**

### Overall assessment

| Dimension | Status | Summary |
|---|---|---|
| Authentic content discovery | **Partial / working** | Real RSS feeds + curated catalog + live podcast streaming verified on device. Some curated entries intentionally lack feed URLs ("Kein-Fabrication-Regel") and open externally only. |
| Article reading | **Implemented but limited** | Real article text extraction from publisher pages; serif reader with tap-to-explain; save-to-vocab. Extraction is brittle (ld+json / `<article>` regex) and paywalled/short articles honestly fail to an external link. |
| Audio / podcasts | **Strong, verified** | Real MP3 streaming from live RSS feeds (Moove, Rasenfunk, SWR Wissen, DLF, Tagesschau 100s) verified on physical Galaxy S23 Ultra. Transcript via publisher or on-device Whisper. Speed, seek, segments work. |
| Video | **Weak / superficial** | **No native video player.** Videos are opened via `PublisherMediaPage` = Android `WebView` embedding publisher pages, or external links. Curated VTT transcripts exist for exactly 3 ZDF Global Politix videos in `assets/c1_video_transcripts.json`. No caption synchronization, no video-derived vocab capture in-reader, no fullscreen immersive video surface. |
| Vocabulary capture | **Implemented** | Tap/long-press → AI contextual gloss → explicit save → deduplicated Room entity → SRS review. End-to-end flow exists and is wired through `MainViewModel.saveTappedWord()`. |
| Visual-based learning | **Partial** | Visual beat types and visual-lesson modules exist; some genuine visual teaching (sentence bracket arch, participle tree). But much of the "visual" layer is ambient decoration (particle drift, theater glow, stage backdrops) rather than purposeful visual models. |
| Learning integration | **Partially connected** | Planner → JourneyComposer → SessionController → CoachDebrief → adaptation loop exists in code. Cross-activity evidence aggregation works. But the seven-phase anchor-first loop (§7.8) is not yet globally guaranteed; optimizer may omit phases. |
| Learning quality | **Partial** | ContentGate 12-step validation exists; C1 pattern lexicon validates difficulty. However, some comprehension-probe context snippets are explicitly labeled "KI-generiertes, fiktives Sprachbeispiel" (not from the actual authentic content), undermining source-groundedness. |

**Bottom line:** The foundation is real and substantial. The app is **not** a collection of fake screens — it has genuine network retrieval, real media playback, persisted learner evidence, and an adaptive planner. But it is **not yet an integrated immersive product**: video is a WebView fallback, some quiz content is fictional rather than source-grounded, and the full Discover→Input→Language→Listen→Produce→Refine→Retain loop around one authentic anchor is not consistently delivered across all session paths.

---

## 2. Strongest existing experiences

These are implementations worth preserving and building on.

### 2.1 Authentic podcast discovery + real audio playback (P0 strength)

**Files:**
- `app/src/main/java/com/example/audio/PodcastRssClient.kt` — 8 live RSS feeds (Moove, Rasenfunk, SWR Wissen, Tagesschau 100s, DLF Der Tag, Deutschland3000, BR Radiowissen). Parses XML, extracts audio enclosures + `podcast:transcript` URLs. Caches to disk with TTL. Verified live 2026-11-22/24.
- `app/src/main/java/com/example/audio/HybridC1AudioController.kt` — `MediaPlayer`-based streaming of remote MP3s + synthesized Gemini WAV for dialogues/missions. Seek, ±10s jumps, speed 0.75–1.45×, position ticker, error handling.
- `app/src/main/java/com/example/ui/components/PodcastTranscriptPlayer.kt` — Full player UI: title/source/duration/progress slider, seek, speed cycling, play/pause, segment looping, transcript (publisher or Whisper), auto-follow scroll, tappable words, workflow modes (Hören/Fragen/Transkript/Zusammenfassen/Argumente/Reagieren).
- `app/src/main/assets/c1_year_authentic_missions.json` — Authentic listening missions with `authenticityVerified: true`, `podcastFeedId`, real collocations, comprehension probes, speaking/writing transfer prompts.

**Evidence:** `PodcastPlaybackProbeTest` — physical-device probe on Galaxy S23 Ultra (API 37) streamed a live Moove RSS episode; playback started and position advanced. `ContentTrustGateTest` verifies gate logic. All 46 configured lesson audio URLs returned HTTP 200/206 to a one-byte Range request (per traceability doc).

**Why strong:** Real German audio from real publishers, honestly labeled, with playback controls that actually work on a device. This is the closest thing the app has to a "premium media experience."

### 2.2 Article text extraction + editorial reader

**Files:**
- `app/src/main/java/com/example/data/resource/NativeArticleRepository.kt` — Extracts article body from publisher pages (ld+json `articleBody` or `<article>` tag regex), enforces `isAccessibleForFree != false`, rejects paywalled/short text honestly, extracts lead image (og:image / ld+json), caches to Room via `CachedArticleDao`.
- `app/src/main/java/com/example/data/resource/PublicLearningSourceFetch.kt` — Bounded HTTPS fetch (1.5 MB), public-address DNS guard, no cookies/credentials, 4-redirect limit.
- `app/src/main/java/com/example/ui/screens/ArticleReader.kt` — Serif reading body, drop-cap lede, annotation rail, reading-progress bar, adjustable text size (80–160%), bookmark + notes (persisted per article via DataStore), immersive mode (one-tap hides controls), honest "Nicht als Volltext verfügbar" failure + external fallback, `Original öffnen` CTA.
- `ui-components/src/main/java/com/example/ui/components/TappableGermanText.kt` — `TappableGermanText` (single-tap word / long-press collocation phrase), `ui-visual-learning/src/main/java/com/example/ui/components/WordTapComponents.kt` — `WordMeaningSheet` (lemma, translation, meaning, register, example, context sentence, source attribution, "KI-generiert" provenance pill, sentence translation on demand, TTS speak word).

**Why strong:** The reader feels editorial, not like a generic screen. Extraction is honest about paywalls and short articles. Tap-to-save feeds the real vocabulary system.

### 2.3 Vocabulary capture → SRS → review (genuine end-to-end flow)

**Files:**
- `app/src/main/java/com/example/domain/vocabulary/PersonalVocabularyRepository.kt` — `lookup()` (AI contextual gloss via `AdaptiveGeminiJsonClient`, 30s timeout, validates status == "complete", requires word containment in sentence), `save()` (deduplicated by `lemma|meaningDe|targetLanguage` fingerprint, persists `SavedWordSenseEntity` with context sentence, source title/URL, provenance, capture timestamp), `review()` (SRS via `PsychometricMathEngine.computeCustomSrsNextState`), `remove()`.
- `app/src/main/java/com/example/domain/vocabulary/GermanWordTapTargets.kt` — UTF-16 offset tokenization, `phraseAround()` long-press collocation expansion (max 4 tokens, phrase-glue set).
- `app/src/main/java/com/example/ui/MainViewModel.kt` — `lookupTappedWord()`, `saveTappedWord()`, `reviewSavedWord()`, `removeSavedWord()`, `savedWords` flow.

**Why strong:** This is one of the few genuinely complete loops: tap → explanation → translation → explicit save (never auto-save) → deduplicated persisted item → SRS review → retrieval training. Context, source, and capture date are retained.

### 2.4 Content trust gate (provenance, fails closed)

**Files:**
- `app/src/main/java/com/example/domain/engine/ContentTrustGate.kt` — `gate()` filters reading passages (source non-blank, not a URL, non-blank text, comprehension tasks, CEFR B2/C1) and listening missions (`authenticityVerified`, named source, direct approved-host URL OR registered live-verified feed, non-blank transcript, valid segment). Fails closed: items without provenance are dropped.
- Trusted audio hosts: `swr-pd.ard-mcdn.de`, `podcast-mp3.dradio.de`, `ondemand-mp3.dradio.de`, `pdodswr-a.akamaihd.net`, `radiodownloaddw-a.akamaihd.net`, `download.deutschlandfunk.de`, `audio.podigee-cdn.net`.

**Why strong:** Explicitly designed to prevent fabricated sources/transcripts from reaching the selection path. This directly implements §7.13/§47.19.

### 2.5 Coach debrief + visible adaptation (evidence-based, not a score screen)

**Files:**
- `app/src/main/java/com/example/domain/engine/CoachDebriefEngine.kt` + `CoachFeedbackPolicy.kt` — Six feedback elements (strength, weakness, pattern, correction, retention, action). "Mein Plan für dich" with Ja/Anpassen/Feedback. `CoachFeedbackPolicy` applies "mehr Sprechen"/"mehr Schreiben"/"weniger Grammatik"/"kürzere Sessions"/"leichteres Hören"/"schwerere Inhalte"/"anderes Thema".
- Persisted in DataStore (`coach_feedback_requests_v1`, `coach_last_debrief_v1`), restored at app start. Requests older than 14 days stop steering.

**Evidence:** `CoachFeedbackPlanImpactTest` — engine-level proof that learner responses change the plan.

---

## 3. Weakest experiences

### 3.1 Video: no native player, no captions, no immersive viewing

This is the **single weakest media surface.**

**Files:**
- `app/src/main/java/com/example/ui/components/PublisherMediaPage.kt` — Android `WebView` embedding publisher pages (YouTube nocookie, ZDF, ARTE, SWR, DW, Deutschlandfunk Kultur). `APPROVED_PUBLISHER_HOSTS` allowlist. Height fixed at 280 dp. Playback is publisher-controlled; no app-level seek/speed/captions.
- `app/src/main/java/com/example/data/resource/VideoTranscriptRepository.kt` — Loads curated VTT transcripts from `assets/c1_video_transcripts.json` (exactly 3 ZDF Global Politix videos, `review: reviewed_transcript`). `matchEntry()` matches by resource URL; `NotServed` returns honest "Dieses Video hat noch keinen kuratierten Transkript-Eintrag."
- `app/src/main/java/com/example/ui/screens/VisualSessionBeat.kt` (pilot video step, lines ~1018-1053) — Shows video title/task, `PublisherMediaPage` embed (260 dp), `DsGhostAction` "Video öffnen" → external link, `PilotMediaQuizCard`. No fullscreen, no caption sync, no tappable words in video.

**Gap vs. spec (§11, §47.20.D, §47.19.B):** No in-app video player with controls, no fullscreen/immersive viewing, no synchronized captions/subtitles, no transcript playback highlighting, no video-derived vocabulary capture in the reader, no video-derived comprehension activities integrated into the session loop. Videos are either WebView embeds (publisher-controlled, no app control) or external links.

### 3.2 Some comprehension content is AI-fictional, not source-grounded

**Evidence:** `app/src/main/assets/c1_year_authentic_missions.json`, mission `auth_tagesschau_01`:
- `transcriptDe`: "KI-generierter, fiktiver Übungskontext. Kein Transkript einer veröffentlichten oder aktuellen Folge." (AI-generated fictional practice context. Not a transcript of a published or current episode.)
- `comprehensionProbes[0].contextSnippet`: "KI-generiertes, fiktives Sprachbeispiel. Kein Zitat aus der aktuellen Folge." (AI-generated fictional language example. Not a quote from the current episode.)
- `practiceTextProvenance`: "KI-generierte Übungsaufgabe; Audio läuft über den echten Podcast-Feed der Quelle (RSS), kein übernommenes Transkript."

**Gap vs. spec (§7.13, §47.19.E):** "No fabricated transcripts; when a provider exposes no transcript, say so rather than invent one." "Do not invent transcripts." The audio is real (live RSS feed), but the transcript and comprehension context are explicitly fictional AI-generated text, not derived from the actual episode. This undermines source-grounded listening comprehension — learners answer questions about fictional text while listening to real audio they may not be able to verify.

### 3.3 The seven-phase anchor-first loop (§7.8) is not globally guaranteed

**Files:**
- `app/src/main/java/com/example/domain/engine/DailySessionPlanner.kt` — Builds the 7-phase blueprint (Discover→Input→Language→Listen→Produce→Refine→Retain).
- `app/src/main/java/com/example/domain/engine/JourneyComposer.kt` — Composes activities per phase with dependency gating, depth variants, honest underfill.
- `app/src/main/java/com/example/domain/engine/StintSequenceOptimizer.kt` — Stamps phase/profile/objective/anchor onto beats as metadata after EVPM ranking.

**Gap:** Per the traceability doc (§07 row): "The article path still lacks separate LANGUAGE and RETAIN stages; other session paths do not guarantee the five-stage article path or all seven phases. The optimizer may omit phases without eligible beats. A global composer with a shared source, language focus, assessed production/refinement and delayed retrieval is not implemented." The loop is **metadata, not guaranteed delivery.**

### 3.4 Content discovery is feed-dependent with no native licensed full-text reading breadth

**Files:**
- `app/src/main/java/com/example/data/resource/GermanLearningResourceDiscovery.kt` — 6 default RSS feeds + ~30 curated resources. `discoverForExplore()` fetches live feeds, falls back to cache/stale. `NativeArticleRepository.load()` rejects `preferOriginal` resources (graphics/rights) — those open externally only.

**Gap:** Many high-value C1 sources (ZEIT, ZEITmagazin, bpb infografiken, Destatis, DLRmagazin, SRF Einstein, etc.) are `preferOriginal: true` — they open in a browser, not in the app's internal reader. The app cannot deliver an internal reading experience for these. Discovery is honest about this, but the immersive reading experience is not available for a large portion of the catalog.

**Status update (30 Nov 2026, after `44b2f4a3` and the routing fix in this change):** `preferOriginal` article-like sources no longer open a browser from Entdecken. `NativeArticleRepository.load()` still refuses a text-reduced copy on rights grounds, so `ExploreScreen.exploreOpenRoute` sends them to the in-app study card instead — curated German description with word taps, access note, and a primary "Original öffnen (extern)" button. The reader is reserved for sources whose text may be reproduced; its failure state keeps the provider link for paywalled or fetch-failed reads. This narrows P1-2 from "no in-app experience" to "no in-app full text, by design": the rights limit stands, but the card is a real learning surface rather than a link-out.

### 3.5 Visual layer mixes genuine teaching with ambient decoration

**Files:**
- `app/src/main/java/com/example/ui/screens/VisualSessionBeat.kt` — `SessionAmbientBackdrop`, `SceneStageBackdrop`, `particleDrift(color = palette.goldAccent, count = 10, ...)`, `theaterAlpha` infinite animation. These are **decorative**, not pedagogical.
- `app/src/main/java/com/example/ui/components/UnitVisualLearningExperience.kt` — `UnitVisualDeck` with steps, motionSpec revealOrder, context transforms, recall/puzzle stages. This is **genuine visual teaching** (explanation → comparison → retrieval).
- `app/src/main/java/com/example/domain/engine/ContentGate.kt` — `evaluateSlide()` validates slide educational value (before/after transformation, highlight rule, key insight, micro-example, common trap, C1 relevance).

**Gap:** The visual system exists but is inconsistent. Some beats teach through diagrams/transformations; others use particle effects and glow backdrops that add no comprehension value. The spec (§21.2, §47.16.A) is clear: "Visuals must communicate a specific learning point... Decorative graphics without learning value do not count."

### 3.6 Video-derived learning activities are absent

**Gap:** No video-derived vocab capture, no video comprehension questions tied to actual caption content, no shadowing/reconstruction from video. The 3 reviewed video transcripts exist in assets but are only rendered as a read-only list in `ExploreScreen.ResourceStudyCard` (lines ~688-713) — not integrated into the session player or video viewing flow.

### 3.7 No native fullscreen video or immersive media surface

**Gap:** `PublisherMediaPage` uses a fixed-height (280 dp) WebView. No ExoPlayer/Media3 integration (the traceability doc notes "Stack migration (Media3/Retrofit/Serialization) remains an owner decision"). No fullscreen toggle, no picture-in-picture, no background audio for video.

---

## 4. P0 / P1 / P2 / P3 findings

### P0 (blocking — core vision not delivered)

| # | Finding | Evidence | Spec reference |
|---|---|---|---|
| P0-1 | **No native video player.** Video = WebView publisher embed or external link. No controls, fullscreen, captions, or sync. | `PublisherMediaPage.kt` (WebView, 280 dp fixed height); `VisualSessionBeat.kt` video step | §11.2, §47.20.D, §47.19.B |
| P0-2 | **Some listening comprehension content is AI-fictional, not source-grounded.** Transcripts and probe contexts labeled "KI-generiert, fiktiv" while real audio plays. | `c1_year_authentic_missions.json` `auth_tagesschau_01` transcript/probe snippets | §7.13, §47.19.E |
| P0-3 | **Seven-phase anchor loop not guaranteed.** Planner/composer may omit LANGUAGE/RETAIN stages; optimizer may drop phases. | `DailySessionPlanner.kt`, `JourneyComposer.kt`, traceability §07 row | §7.8–7.9, §7.13 |

### P1 (high — major experience gaps)

| # | Finding | Evidence | Spec reference |
|---|---|---|---|
| P1-1 | **Video transcripts exist for only 3 videos**, not integrated into viewing/session flow. | `c1_video_transcripts.json` (3 ZDF Global Politix entries); `VideoTranscriptRepository.kt` | §11.3, §47.20.E |
| P1-2 | **Large portion of catalog is `preferOriginal`** — opens externally, no internal reading experience. **30 Nov 2026:** opens the in-app study card instead; no full text by design — see the status update in §3.4. | `c1_content_sources.json` (~20 curated + feed entries with `preferOriginal: true`) | §47.19.B |
| P1-3 | **Article extraction is regex-based** (ld+json / `<article>`), brittle against publisher markup changes; paywalled/short articles honestly fail but no retry/alternative source. | `NativeArticleRepository.kt` parse() | §47.19.A |
| P1-4 | **Visual layer is inconsistent** — genuine teaching (UnitVisualLearningExperience) mixed with ambient decoration (particleDrift, theater glow, backdrops). | `VisualSessionBeat.kt` SessionAmbientBackdrop/particleDrift; `UnitVisualLearningExperience.kt` | §21.2, §47.16.A |
| P1-5 | **No video-derived vocabulary capture** — can't tap words in video captions and save to vocab. | `ResourceStudyCard` renders transcript cues as read-only `TappableGermanText` but no save integration into video flow | §47.19.C |

### P2 (medium — polish and parity)

| # | Finding | Evidence | Spec reference |
|---|---|---|---|
| P2-1 | **Podcast transcript via Whisper requires explicit model download** (large, WLAN recommended) — not automatic; some episodes have no transcript at all. | `PodcastTranscriptPlayer.kt` (showModelDownloadConfirm, WhisperRecognizer.isNativeAvailable check) | §47.20.C |
| P2-2 | **Reader text-size adjustment not persisted globally** — per-article only, via DataStore keyed by article URL. | `ArticleReader.kt` (readerDataStore keyed by articleKey) | §13.1 |
| P2-3 | **No sentence-level translation persistence** — `lastTranslatedSentence` is in-memory only. | `MainViewModel.kt` `lastTranslatedSentence` | §13.2 |
| P2-4 | **No reading speed / words-per-minute tracking** — reading time estimated, not measured. | `ArticleReader.kt` `readingMinutes` (words/200) | §13 |

### P3 (low — nice-to-have)

| # | Finding | Evidence | Spec reference |
|---|---|---|---|
| P3-1 | **No offline article download for `preferOriginal` sources** (rights-restricted, honest). | `NativeArticleRepository.load()` rejects preferOriginal | §37 |
| P3-2 | **Theme icon / accent changes immediate but no visual transition polish** | `MainViewModel.kt` selectAccentStyle | §28.3 |
| P3-3 | **No native video captions UI** (WebView exposes publisher captions only) | `PublisherMediaPage.kt` | §47.20.D |

---

## 5. Exact code evidence and file locations

### 5.1 Authentic content discovery

| What | File | Lines | Status |
|---|---|---|---|
| RSS feed definitions (6 default feeds) | `app/src/main/java/com/example/data/resource/GermanLearningResourceDiscovery.kt` | 148-214 | Working, live URLs |
| Curated resources (~30: Easy German, ARTE, Terra X, ZEIT, DLF, DW, grammis, Duden, fluter, Nachrichtenleicht, etc.) | `app/src/main/java/com/example/data/resource/GermanLearningResourceDiscovery.kt` | 216-288 | Working |
| Asset-based sources (`c1_content_sources.json`, `c1_repo_bundle.json`) | `app/src/main/java/com/example/data/resource/GermanLearningResourceDiscovery.kt` | 298-410 | Working; asset exists at `app/src/main/assets/c1_content_sources.json` |
| Live feed fetching + cache + stale fallback | `GermanLearningResourceDiscovery.kt` `fetchFeed()` | 623-678 | Working, 8 KB / 60-item bounds |
| Feed URL validation (allowedHosts, HTTPS only) | `GermanLearningResourceDiscovery.kt` `validatedArticleUrl()` | 718-724 | Working |
| Podcast feed specs (7 live feeds) | `app/src/main/java/com/example/audio/PodcastRssClient.kt` | 39-92 | Working, verified live |
| Podcast episode parsing (audio enclosure, transcript URL, pubDate, duration) | `PodcastRssClient.kt` `parseRssReader()` | 200-293 | Working |
| Content trust gate (fails closed) | `app/src/main/java/com/example/domain/engine/ContentTrustGate.kt` | 20-104 | Working, unit-tested |
| Trusted audio host allowlist | `ContentTrustGate.kt` | 23-31 | Working |
| Resource verification states | `GermanLearningResourceDiscovery.kt` `ResourceVerificationState` | 64-80 | Working |

### 5.2 Article reading

| What | File | Lines | Status |
|---|---|---|---|
| Article text extraction (ld+json / `<article>` regex) | `app/src/main/java/com/example/data/resource/NativeArticleRepository.kt` | 56-85 | Working, brittle |
| Paywall / access restriction detection | `NativeArticleRepository.kt` | 62-64, 79-81 | Working, honest failure |
| Lead image extraction (og:image / ld+json) | `NativeArticleRepository.kt` | 98-137 | Working |
| Bounded HTTPS fetch | `app/src/main/java/com/example/data/resource/PublicLearningSourceFetch.kt` | 13-70 | Working |
| Offline article cache (Room) | `app/src/main/java/com/example/data/local/CachedArticleDao.kt` | 1-19 | Working |
| Editorial reader UI (serif, drop-cap, progress, text size, bookmark, notes, immersive) | `app/src/main/java/com/example/ui/screens/ArticleReader.kt` | 1-441 | Working |
| Tap-to-explain word/phrase | `ui-components/src/main/java/com/example/ui/components/TappableGermanText.kt` | `TappableGermanText()` | Working |
| Word meaning sheet (contextual gloss, provenance, save, TTS, sentence translation) | `ui-visual-learning/src/main/java/com/example/ui/components/WordTapComponents.kt` `WordMeaningSheet()` | `WordMeaningSheet()` | Working |
| Article open flow (ViewModel) | `app/src/main/java/com/example/ui/MainViewModel.kt` | 864-890 | Working |

### 5.3 Audio and podcasts

| What | File | Lines | Status |
|---|---|---|---|
| Real MP3 streaming (MediaPlayer) | `app/src/main/java/com/example/audio/HybridC1AudioController.kt` | 225-258 (`togglePodcastStream`), 467-507 (`streamRemoteMp3`) | Working, device-verified |
| Seek, ±10s, speed 0.75–1.45×, position ticker | `HybridC1AudioController.kt` | 289-331, 509-525 | Working |
| Podcast player UI (transcript, auto-follow, workflow modes) | `app/src/main/java/com/example/ui/components/PodcastTranscriptPlayer.kt` | 1-920 | Working |
| Transcript: publisher first, then Whisper ASR local | `PodcastTranscriptPlayer.kt` (asr.loadAvailable/createLocalTranscript) | 160-224, 829-872 | Working (Whisper needs download consent) |
| Segment looping | `PodcastTranscriptPlayer.kt` (segmentLoopEndMs) | 138, 359-373, 733 | Working |
| Physical device playback verification | `app/src/test/java/com/example/audio/SpeechPipelineE2eTest.kt`, traceability doc | — | Verified on Galaxy S23 Ultra |

### 5.4 Video

| What | File | Lines | Status |
|---|---|---|---|
| Publisher page embed (WebView) | `app/src/main/java/com/example/ui/components/PublisherMediaPage.kt` | 1-110 | Working but publisher-controlled |
| Approved publisher hosts for embed | `PublisherMediaPage.kt` | 23-37 | Working |
| YouTube nocookie conversion | `PublisherMediaPage.kt` `mediaUri()` | 39-49 | Working |
| Curated video transcripts (3 ZDF Global Politix) | `app/src/main/assets/c1_video_transcripts.json` | 1-50+ | Working (3 videos only) |
| Video transcript lookup by URL | `app/src/main/java/com/example/data/resource/VideoTranscriptRepository.kt` | 1-44 | Working |
| Video step in pilot session (embed + external link + quiz) | `app/src/main/java/com/example/ui/screens/VisualSessionBeat.kt` | 1018-1053 | Partial (no player controls) |
| Video study card in Explore | `app/src/main/java/com/example/ui/screens/ExploreScreen.kt` `ResourceStudyCard()` | 591-762 | Partial (read-only transcript list) |
| **NATIVE VIDEO PLAYER** | **None found** | — | **Not implemented** |
| **ExoPlayer / Media3 integration** | **None found** | — | **Not implemented** (traceability doc: "Stack migration (Media3...) remains an owner decision") |

### 5.5 Vocabulary capture

| What | File | Lines | Status |
|---|---|---|---|
| Word/phrase tap targets (single + long-press collocation) | `app/src/main/java/com/example/domain/vocabulary/GermanWordTapTargets.kt` | 31-86 | Working |
| AI contextual gloss lookup | `app/src/main/java/com/example/domain/vocabulary/PersonalVocabularyRepository.kt` `lookup()` | 102-132 | Working (30s timeout, validates AI output) |
| Deduplicated save (lemma|meaning|language fingerprint) | `PersonalVocabularyRepository.kt` `save()` | 135-145 | Working |
| Persisted entity (context, source, timestamp, provenance) | `PersonalVocabularyRepository.kt` `save()` + `SavedWordSenseEntity` | 140-142 | Working |
| SRS review (PsychometricMathEngine) | `PersonalVocabularyRepository.kt` `review()` | 179-196 | Working |
| ViewModel wiring (lookup/save/review/remove/dismiss) | `app/src/main/java/com/example/ui/MainViewModel.kt` | 892-930 | Working |
| Word meaning sheet save CTA | `ui-visual-learning/src/main/java/com/example/ui/components/WordTapComponents.kt` `WordMeaningSheet()` | `WordMeaningSheet()` | Working |

### 5.6 Visual-based learning

| What | File | Lines | Status |
|---|---|---|---|
| Visual beat types (lesson/story/memory/production/situation/media/transfer) | `app/src/main/java/com/example/ui/screens/VisualSessionBeat.kt` | 401-422 | Working |
| Visual lesson module rendering | `VisualSessionBeat.kt` `renderVisualLessonBeat()` | 631-1016 | Working |
| Unit visual deck (steps, context transforms, recall, puzzle) | `app/src/main/java/com/example/ui/components/UnitVisualLearningExperience.kt` | 1-80+ | Working |
| Visual slide content gate (educational value, C1 relevance) | `app/src/main/java/com/example/domain/engine/ContentGate.kt` `evaluateSlide()` | 542-574 | Working |
| Ambient decoration (particleDrift, theater glow, backdrops) | `VisualSessionBeat.kt` SessionAmbientBackdrop/SceneStageBackdrop/particleDrift | 222-233, 260-269, 284-289 | Present but non-pedagogical |
| Visual modules (Relativsatz sentence bracket, Passiv/Partizip tree) | Traceability doc §07.11; `C1CurriculumRepository` | — | Working (pilot) |

### 5.7 Learning integration

| What | File | Lines | Status |
|---|---|---|---|
| Daily session planner (7-phase blueprint) | `app/src/main/java/com/example/domain/engine/DailySessionPlanner.kt` | — | Working (metadata) |
| Journey composer (dependency-gated, depth variants, honest underfill) | `app/src/main/java/com/example/domain/engine/JourneyComposer.kt` | 1-169 | Working, 12 unit tests |
| Session controller (pause/resume/skip/complete/idempotent) | `app/src/main/java/com/example/domain/engine/SessionController.kt` | 1-96 | Working, unit-tested |
| Session player screen | `app/src/main/java/com/example/ui/screens/SessionPlayerScreen.kt` | 1-517 | Working |
| Coach debrief + visible adaptation | `app/src/main/java/com/example/domain/engine/CoachDebriefEngine.kt`, `CoachFeedbackPolicy.kt` | — | Working, tested |
| Learner feedback persistence (DataStore) | `MainViewModel.kt` coachFeedbackRequests/lastCoachDebrief | 337-343, 470-474 | Working |
| Evidence aggregation (MasteryEventEntity + LearningObservationEntity → skill model) | `app/src/main/java/com/example/data/local/` (DiagnosticDao, etc.) | — | Working |
| Authentic lesson engine (7 stages around trust-gated anchor) | `app/src/main/java/com/example/domain/engine/AuthenticLessonEngine.kt` | — | Working (content estimate; execution pending per traceability) |

### 5.8 Learning quality

| What | File | Lines | Status |
|---|---|---|---|
| Content gate (12-step validation: structure, schema, grammar, semantics, context, answer, distractors, difficulty, C1 relevance, duplicates, naturalness, educational value) | `app/src/main/java/com/example/domain/engine/ContentGate.kt` | 246-587 | Working |
| C1 pattern lexicon (nominalization, Konjunktiv, sentence structure, Nomen-Verb, modal particles, rhetoric) | `ContentGate.kt` `C1PatternLexicon` | 151-218 | Working |
| Difficulty profiles (tiers 1-4) | `ContentGate.kt` `DifficultyProfile` | 224-240 | Working |
| Authentic missions (verified, real feed, fictional transcript noted) | `app/src/main/assets/c1_year_authentic_missions.json` | 1-100+ | Working (content partially fictional) |
| Vocab gate | `ContentGate.kt` `evaluateVocab()` | 476-510 | Working |

---

## 6. User impact

### What works well (users can actually do this)

1. **Listen to real German podcasts** from ARD/ZDF/DLF/SWR with playback controls, transcripts (publisher or on-device Whisper), and segment replay. Verified on a physical device.
2. **Read real articles** from publisher pages in an editorial reader with serif typography, adjustable text size, progress, bookmark, notes, and immersive mode.
3. **Tap any word** in an article or transcript, get a contextual AI explanation with translation, example, and source attribution, then explicitly save it to a deduplicated vocabulary system that schedules SRS review.
4. **Complete a session** with pause/skip/hint/ETA controls, and end with an AI coach debrief that explains strengths/weaknesses and shows a visible plan for the next session ("Mein Plan für dich") that the learner can accept or adjust.
5. **Explore authentic content** categorized by format (Magazin/Artikel/Videos/Podcasts) with topic/source filters, verification-state badges (Live/Cache/Stale), and honest source attribution.

### What is broken or superficial (user-facing)

1. **Video is second-class.** Users tap a video and either get a publisher-controlled WebView embed (no app-level controls, no fullscreen, no captions sync) or are sent to an external browser. There is no immersive video learning surface. This directly contradicts the product vision's "video" pillar.
2. **Some listening questions are about fictional text.** A user listens to a real Tagesschau episode but answers comprehension questions based on AI-generated fictional context ("KI-generiertes, fiktives Sprachbeispiel. Kein Zitat aus der aktuellen Folge."). They cannot verify their answer against what they actually heard.
3. **Many catalog items open externally.** ZEIT, ZEITmagazin, bpb infografiken, Destatis, DLRmagazin, SRF Einstein, and others are `preferOriginal: true` — the app honestly says "open at the provider," but the user never gets the immersive in-app reading experience the vision promises. **30 Nov 2026:** these open the in-app study card (curated description, word taps, provider one tap away) — see §3.4.
4. **The seven-phase connected loop is not guaranteed.** A user may start a session expecting Discover→Input→Language→Listen→Produce→Refine→Retain around one anchor, but the optimizer may omit phases. The experience feels like a playlist, not a connected journey.
5. **Visuals are inconsistent.** Some screens teach through genuine diagrams and transformations; others use particle effects and glow backdrops that are decorative, not pedagogical. This erodes the "visual-first" premium identity.

---

## 7. Specific bounded fixes and acceptance tests

Each fix is bounded (no architecture rewrite, no new subsystem) and includes an acceptance test.

### Fix 1: Native video player surface (P0)

**Scope:** Replace the fixed-height WebView `PublisherMediaPage` usage in video-learning contexts with a purpose-built in-app video surface. Use Media3/ExoPlayer (stack migration noted as an owner decision in traceability). If Media3 is not approved, build a minimal native video surface using Android `VideoView`/`MediaController` with app-level play/pause/seek/speed, fullscreen toggle, and captions track selection — always falling back to the publisher page only when embedding is not permitted.

**Files to touch:** `PublisherMediaPage.kt` (or new `VideoPlayerScreen.kt`), `VisualSessionBeat.kt` video step, `ExploreScreen.ResourceStudyCard()`.

**Acceptance test:**
- Given a video resource with an approved host URL, when the user opens it in the session player, then the app shows native playback controls (play/pause, seek, speed, fullscreen) and does not fall back to a WebView for approved hosts.
- Given a video with a curated transcript (VTT), when playback reaches a caption timestamp, then the corresponding caption is highlighted and tappable for word lookup.
- Verified on a physical device (not emulator-only, per §40).

### Fix 2: Source-grounded listening comprehension (P0)

**Scope:** Replace AI-fictional transcript/probe contexts in `c1_year_authentic_missions.json` with either (a) the real publisher transcript when available, or (b) an honest "no transcript available" label with comprehension questions answerable from the audio itself (main idea, speaker position, argument) — not from fictional text.

**Files to touch:** `app/src/main/assets/c1_year_authentic_missions.json`; `AuthenticListeningMission` model; `ContentTrustGate.kt` (already requires non-blank transcript — gate should drop missions whose transcript is fictional).

**Acceptance test:**
- `ContentTrustGate` drops any `AuthenticListeningMission` whose `transcriptDe` contains "KI-generiert" or "fiktiv" (fails closed on fabricated transcript).
- For every mission passing the gate, each comprehension probe's `contextSnippet` is derivable from the actual transcript text (not a fictional invention) — verifiable by string containment check in a unit test.

### Fix 3: Guarantee the seven-phase anchor loop (P0)

**Scope:** Make `JourneyComposer.compose()` guarantee that when an anchor has eligible INPUT content, the LANGUAGE and RETAIN phases are not silently omitted. If prerequisites are met but no activity fits the budget, report `underfilled` with `shortfallMinutes` rather than delivering an incomplete loop without telling the learner.

**Files to touch:** `JourneyComposer.kt`; `DailySessionPlanner.kt`; `StintSequenceOptimizer.kt`.

**Acceptance test:**
- Given a journey with INPUT activities covering the target pillar, when composed at STANDARD depth, then LANGUAGE and RETAIN phases each have ≥1 activity OR the journey reports `underfilled == true` with a nonzero `shortfallMinutes`.
- `JourneyComposerTest` extended with a case: "phase omitted when dependency unmet → covered == false, underfilled reported."

### Fix 4: Internal reading for `preferOriginal` sources where rights permit (P1)

**Scope:** For curated sources that are not `preferOriginal` and pass the paywall/access check in `NativeArticleRepository`, open in the internal reader. For `preferOriginal` sources, keep the external link but add an honest "Im App lesen nicht verfügbar (Urheberrechte beim Anbieter)" notice — never silently fake an internal copy.

**Files to touch:** `ExploreScreen.kt` `openResource()`; `NativeArticleRepository.kt`; `ArticleReader.kt`.

**Acceptance test:**
- Given a non-`preferOriginal` article resource, when opened from Explore, then `ArticleReaderUiState.Ready` is emitted (not an external link).
- Given a `preferOriginal` resource, when opened, then an external URL is opened with a clear notice, never an in-app text copy.

**Dated correction (30 Nov 2026):** the routing half of this fix landed differently, and closer to §47.19, which rules out a bare link-out: a `preferOriginal` resource now opens the in-app study card with its curated German description, word taps and access note; the provider page stays one tap away inside that card and remains the only way to the full text. `NativeArticleRepository` keeps the rights guard unchanged. Pinned by `VisualSourceBatchWiringTest.rightsProtectedArticlesOpenTheStudyCardNeverTheRefusingReader` and, for the drift between routing and the reader contract, `scripts/repo_consistency_check.py:check_prefer_original_route` with its tests in `scripts/test_repo_consistency_check.py`.

### Fix 5: Separate pedagogical visuals from decoration (P1)

**Scope:** Audit `VisualSessionBeat.kt` ambient elements (`SessionAmbientBackdrop`, `SceneStageBackdrop`, `particleDrift`, `theaterAlpha`). Retain them only where they serve continuity/focus per §47.12 (motion is purposeful, not decorative). Ensure every visual lesson slide passes `ContentGate.evaluateSlide()` with `c1_relevance == true` and `educational_value == true`.

**Files to touch:** `VisualSessionBeat.kt`; `ContentGate.kt`; `UnitVisualLearningExperience.kt`.

**Acceptance test:**
- `ContentGateTest` extended: every slide candidate in the curriculum must pass `c1_relevance` and `educational_value` checks; decorative-only slides fail.
- Visual lesson beat renders only slides that pass the gate; gate failures render an honest empty state, not decoration.

### Fix 6: Video-derived vocabulary capture (P1)

**Scope:** In the video transcript surface (`ResourceStudyCard` and any future video player), tappable words in captions flow to the same `WordMeaningSheet` + `saveTappedWord()` path as articles — context sentence, source attribution, deduplicated save, SRS scheduling.

**Files to touch:** `ExploreScreen.kt` `ResourceStudyCard()`; `VideoTranscriptRepository.kt`; `PersonalVocabularyRepository.kt`.

**Acceptance test:**
- Given a video with a served transcript, when the user taps a word in a cue, then `WordMeaningSheet` shows the contextual gloss with the video as sourceTitle.
- When the user taps "Zu meinem Wortschatz," then a `SavedWordSenseEntity` is persisted with `sourceTitle = <video title>` and `sourceUrl = <video page URL>`.

---

## 8. Top 10 improvements ranked

| Rank | Improvement | Why | Effort |
|---|---|---|---|
| 1 | **Native video player with captions + fullscreen** (replace WebView) | Single biggest gap vs. the "immersive video" vision; video is currently a second-class citizen | High |
| 2 | **Source-grounded listening comprehension** (remove fictional transcripts/probes) | Directly violates §7.13/§47.19.E; erodes trust in listening comprehension | Medium |
| 3 | **Guarantee seven-phase anchor loop** (no silent phase omission) | Core connected-session promise (§7.8) not delivered | Medium |
| 4 | **Internal reading for non-`preferOriginal` sources; honest external-only notice for `preferOriginal`** | Expands immersive reading beyond the current limited set | Medium |
| 5 | **Video-derived vocabulary capture** (tap word in caption → save → SRS) | Completes the vocab capture loop for video; currently absent | Medium |
| 6 | **Visual/pedagogical separation** (gate decorative visuals, ensure every visual teaches) | Required by §47.16.A; current mix dilutes the "visual-first" identity | Medium |
| 7 | **Content gate rejects fictional transcripts** (ContentTrustGate drops "KI-generiert/fiktiv" missions) | Prevents fabricated content from reaching sessions | Low |
| 8 | **Whisper transcript auto-download UX** (reduce friction; default-on where storage permits) | Transcript availability is a key immersion feature; currently gated behind a large manual download | Low |
| 9 | **Reading speed / WPM tracking and persistence** | Reading progress is estimated, not measured; weakens reading-comprehension evidence | Low |
| 10 | **Sentence translation persistence** (not in-memory only) | Small UX polish for the reader flow | Low |

---

## 9. What NOT to build

1. **Do not build a generic "video player" component that duplicates the audio player.** Video needs captions, fullscreen, aspect-ratio handling, and publisher-rights awareness — it is not "audio with a picture." Build it as its own surface per §47.20.D.
2. **Do not add more AI-generated "lessons" or "articles" to inflate content volume.** The spec explicitly forbids "AI-generated texts every day" (§7.14) and "fabricated sources or transcripts" (§7.13). The problem is not content volume; it's integration and source-grounding.
3. **Do not rewrite the session engine, Coach, or adaptive planner.** These are established investments (§47.18). Fix gaps in integration (phase guarantees, trust gate) rather than replacing.
4. **Do not add gamification (XP, coins, leaderboards).** Explicitly forbidden by §42.
5. **Do not add a light mode or theme beyond the four dark accents.** Descoped by owner decision (§27.3, §47.13).
6. **Do not build a separate "content discovery" tab that duplicates Entdecken.** The five destinations are fixed (§05, §47.1).
7. **Do not fake transcripts, captions, or source availability.** The trust gate exists to prevent this; never bypass it to make a feature look complete.

---

## 10. Verification status and limitations

### What is verified (by tests or device evidence)

| Area | Evidence | Level |
|---|---|---|
| Podcast RSS fetching + parsing | `PodcastRssClient` + unit tests | Unit-tested |
| Real podcast streaming + seek + speed + segment | Physical-device probe (Galaxy S23 Ultra, API 37) per traceability doc | Device-verified (bounded) |
| Transcript rendering + tappable words | `PodcastTranscriptPlayerDeviceTest` (synthetic local cache) | Device-verified (bounded, synthetic data) |
| Content trust gate | `ContentTrustGateTest` | Unit-tested |
| Journey composition (dependencies, depth, underfill) | `JourneyComposerTest` (12 tests) | Unit-tested |
| Session controller (pause/resume/skip/complete/idempotent) | `SessionInterruptionTest` | Unit-tested |
| Coach debrief + feedback policy impact | `CoachFeedbackPlanImpactTest`, `CoachDebriefEngineTest` (6 tests) | Unit-tested |
| Vocab SRS + mastery policy | `VocabularyMasteryPolicyTest`, `SavedWordSessionInjectionTest` | Unit-tested |
| Content gate (quiz/slide/vocab validation) | `ContentGateTest` (implied by traceability) | Unit-tested |
| Article extraction (ld+json / `<article>`) | `NativeArticleExtractionTest` + 2 regression tests | Unit-tested, CI green |
| Full unit suite | 915 tests, 0 failures, 0 errors (per traceability, 27 Nov) | Unit-tested |

### What is NOT verified (limitations)

1. **No real-device video testing.** No native video player exists to test. WebView embed behavior on device is unconfirmed.
2. **No end-to-end integration test** for the full loop: authentic resource → discovery → planner → session → delivery → evidence → adaptation. Unit tests exist for pieces, but no E2E test proves the closed loop (§47.19.D, §40 end-to-end).
3. **No rendered/device verification of the article reader, Vocabulary sheet, or Explore screen** at realistic screen sizes. Visual acceptance is unverified (that is the other agent's domain, but functional rendering on device is also unconfirmed).
4. **No German-linguistic editorial review** of content accuracy, C1 level, or naturalness. Automated gates (ContentGate, C1PatternLexicon) are heuristics, not editorial certification (§40: "Automated content checks cannot substitute for editorial review").
5. **No interruption/recovery testing on a real device** for audio playback (calls, notifications, backgrounding).
6. **Whisper transcript quality** (German accuracy) is unverified; local ASR may produce errors that flow into vocabulary capture.
7. **The `c1_content_sources.json` asset exists but was not parsed at runtime during this audit** (no device/network access to fetch live feeds). Feed URLs are known-good from comments (verified 2026-11-22/24) but not re-verified here.

### Audit limitations

- This is a **code, data, and test inspection**, not a runtime audit. No app was built, installed, or exercised end-to-end on a device during this audit (the workspace cannot run Android builds/tests per traceability doc notes about JDK/image-transform issues).
- No network access was used to re-verify live feed URLs or publisher pages.
- Visual design / UI polish is explicitly out of scope (owned by the parallel agent).
- The traceability doc references a Coach-hub batch that is **uncommitted** on top of `9659fd4`; current HEAD is `891e60b`. Some "IMPLEMENTED" rows reflect earlier commits.

---

## Git status

Working tree is clean on `main`. No files were modified during this audit. The report is written to:

`docs/qa/audits/immersive-content-learning-audit.md`

This file should be committed directly to `main` per the mission instructions.
