# Resource pipeline: fetch, vet, extract, schedule (12 Dec 2026)

Owner ask (12 Dec): fetch new real resources, wire them into the daily session, extract exercises from them,
chosen by the learner's performance, mistakes and progress for the highest return per minute. All resources play
inside the app, with transcripts.

## What already existed on main (reused, not rebuilt)
- **Discovery**: `GermanLearningResourceDiscovery` reads RSS feeds at startup into `LiveResourcePool` (articles, podcasts).
- **In-app consumption**: articles in the native reader (`NativeArticleRepository`, tappable words), podcasts in the
  in-app player (`podcastFeedId`), videos via `LiveVideoPool` (publisher files + YouTube embeds).
- **Extraction**: `ArticleExerciseExtractor` + `ClauseExerciseGenerators` make rule-based exercises (gap, connector,
  preposition/case, word order) from real sentences. No model, no invented German.
- **Weakness → exercise kind**: `ExerciseTypeSelector` maps Fehler-Journal categories and recent accuracy to kinds.
- **Daily slot**: `LiveTextPool` feeds the "Text des Tages" card in the session.

## Gaps this pipeline closes
1. The Text des Tages pool only held articles the learner had already opened (the cache expires after 24 h) plus
   the bundled Originaltexte. Nothing fetched new texts on its own.
2. No quality gate: teasers, cookie walls, duplicates and non-German pages could reach the card.
3. The day's text was chosen by level fit and interests only, not by whether it contains practice for the
   learner's actual weak spots.

## Pipeline (v1, this slice)
```
LiveResourcePool (RSS, already fetched)
  → ResourceHarvestPlanner.select     which new articles to fetch today (uncached, source-diverse, interests first, max 6)
  → NativeArticleRepository.loadWithCache  fetch + extract body, store in the offline cache (existing path, paywall-aware)
  → warmLiveTextPool                  cached bodies + Originaltexte → RealTextAttachment candidates
  → ResourceVetter.vet                German? enough usable sentences? boilerplate/teaser? duplicate?
  → ResourceRoiRanker.rank            need × yield per exercise kind, level fit, interest, per-minute cost
  → LiveTextPool (ranked)             attachmentFor picks among the top 3 by day; card shows the "why" line
  → SessionTextOfDay                  exercises via the existing picker, kinds ordered by the same weakness signal
```

### ROI score (pure, `ResourceRoiRanker`)
- **need(kind)** from the same evidence as `ExerciseTypeSelector`: 1 base for GAP, + open Fehler-Journal occurrences
  of the categories that map to the kind; × 0.2 when the kind's recent accuracy is above 90 % (mastered); × 1.5 when
  below 60 % with enough attempts.
- **yield(kind)**: how many valid exercises of that kind the text really produces (dry run of the extractor, capped at 5).
- **practice** = Σ need·min(yield,5)/5 ÷ Σ need → 0..1: how much of the learner's need this text can serve.
- **level fit**: comfort band from `LevelCalibration`: same band 1.0, one above (stretch) 0.85, one below 0.5, else 0.15;
  unknown band 0.3; uncalibrated learner 0.5 for all.
- **interest**: 1 when the text matches a declared interest topic.
- **value** = 0.55·practice + 0.30·fit + 0.15·interest; **score** = value ÷ (1 + extra minutes beyond 8 ÷ 8), where
  minutes = words ÷ 150 + 0.75 per exercise. Weights are priors, not fitted; the UI line only states real counts.
- The "why" line is built from real numbers only, e.g. "Gewählt für deine häufigste Fehlerart (Kasus nach Präposition):
  4 passende Stellen im Text. Niveau (Schätzung) C1.1 = dein Komfortbereich."

### Honesty rules kept
- Exercises are the text's own sentences; the card keeps the "regelbasiert, ohne KI" notice.
- Paywalled pages are refused by the existing reader (`isAccessibleForFree=false`).
- Free sources only; no new hosts; the harvest uses feeds already in the app.
- Uncalibrated or signal-free learners get the old behaviour (level fit + interests), so nothing regresses offline.

## v2 (same branch): video transcripts and continuous practice
- `RealTextAttachment.media` (ARTICLE / VIDEO / PODCAST), `youTubeId`, `mediaUrl`, `noticeDe`.
- `harvestVideoTranscripts` (MainViewModel): German captions of up to 4 pooled YouTube videos through the existing
  `YouTubeCaptionRepository`; `StudyMediaText.fromCues` joins cues into text without adding or fixing words. Automatic
  captions without punctuation fail the vetter by design.
- The card header follows the medium (TEXT / VIDEO / PODCAST DES TAGES); a video plays in the app's embed player inside
  the card, with the caption notice beside the credit.
- Ranker: on listening days (weekly focus) a transcript gets +0.15, stated in the why line.
- Continuous practice: after the last exercise, "Nächste Quelle üben" moves to the next item of the ranked pool
  (`LiveTextPool.next`), skipping what was seen in this session, for as long as the pool has items.

## v3: background harvest and podcast converter
- Merged v1+v2 to main at 48899840 (full CI run 48971454062, RC smoke run 48971455920, rollback branch
  `rollback-pre-resource-pipeline` = 10e7afed).
- `ResourceHarvestWorker`: every 12 h on unmetered network with battery not low, reads the article feeds and caches up
  to 8 new article bodies, so the pool is fresh even when the app is opened offline.
