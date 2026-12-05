# Content map (source-read; existence vs connection vs pedagogical integration)

> **Update (5 Dec 2026 (Berlin), Instinct):** current counts are in the content table of [APP-GUIDE-2026-12-05](APP-GUIDE-2026-12-05.md). The 750-entry collocation bank was removed on 4 Dec 2026, so mentions of it below are historical.



## Update — 1 Dec 2026 (authentic-content-first migration, HEAD `addedf83`, UNCOMPILED)

- **The "Reading + questions" row below is superseded for the primary text.** As of asset v2
  (`c7a7d27b` + `e815427d`), all 46 units carry a verified authentic German primary reading
  (publisher article, with source URL, source vocabulary and source comprehension) that leads
  the unit reading beat and the Lesesaal; the AI passage remains in the unit as an explicitly
  labeled `KI-Lerntext` support. Integration: `AuthenticReadingLoader` (fail-closed bundled
  asset), `C1CurriculumRepository.getAuthenticAnchor`, `AuthenticAnchorCard`,
  `SourceVocabularySection`, `SourceComprehensionSection`. See
  [authentic-content-first curriculum](changes/2026-12-01-authentic-content-first-curriculum.md).
- **Provenance of the 46 primaries:** each was chosen and quote-verified against the live
  publisher page during the 1 Dec research pass; 4 were re-verified live again at integration
  time (WDR, 2x BR24, DLF Kultur — HTTP 200, quotes verbatim on-page). 7 short vocabulary
  quotes stand on the research pass only. Source linking stays in-app (reader / same-site
  WebView), never external browser; publisher content is linked and excerpted, not copied
  wholesale, and credits/licensing notes travel with the asset.
- **Verification state:** offline integrity gates pass (shape, 46/46 coverage, substring
  checks). NOT verified: compile, tests, rendering, device. Do not treat the migration as
  runtime-proven until a green CI run exists.


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **"Last status (27 Nov 2026)" is a frozen snapshot.** Content changed on 28 Nov 2026: the
  LanguageTool sweep checked 7,847 segments, found 510 real German errors, and 496 corrections
  landed (`dfb5f57f` + `8f0751c7`); the re-sweep found zero fixable real errors remaining
  (`docs/qa/automated-content-checks-2026-11-28.md`, HEAD `8f0751c7`). Bundle counts are
  unchanged (46/46/46).
- **Synonym/antonym bank wired** at `99b763b1` (28 Nov); bank remains AI-curated, editorial
  review pending. The video-row correction noted as "still owed" in the traceability note is
  satisfied — the completion run corrected it on 28 Nov.
- Editorial review is still pending; content is 9/15. **NOT verified in this pass:** no
  compile, no test run, no CI, no device.

> **Last status (27 Nov 2026):** no curriculum content changed since this map was written;
> the bundle still holds 46 units / 46 decks / 46 listening entries as described below.
> The 27 Nov work was engine calibration, reliability, diagnostics and visuals
> (see `docs/README.md` → Current state); the §47.7 Coach-hub + photography batch is committed
> on `main`, followed by the premium visual/UX mission (`a60263c`, `3f8ba4b`, `291f323`).