- `StudyMediaText.podcastAttachment`: publisher transcript of a feed episode as a PODCAST study text (episode audio as
  `mediaUrl`), same acceptance rule as the live-feeds `LiveTranscriptText` (own RSS transcript only, never local KI).
  Wiring waits for the live-feeds registry on main.

## v4: memory across days
- `StudyHistory` (pure) + `StudyHistoryStore` (own prefs file): per content fingerprint the source, medium, last day and
  right/wrong counts, written on every answer in the daily card.
- No repeats: a text practised within 45 days is not offered again (by content, so a re-fetch or a second feed with
  the same story counts as seen). If nothing unseen is left, the gate is ignored rather than leaving the day empty.
- Productive difficulty: per-source accuracy over 10+ answers. Above 90 % (too easy) or below 50 % (too hard) costs
  0.10 value; 50 to 90 % earns 0.05 and the why line says so with the real percentage.
- Together with the journal/kind accuracy/level signals, which already change with every answer, each day's pick
  follows the learner's progress without any manual step.

## v5: podcasts wired, interests only as tie-breaker, always the best pick
- Owner rule (12 Dec): priority = skills and mistakes. Interests left the score; they only reorder texts within 0.03 of
  the best score (`ResourceRoiRanker.INTEREST_BAND`). value = 0.60·practice + 0.40·fit (+ listening bonus, ± source zone).
- The day's text is the single best-ranked one (`LiveTextPool.ROI_TOP = 1`); variety comes from daily new material and
  the 45-day no-repeat memory.
- Listening preference also follows the adaptive planner: primary or secondary skill LISTENING in today's blueprint.
- Podcasts: `harvestPodcastTranscripts` takes the newest episode with a publisher transcript of each live feed with
  `transcriptInFeed = true` (feed_registry.json), max 4 per run; the card plays it in the app's `PodcastPlayerCard` with the
  same transcript, tappable words go to the normal word lookup.

## v6: home region Stuttgart / Baden-Württemberg
- Owner lives in Stuttgart and wants regional content and Swabian listening. New interest topic "Baden-Württemberg"
  (Stuttgart, Swabian and BW place keywords) and the SWR Aktuell BW article feed
  (`https://www.swr.de/~rss/swraktuell/baden-wuerttemberg/index.xml`, checked live 12 Dec) tagged with it.
- `ResourceHarvestPlanner.HOME_REGION_TOPIC` is always added to the pipeline's topic preferences: regional feeds are
  fetched first and regional texts win near-ties. It never outranks a better fit for mistakes and skills.
- Swabian dialect audio (podcasts) is requested from the live-feeds registry owner; publisher transcripts from those
  feeds enter the ranked pick automatically.

## Next slices
2. **Podcast transcripts**: the live-feeds thread exposes `LiveTranscriptText.attachment(episode, transcript)`
   (branch `claude/project-thread-1iwvmy`). Once merged, transcripts go through the same vet → rank path; the
   card then links to the in-app player for the episode, and transcript notice travels with the credit.
3. **Listening extraction**: dictation and gap-while-listening from transcript sentences with timestamps.
4. **Sequencing across days**: remember shown texts and per-kind results per text to avoid repeats and to measure
   learning gain per source (feeds the ranker's weights instead of priors).
5. **Video captions**: run publisher captions (`fetch_video_captions.py` sources) through the same path.

## v7: informal spoken register (12 Dec 2026)
Owner's stated weak spots: speaking fluently and naturally, and understanding fast informal everyday speech (Umgangssprache).
- `RealTextAttachment.register: TextRegister?` (STANDARD / MIXED / INFORMAL). Podcasts take it from `feed_registry.json`
  `register`; YouTube videos are INFORMAL when the channel registry tags them UMGANGSSPRACHE (Easy German, Holzkopf).
  Articles carry none.
- `LearnerTextSignals.preferInformal`: spoken INFORMAL material +0.10, MIXED +0.05 (never articles). Default on because the
  owner named the weakness; `ResourceRoiRanker.preferInformal` turns it off once every informal source he has 10+ answers on
  is above 90 % (too easy). The bonus is smaller than a clear mistake-driven gap, so skills and mistakes still decide first.
- Podcast harvest reads informal feeds first, then mixed, then standard.
- Why line: "Echtes Alltagsdeutsch (umgangssprachlich, schnell): genau dein Schwachpunkt."
- Limit: only one informal feed (Freak Show) publishes transcripts today; more informal transcript sources are requested
  from the live-feeds thread.
- v7b (owner: "way more"): 18 more YouTube channels (29 total, 16 tagged UMGANGSSPRACHE, 2 SCHWAEBISCH: dodokay,
  TimundJani). Football (VfB, kicker, SPORT1 Doppelpass), cars (JP Performance, Malmedie, auto motor und sport, AUTO BILD),
  interviews (Hotel Matze, Leeroy), comedy (Phil Laude, Freshtorge), DIY talk, Herr Anwalt. Ids read from the channel
  pages on 12 Dec. `YouTubeChannelRegistry.dailyPick`: 2 of the 3 daily channels are informal, round-robin. Podcast harvest
  rotates within each register tier by day (`ResourceHarvestPlanner.rotateWithinTiers`). Podcasts themselves are owned by
  the live-feeds thread (61 feeds, 15 informal with transcripts on claude/live-feeds-swabian).