> **Correction (28 Nov 2026, completion run — Video row):** line 14 was stale: it claimed the lesson source page is embedded and the pilot YouTube video plays via `PublisherMediaPage`'s privacy-enhanced embed. At HEAD `d5b6f78b` the lesson video is rendered by `VideoLearningPlayer` through `VideoSourcePolicy.decide()` (`VisualSessionBeat.kt` pilot stage 3), not by `PublisherMediaPage` directly, and `PublisherMediaPage` is only invoked for the publisher-embed decision — whose allowlist includes `youtube-nocookie.com` but not `youtube.com`. The stored pilot video URL itself could not be verified in this run: it lives in `app/src/main/assets/c1_repo_bundle.json` (`lessonVideos`, unitId `s4-argument`), a 1,367,018-byte file that `get_file_contents` refuses as too large and that GitHub code search does not index, so whether the inline lesson step embeds or shows the external-fallback cover is UNVERIFIED. See the corrected Video row below.
>
| Leg | Exists | In the unit session | Notes |
|---|---|---|---|
| Visual lesson deck | 46 programmatic unit decks (assets/c1_repo_bundle.json, visualLessonDecks) | Yes, opens each unit beat | Each deck now structurally contains 3 ordered teaching steps, 6 context transformations, a prompted micro-check, a clause puzzle and a before/diagnosis/after correction. The source-level sweep found and fixed a blank micro-check prompt in s2-psy-attention. These structural checks do not prove conceptual clarity, German correctness or rendered visual quality; a teacher/device review is still open. No bundled infographic images. |
| Reading + questions | 46 distinct unit readings, questions with explanations | Yes | Bundle lengths are 610–857 words. Provenance fields describe all 46 as AI-generated original text: 36 are not externally certified and 10 are based on facts from an SWR programme, also not externally certified. Not publisher-authored articles. A structural sweep confirmed the required fields and unique text, but the 46-unit editorial audit remains pending. The previous manual reading sample is not a sign-off for the full corpus. |
| Podcast | 46 lesson-listening entries, each with source label, task and transcript-review metadata | Yes, listening step after reading | Bundle structure: 38 core C1 entries and 8 explicitly optional B1+ warm-ups. All 46 have `review: reviewed_transcript`, a source label, non-empty `keyTerms` and a direct HTTPS audio URL. Four missing publisher labels were added in the 26 Nov integrity sweep. Previous live HTTP 200/206 Range checks are recorded below; this pass did not repeat network checks. Transcript status does not validate every task/answer or establish native editorial quality. Embedded pages do not guarantee playback; local Whisper requires direct audio and the consented model, then transcribes in bounded chunks. See `docs/content/media-linked-vocabulary-audit.md`. |
| Video | One lesson-linked pilot video reference (`s4-argument`); three Explore videos with reviewed captions | Explore: publisher page and reviewed transcript are available in-app via `VideoLearningPlayer`; lesson video opens through `VideoLearningPlayer` (policy-routed, see Notes) | `VideoLearningPlayer` routes every video through `VideoSourcePolicy.decide()`: native direct file, publisher embed, or external fallback. `PublisherMediaPage` is invoked only for the publisher-embed decision (allowlisted hosts include `youtube-nocookie.com`, not `youtube.com`), so a `youtube.com/watch` URL resolves to `EXTERNAL_FALLBACK` — inline fallback cover (`VideoFallbackCover`, testTag `video_fallback_cover`) + “Beim Anbieter öffnen” — and the youtube→nocookie conversion in `PublisherMediaPage.mediaUri()` only runs where `PublisherMediaPage` is actually invoked (embed decision, or the fullscreen-dialog branch). The pilot video (`s4-argument`, „Was ist eigentlich? Funino – und warum ist das gut?“, `review: reviewed_transcript`) is therefore NOT described as embedded: the pilot step (`VisualSessionBeat.kt`, stage 3) labels it „Externer Link (host)“ and offers „Video öffnen“ (external browser), and its stored URL (`lessonVideos`, unitId `s4-argument`, in `app/src/main/assets/c1_repo_bundle.json`, 1,367,018 bytes, blob SHA `57dcfa2816dcca880717cd3e3c723b1dfc4561a8`) could not be read in this run, so the stored URL's host — and with it whether the inline lesson step embeds or falls back — is UNVERIFIED. The three Explore videos stand as stated: exactly 3 entries in `app/src/main/assets/c1_video_transcripts.json`, all `reviewed_transcript`, all ZDF Global Politix (`globalpolitix-zoelle-104`, `globalpolitix-china-2049-102`, `globalpolitix-argentinien-kettensaegen-massaker-100`), matched in Explore by `VideoTranscriptRepository.outcomeFor()` and rendered through the same `VideoLearningPlayer` policy (their `zdf.de` page URLs are allowlisted). Explore caption tracks are curated at build/curation time and only `reviewed_transcript` is served. Lesson video transcripts are not added by embedding a player page. |
| Vocabulary | 42 active vocabulary entries plus episode `keyTerms` | Unit expressions are not automatically tied to media; lesson `keyTerms` are | Source-level sweep found 42 unique active expressions, each with a non-empty `naturalExample`. Episode `keyTerms` are present on all 46 entries. This checks structure, not idiomatic naturalness. `c1_collocations_bank.json` contains 750 collocations across 10 domains and feeds the extra vocabulary pipeline via `YearExpansionLoader`. |

## External publisher resources

The Explore catalog includes Quarks and bpb visual-article feeds, SWR Das Wissen, DW Top-Thema, ZDF Global Politix, Deutschlandfunk Kultur, and (since `c1_content_sources.json` v1.6, 26 Nov 2026) the tagesschau and Deutschlandfunk news RSS feeds, both verified live at entry; they also feed the daily-session article fetch. Quarks and bpb items with important graphics open at the publisher so charts and interactive material are not reduced to extracted article text. The SWR feed uses its current official RSS endpoint; DW Top-Thema is learner-adapted (many entries are B1), and DLF Kultur remains a publisher-page source unless an exact episode audio URL is verified. Three ZDF Global Politix videos already have reviewed caption tracks in `c1_video_transcripts.json`; other videos are not assumed to have captions.

These are publisher links, not permission to copy full articles, images, audio, or captions. Podcast transcript availability and video caption status remain episode-specific; only reviewed video tracks are enabled for transcript practice.

Structural tests: UnitSessionContentIntegrityTest. They do not prove semantic alignment.

## Confirmed defects (for batch repair)
- s4-argument: earlier Easy German 703 (party-ban debate) was replaced with Spieltrieb Folge 96 („Vom FUNino ins Kleinfeld“); podcast transcript reviewed (`reviewed_transcript`), `keyTerms` and 2 transcript-grounded quiz items + explanations added.
## Pilot review status
- Video (Funino): spoken content reviewed via auto-transcript (`reviewed_transcript`). Vocab `keyTerms` and 2 transcript-cited quiz items derive from it.
- Podcast (Spieltrieb Ep. 96): spoken content reviewed (`reviewed_transcript`). `keyTerms` and 2 transcript-cited quiz items derive from it.

## Listening verification (26 Nov 2026)

All 7 finished lesson episodes checked live + re-transcribed locally (faster-whisper small) and quiz/key-term grounding checked against transcripts:

- s2-psy-attention: dead audio URL (404) replaced with the same SWR2 episode re-uploaded at a new URL (verified 200, audio/mpeg, range streaming). Transcript matches quiz (6/7 terms grounded; remaining term is a generic technique word).
- s6-retention, s6-general: fully grounded (7/7). s6-specialist, s0-profile, s0-diagnose: topically correct audio, most items grounded; weak hits are generic-word misses of the strict keyword check, not evidence of wrong content.
- s6-checkpoint: wrong audio (themenfeld_wiederaufleben, 2021-02-17, a broadcast about right-wing populism books) replaced with the episode the unit page itself embeds: "Enttabuisiert den Vergleich: Kommt ein neuer Historikerstreit?" (DLF Kultur, 2021-04-01, ondemand-mp3.dradio.de). Re-transcribed locally; audio now matches the unit's Holocaust-comparison task, all 5 key terms and both quiz answers are grounded in the transcript (one quiz answer reworded to Mendel's actual argument; one term appears in verb form "verharmlosen"). DEFECT CLOSED.

## German C1 integrity sweep (26 Nov 2026)

The 46-unit structural sweep and concrete repairs are recorded in `docs/content/german-c1-corpus-integrity-sweep-2026-11-26.md`. It also corrects the earlier scope ambiguity: the reading passages in the bundle are AI-generated original material, not publisher articles. All 46 units remain pending seven-dimension editorial review; structural validation is not a quality sign-off.
