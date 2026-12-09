# Running checklist — Claude Code takeover (7 Dec 2026)

Legend: DONE = merged to main with gate evidence · VERIFIED = compiled and tested in CI on the exact commit,
not yet merged · WRITTEN = code exists, not yet compiled/verified · TODO.

Rollback note: the authoring sandbox cannot push tags (git "remote end hung up", refs API 403). Owner decision
(7 Dec): use branches per milestone, `rollback/pre-<name>`, at the pre-merge main SHA. Pre-merge SHAs: `b76115b4` (M0),
`789387f1` (M1), `8b0de0d1` (merge 2), `9493d32e` (merge 3), `15bee989` (merge 4), `fea98dd1` (merge 6, branch
`rollback/pre-merge6` to be created at merge time).

## Status 8 Dec 2026 — merge 6 candidate (not yet merged)
Branch `claude/brave-albattani-hqmrnd`, gated SHA `5945daae`. Contents: design system (tokens, editorial primitives,
SkillDot), Heute/Fortschritt/Welcome/Studio/Bibliothek/Entdecken redesign, audio transport + Hörbuch player +
Nachsprechen result UI + flashcard grades + reader typography, adaptive placement (CAT, 176 items), local profile +
one-file backup, Hören üben pool 39 passages / 364 questions (labelled modellgeschätzt), Podcasts (22 catalogue entries),
Jan Brandner persona, orphan photo removal (lint).
Gate evidence so far: compile #427 green on `5945daae`; earlier head `6e71fa75`: CI #2729 all unit shards, script checks,
R8 gate green; lint app 26 errors / 71 warnings (3 over baseline: orphaned `photo_disc_*` jpgs — removed in `5945daae`),
audio-app 7 / 6; RC smoke #65 green. Still needed on `5945daae`: Android CI full dispatch (lint at <=68 app
warnings, errors only StreamingAsrService.kt:432), RC smoke #66 verdict. Then: `rollback/pre-merge6`, fast-forward by exact SHA.

## M0 — handover on main
- DONE: exams hidden, 4-tab dock, FSRS slices, rc_walk fix. RC smoke PASS 36 checks; lint at exact baseline.

## M1 — real listening
- DONE: Hörbuch (LibriVox voices + Gutenberg text, ASR-aligned sentence times, labelled "nicht von Menschen angehört"):
  Zweig 12 clips, Freud 16, Kant 3. Library/player, Diktat on real sentences, Studio + Fortschritt tile.
- DONE: Originaltexte — 9 non-Wikipedia reading texts with source + licence, tap-a-word, genre filter.
- WRITTEN (branch, ungated): Originaltexte reading comfort (text size, "gelesen" state; cleared with all learner data,
  kept out of backup).
- Open, owner decisions: ASR transcripts for podcasts without published text (Forschergeist, Logbuch; Uni Innsbruck dropped 8 Dec),
  share-alike sources, Bundestag Mediathek terms (reports podcast-sources.md / reading-sources.md).
- TODO: link/embed cards for Tier-2 sources. Hören üben (Spoken-Wikipedia audio, model-drafted questions labelled
  "modellgeschätzt"): owner approved on 7 Dec on condition that the label stays. Revised and extended to 364 questions over
  39 passages, per-question label + "Frage melden" (see 2026-12-07-hoeren-uebung-questions-review.md). Unverified until CI + emulator.

## M2 — real speaking
- DONE: Hörbuch-Nachsprechen (real voice model, recording, ShadowingSessionEngine, "modellgeschätzt" acoustic note),
  result into the FSRS log; Nachsprechen is its own Studio tile.

## M3 — FSRS
- DONE: learner-visible status + rollback in Profil, pronunciation reviews logged, store lock + atomic writes,
  "Alle Lerndaten löschen" removes fsrs/diagnostics/prefs.
- TODO: visual acceptance of the Profil FSRS group; investigate `FsrsPersonalizerTest.mismatchedLearnerImprovesAtFullStage`
  (passes in CI).

## M4 — bug sweep / gap audit (report: audit-m4.md)
- DONE: fake "record" button replaced, placement retake keeps history, backup rules, essay survives recreation,
  "modellgeschätzt" on writing feedback and Hören üben, writing evaluator sees the full task, Hören free response wired,
  exam routes guarded, placement option shuffle, back handling in Hörbuch/Originaltexte, offline article state,
  placement copy, Story player labelled "Synthetische Stimme (KI)", Whisper download without fixed deadline.
- DONE: paywall and billing removed completely (private distribution); no exam is sold or gated.
- TODO / owner decisions: exam-formatted practice policy, placement CAT / score range, backup export/import,
  resumable (range) Whisper download.

## M5 — design and language polish
- DONE: accessibility pass (sheet back/scrim/pane titles, selectable chips, progress semantics, labelled flashcard
  actions), Schreibaufgaben/Nachsprechen/Placement/Session back-confirm flows, Studio tiles (Nachsprechen, merged
  Vokabelkarten), typography system (real Inter Regular, serif normal weight, hyphenation, kicker tracking),
  violet-family skill accents, German copy pass 1 (spec refs, typos, English leftovers, du-form, plain-German
  reasons), honest labels ("KI-entworfen (modellgeschätzt)").
- VERIFIED on branch: Heute cover streak/minutes row (gold = semantic highlight only).
- Visual verification: `visual-preview.yml` renders Robolectric shots into `docs/preview/` (not a gate).
- TODO: tokens file + doc (A1), shared loading/empty/error states (A3), audio transport (A7), feedback haptics (A8),
  Heute rebuild, Studio equal tiles, shadowing UX, flashcard 4-grade buttons + summary, large-font/tablet QA,
  onboarding goal card; German copy pass 2 (terminology, plurals, generic errors, curriculum data Sie→du).

Exams stay hidden (`ExamFeature.enabled = false`). No exam content is built.

## 8 Dec 2026 — after merge 6 (main = 5945daae, rollback/pre-merge6 = fea98dd1)
- Gate evidence for merge 6: RC smoke #66 green on 5945daae; CI #2731 (b3810ab5, docs-only on top) unit shards,
  script checks and R8 green; lint (attempt 3, after Maven 429 reruns) app 68 warnings / 26 errors, audio-app 6/7,
  only StreamingAsrService.kt:432 as a file-level error.
- Branch `work/batch1-studio-tidy`: (1) Studio odd last tile spans full width; (2) Vokabelkarten "Leicht" real
  fourth grade (owner-decisions #10); (3) Whisper model download resumable with HTTP Range (kept partial, 206
  append, 200/416 restart, 4 retries). Not device-tested: a dropped-connection resume needs a phone.
- FSRS test investigation: `FsrsPersonalizerTest.mismatchedLearnerImprovesAtFullStage` is seeded (`Random(7)`),
  the personalizer has no randomness or clock, so the test is deterministic. A pass in CI is a real pass. No change.
- Podcast sources: see owner-decisions #11 (blocked network; stays link-only).
- Not faked: empirical calibration of the 176 placement items needs real learner responses (none exist), so the
  bands stay priors labelled "Schätzung". WebM/Ogg playback on API 24 needs a device or emulator run.

### Decisions and deferrals, 8 Dec 2026 (Claude, on owner delegation; nothing here is marked done that was not run)
- German copy pass 2, DONE in code: Session -> Sitzung and Drill -> Uebung in 25 user-visible lines, English kicker
  "SESSION DEBRIEF" -> "RUECKBLICK"; rc_walk.py / session_walk.py accept both spellings. Retry labels were already
  consistent ("Erneut versuchen/bewerten/laden", context-specific), so unchanged.
- Sie -> du in curriculum data: NOT converted. About 700 hits in c1_year_*, c1_assessment_bank, c1_field_*: exam-style
  task instructions ("Schreiben Sie ...") and formal-register roleplay lines, which are legitimate C1 content; a blind
  rewrite would damage the formal-register practice. Needs a per-file human decision, not a script.
- DiagnosticDecisionNarrative jargon: the class named in the handover does not exist in the repository (progression
  report strings are in ProgressionReportEngine and contain none of the technical terms searched for). Nothing changed.
- SpeakHomeScreen "Kuratiertes Training, kein KI-Inhalt." is already an honest label; left as is.
- Lint: removed 7 ContentDescription (decorative widget ribbon) and 3 UseKtx warnings. The other app warnings are
  dependency-version and unused-launcher-resource entries; deleting resources is irreversible-adjacent and version
  bumps can break the build, so they stay at the baseline.
- Placement: the Lesen proto is Goethe Teil-4 style matching (exam format; exams are dropped) and the Hoeren proto
  is audio dictation that cannot be verified without a device. Not wired. A response log for later calibration was
  not added: a single private user will never produce the few hundred runs a Rasch/2PL fit needs, so the bands stay
  priors labelled "Schaetzung".
- Design: SkillDot adoption on remaining screens, true drop cap, B6 photo/perf and B7 tablet/large-font QA are
  open; they need a visual review pass (visual-preview.yml renders PNGs to docs/preview/), not a blind edit.
- Podcast ASR for Forschergeist/LNP and the link cards already exist in the app (PodcastsScreen). The five
  unverified sources stay link-only (owner-decisions #11).

## 8 Dec 2026, evening: merges 8 and 9, content expansion status

Merged (gated on the exact SHA, rollback branches pushed):
- merge 8 `d7be25ed` (batch 2b copy), rollback `rollback/pre-merge8`.
- merge 9 `b67012ed`: Entdecken tab scroll, 25 verified Commons videos with in-app playback (`videoUrl`), 131-feed podcast library
  with skill/interest based fetch selection, licence chips removed (owner decision 14). CI green except expected lint baseline
  (26/58 and 7/6, entries identical to d7be25ed), RC smoke PASS 48 checks, screenshots red only on "Compare baselines".
  Rollback `rollback/pre-merge9` = d7be25ed.

Known defect shipped in merge 9, fixed on `work/library-hosts` (not merged): the 127 library feeds in `c1_content_sources.json` had
`allowedHosts` built from the feed host and one enclosure host only. The app drops items whose `<link>` host is not listed, so most
library items would not have shown in Entdecken. `scripts/fix_feed_hosts.py` recomputes hosts from live redirects and item links and
removes feeds without item links (9 feeds stay in `PodcastFeedLibrary` only). Also on that branch: `TextLevelEstimator` (pure, tested,
not wired). Next gate: CI + lint + RC smoke + screenshots on the exact tip, then merge 10.

Not done, in this order (one slice per merge; nothing below is emulator-verified):
1. Video feeds with direct MP4 (DW Video-Thema, SWR Aktuell, Panorama, extra 3; hosts tvdownloaddw-a.akamaihd.net,
   ndr-progressive.ard-mcdn.de, swr-dl.ard-mcdn.de, wdrmedien-a.akamaihd.net). Discovery ignores `<enclosure>` for video items, so the
   resource needs a direct-media field and `VideoSourcePolicy` needs the CDN hosts.
2. Level estimate wired into Entdecken cards and `selectFeedsToFetch`.
3. Transcripts: scan feeds for `<podcast:transcript>`; offer on-device Whisper for the rest.
4. Comprehension questions from transcripts ("modellgeschätzt", wrong answers into `ErrorJournalEngine`); check how the existing AI
   feedback calls the model and that it stays free.
5. Rule-generated cloze/vocabulary tasks from live article text.
6. Speaking retell after a listening beat (existing ASR + feedback).
7. Playback probe on the emulator: one Commons WebM, one feed MP4.
Daily-session wiring: reuse `VisualMediaBeat`/`VisualSessionBeat`; a new `DailyBeatType` breaks `SessionInterruptionTest` and the
`rc_walk.py`/`session_walk.py` strings, so avoid one.

## 8 Dec 2026, late: exercises verified on the emulator, level estimate wired, video feeds

Branch `claude/stoic-archimedes-vfgym2` (on top of main `04bfc12`):
- `e7665522` Originaltexte: the rule-made gap exercises (`ArticleExercisesSection`, same composable as under web articles)
  now run under every bundled text; `TextLevelEstimator` is shown as "Niveau (Schätzung): …" in the Originaltexte reader and
  the article reader. `rc_walk.py` opens a text, checks the level label, starts the exercises, answers one and requires the
  ✓ solution mark and "Weiter"/"Fertig". All 9 bundled texts produce exercises (checked offline with a port of the extractor).
- Podcasts screen "Sendungen im Bild": 8 live video feeds (tagesschau in 100 Sekunden, tagesschau 20 Uhr, tagesthemen, heute journal, SWR Aktuell BW, Panorama, Terra X Lesch & Co, DW Video-Thema; first three listed in detail:
  tagesthemen; MP4 on tagesschau-progressive.ard-mcdn.de, already permitted by `VideoSourcePolicy`), episode list fetched at
  open time, tap plays in `VideoLearningPlayer`. `PodcastRssClient` keeps a video enclosure as `videoUrl` only for feeds marked
  `video`; audio feeds unchanged. `rc_walk.py` playback probe: plays one feed MP4 and one Commons WebM and requires the clock
  to move off 0:00. Added CDN hosts tvdownloaddw-a.akamaihd.net and podfileszdf-a.akamaihd.net to VideoSourcePolicy (exact hosts).
- Transcript scan (8 Dec): 8 of 143 audio feeds publish `<podcast:transcript>` (VTT, some JSON): Lage der Nation, LNP,
  bpb APuZ, China und wir, Moove, Nico Lange, Schlusskonferenz, Flurfunk Geschichte. The RSS parser already reads them.

Still open: comprehension questions from transcripts (needs the free model path + "modellgeschätzt" label), speaking retell
after a listening beat, on-device Whisper for feeds without transcripts, level estimate on Entdecken cards (feed summaries
are under the 40-word minimum, so this needs the fetched article text).

### Merge 11 (8 Dec 2026) and what follows
- merge 11 = `e7665522` (Originaltexte exercises + level estimate). Gate: CI #48076924846 unit shards, script checks, R8 green;
  lint app 26/58, audio-app 7/6 (baseline); RC smoke #48076931244 PASS, 52 checks: the walk answered an exercise online and
  offline ("Übung 1 von 5", gap sentence, option tapped, ✓ + Weiter). Rollback `rollback/pre-merge11` = `04bfc125`.
  (`rollback/pre-merge10` = `b67012ed`; it was moved by mistake for a minute and restored.)
- On the branch, not merged yet: `70a4b01` video feeds + playback probe (gate running), `HoerbuchRetellScreen`
  (Nacherzählen: rule-based key-word count, no AI, no grade), rule-made exercises under a publisher podcast transcript
  (`PodcastPlayerCard.transcriptExtras`; never under a local KI transcript).

### Level calibration (8 Dec 2026, branch `claude/level-calibration`) - UNVERIFIED, written not compiled
- `LevelCalibration` (domain-engine) + `LevelCalibrationStore` (prefs file `sonare_level_calibration`, excluded from backup): per-band counters from the article gap exercises only (Fehler-Journal and vocabulary are not read). Hint "für dich: eher leicht / passend / eher schwer" on Entdecken cards only after 15 answered exercises; "Niveau (Schätzung)" always stays.
- Unverified: compile of all touched files; `LevelCalibrationTest`, `ExploreFitSortTest`; chip `explore_sort_fit` ("Für mich passend") layout next to Filter on a 390dp screen; sort effect on device; counters written under Entdecken-opened and Lesetexte readers; rc_walk strings untouched but the walk has not been run.
- Not done: podcasts list sort (no cached text there, so no band); hint in the reader header.
## 8 Dec 2026: real media in the daily session (branch `claude/session-real-media-wire`), UNVERIFIED list

What was built (read from source, nothing compiled or run): the video route of `docs/instinct/2026-12-08-session-real-media-design.md`
(branch `claude/session-real-media`). On listening-focus days (Tue, Sat; `WeeklyRhythm`) the existing "Authentisches Hören" beat can carry a
collapsed "Originalvideo" card: a direct publisher MP4 from `VideoFeedLibrary`, kept only if `VideoSourcePolicy.isPermittedDirectMedia`.
No new `DailyBeatType`, beat id, title or count changes; `DailySessionBeat.realVideo` is nullable (default null). Pool: `LiveVideoPool`
(domain-engine), filled by `MainViewModel.warmLiveVideoPool()` (one video feed per day via `PodcastRssClient.fetchFeed`, 6 h disk cache);
offline or on any error the pool stays empty and the session is exactly as before. Not done: Hörbuch and Originaltexte in the session
(still blocked on the owner's probe-type decision in the design note, section C); they stay in Studio.

Unverified, with what would verify each:
1. Compiles: `./gradlew :app:compilePersonalDebugKotlin`. Risks: `RealVideoAttachment` import in `LiveVideoPool` (same module, other package),
   `DsGhostAction` resolving to the ui-components one in `VisualSessionBeat.kt`, `PodcastRssClient.fetchFeed(getApplication(), feed)` types.
2. Unit: `:app:testPersonalDebugUnitTest --tests 'com.example.data.resource.LiveVideoPoolTest' --tests 'com.example.ui.screens.RealVideoAttachmentCardTest'`.
   No optimizer-level test was written (fixtures too heavy to write blind): that `buildOptimalStint(realVideo = X)` stamps X on the listening beat
   and nothing else is unproven. Existing session tests should be unchanged because `realVideo` defaults to null; confirm
   `SessionJourneyAuditTest`, `SevenPhaseJourneyTest`, `SourceConnectedSessionIntegrationTest`, `AuthenticContentSessionLoopTest`.
3. Emulator, online, on a Tuesday/Saturday (or clock set): Heute > session reaches "Authentisches Hören", card "Originalvideo einblenden" shows with
   "Quelle: ...", tap plays in `VideoLearningPlayer`, "Weiter zum nächsten Schritt" still works afterwards.
4. Emulator, wifi off after a cold start with no feed cache: no card, beat unchanged, session completes.
5. `rc_walk.py`: only a NOTE was added ("Originalvideo offered"); the walk never taps it, so Weiter/Prüfung starten flows are untouched.
   Whether the first-launch race matters (session built before the warm-up finishes, so day-one has no video) is unobserved.
6. Whether the video counts as listening evidence: it does not (no comprehension check); the audio mission's probes are unchanged.
7. Wikimedia/Commons catalogue videos and ZDF embed pages are not in this pool (direct feed MP4s only).

## 8 Dec 2026: Text des Tages + exercise feedback (branch `claude/daily-intake-feedback`), UNVERIFIED list

What was built (written, nothing compiled or run): (a) `LiveTextPool` (domain-engine) holds real texts from LOCAL data only: the newest 60
cached Entdecken articles (`cached_article_bodies`) and the bundled Originaltexte, filled by `MainViewModel.warmLiveTextPool()`; if the learner is
calibrated (`LevelCalibration.comfortBand`) the nearest estimator bands come first, otherwise any text. `DiagnosticController` passes
`LiveTextPool.attachmentFor(todayEpochDay)` to `buildOptimalStint(realText = ...)`, which stamps it on ONE existing beat (reading beat, else first
media beat, else first beat; `StintSequenceOptimizer.chooseTextBeatIndex`). No new `DailyBeatType`, no beat added or reordered; `DailySessionBeat.realText`
is nullable. `VisualSessionBeat` renders a collapsed "TEXT DES TAGES" card (`session_real_text*`, title + "Quelle: ..." + "Niveau (Schätzung)"); a tap
opens 3 gap exercises. Empty pool / no ranks / all items flagged: no card, session unchanged.
(b) The seam: `fun interface SessionExercisePicker { fun pick(text: String, max: Int): List<ArticleExercise> }` (domain-engine,
`SessionExercisePicker.kt`); default = `DefaultSessionExercisePicker(ranks)` which calls `ArticleExerciseExtractor.gapExercises(paragraphs, ranks, max, seed)`
(the base has no `extract(text)`; `gapExercises` is the existing entry point). The card takes an optional `picker` parameter; `LiveTextPool.exercisesFor(text, picker, max)`
is the only caller and drops flagged ids.
(c) Feedback: `ExerciseFeedbackRow` (tags `exercise_feedback`, `exercise_feedback_easy|fit|hard|unclear`, `_label`, `_done`) under the solution sentence in
`ArticleExercisesSection` (articles, Originaltexte, podcast transcripts) and in the session card, above "Weiter". Stored by `ExerciseFeedbackPrefs`
(file `sonare_exercise_feedback`: tallies per band + flagged ids, FIFO 500). EASY adds one correct and HARD one incorrect answer to `LevelCalibrationStore`
for the text's band; FIT/UNCLEAR do not. UNCLEAR flags the item id; `ExerciseFeedbackStore.isFlagged(id)` (domain-engine, in-memory, pure) is loaded at startup.
`ArticleExercisesSection` now asks the extractor for 5 + flagged headroom, filters flagged ids and takes 5.
(d) Backup decision: the file is NOT in the snapshot scope (`BackupScope.SHARED_PREFS`): it is a derived calibration signal like `sonare_level_calibration`, and
`BackupPayload` requires every SHARED_PREFS entry, so adding one would make existing snapshots unrestorable without a schema bump. It is excluded in
`backup_rules.xml` and both `data_extraction_rules.xml` sections, and "Alle Lerndaten löschen" now clears it and `sonare_level_calibration` (the latter was not cleared before).

Unverified, with what would verify each:
1. Compiles: `./gradlew :app:compilePersonalDebugKotlin`. Risks: `return@runCatching` inside the suspend `warmLiveTextPool`; `text.band!!` smart cast in `SessionTextOfDay.kt`;
   `AppButton(modifier = Modifier.weight(1f))` inside a `Row` with default `fullWidth`; `viewModel(viewModelStoreOwner = it)` in the beat renderer (same pattern as `TranscriptQuestionsSection`);
   `StintSequenceOptimizer.chooseTextBeatIndex` placed inside the `object`; `LiveTextPool` using `LevelCalibration.orderByFit` generics.
2. Unit: `:app:testPersonalDebugUnitTest --tests 'com.example.ExerciseFeedbackTest' --tests 'com.example.data.resource.LiveTextPoolTest' --tests 'com.example.ui.screens.ExerciseFeedbackPrefsTest'`
   and the existing `LevelCalibrationTest`, `LearnerDataBackupTest`, `BackupScopeDriftTest`.
3. No optimizer-level test that `buildOptimalStint(realText = X)` stamps X on exactly one beat (fixtures too heavy blind); only the index choice is tested.
4. Emulator, online with at least one cached article (open one in Entdecken first) or any day (Originaltexte are bundled): Heute > session shows the collapsed card on the reading beat;
   "N Übungen zum Text" opens it; answer, feedback row appears, one tap gives "Danke, gemerkt.", "Weiter" still works. First-launch race: the pool is filled after startup, so a plan built
   before the warm-up has no card until it is rebuilt.
5. `rc_walk.py` not run and not changed. Its exercise walk now sees the feedback row between the solution and "Weiter" (labels "Passend"/"Unklar" are single words but only appear after answering);
   the walk already scrolls to find Weiter/Fertig. The card's own "Weiter" is only on screen after the toggle is opened, which the walk never does.
6. Layout of four weighted tertiary buttons on a 360 dp screen ("Zu schwer" may wrap); feedback row on the dark Originaltexte surface (contentColor White).
7. `ArticleExercisesSection.kt` is likely also edited by the `claude/exercise-types` branch: expect a small merge conflict at the `exercises` remember block and above the "Weiter" button.
8. Whether the nudge is statistically sensible (one tap = one extra answer) is a prior, not fitted; the calibration needs 15 answers before any hint shows.

## Podcast playback controls (8 Dec 2026, branch `claude/playback-controls`)

Found at HEAD 3424ec28: the podcast player (`PodcastPlayerCard`, ui-media) already had a speed button (not persisted, 1.45x top) and tappable cue words wired to the host
lookup (`lookupTappedWord`, word sheet, save-to-vocabulary) in every host (Podcasts, Entdecken, session beat). The Hörbuch screen already has speeds, sentence loop and prev/next
(`AudioTransportLogic`); left untouched. Audio is `MediaPlayer` (HybridC1AudioController), not ExoPlayer; `PlaybackParams.setSpeed` leaves pitch at 1.0, so pitch is preserved.

Changed: (1) speed steps 0.75/1/1.25/1.5 (was 1.45), bounds in the controller are now 0.75..1.5; chosen speed saved per user by `PodcastSpeedPrefs` (podcast DataStore key
`pod_playback_speed`) and re-applied when playback starts (stream start resets the controller to 1.0). (2) `SentenceLooper` (pure, ui-media): segments only from cues with real start
times (end = cue end, else next timed cue start, else episode duration); buttons `podcast_sentence_prev`, `podcast_sentence_next`, `podcast_sentence_loop` ("Satz wiederholen") appear
only when at least one segment exists. (3) No code change for tap-a-word: already present; only verified by reading.
`MediaControllerLifecycleTest` expectation 1.45 -> 1.5 (deliberate bound change).

Unverified, with what would verify each:
1. Device: loop restart is driven by the controller's 250 ms position tick, so the loop can overshoot a sentence end by up to ~250 ms and restarts with a short audible seek. A tighter loop needs a faster tick or ExoPlayer clipping.
2. Device: pitch really stays natural at 0.75x and 1.5x on API 24 to 28 (PlaybackParams on MediaPlayer; vendor decoders differ).
3. Speed re-apply races: after starting an episode the first moments may play at 1.0x until `isPlaying` flips (effect keyed on isActive/isPlaying/userSpeed).
4. Layout: the control FlowRow now has up to 7 buttons (skip x2, Tempo, 3 sentence buttons, Schlaf-Timer); check wrapping on 360 dp and the visual acceptance.
5. `rc_walk.py` not run; it parses only Abspielen and the clock on the video player; no existing tag or string was changed, the new buttons are additive.
6. `pod_playback_speed` is not in the backup snapshot scope (DataStore, like the resume position); a restore resets speed to 1.0x.
7. Robolectric test `PodcastSentenceControlsTest` checks presence/absence only; the loop seek itself is covered purely by `SentenceLooperTest.decide`, not against a live MediaPlayer.
## Grammar-pattern SRS, "Grammatik fällig" (8 Dec 2026, Claude Code, branch claude/grammar-srs)

What it is: a grammar pattern (Konjunktiv II, "obwohl" + Nebensatz, Zeitkonnektoren, damit/indem/sodass, falls/sofern, Präposition + Genitiv,
Funktionsverbgefüge, Partizip als Attribut) is one FSRS card. One review event = one round of 3 real sentences tagged with the pattern; the share right
becomes the grade (all right 3, half or more 2, otherwise 1 = lapse). Scheduling is `GrammarPatternScheduler.review`, a thin call into the existing
`FsrsScheduler.next` with the stored FSRS weights and the learner's target retention (no second scheduler). Each review is also passed to
`FsrsPersonalizationStore.appendReview` with card id `gram_<patternId>`, so grammar joins the same observation stream as vocabulary and `pron_` cards.

Files: `domain-engine/.../GrammarPatternCatalog.kt` (closed list, plain German names, mapping from cloze topic tag / answer word / MistakeCategory + forms),
`GrammarDueQueue.kt` (state, scheduler, queue API for other screens: `GrammarDueQueue.due(states, seeds, nowMs, limit, available)` / `count`),
`GrammarPatternStore.kt` (file-backed), `data-app/.../GrammarRoundBuilder.kt` (round from bundled cloze items; `GrammarClozeItem` gained a nullable `topic`),
`app/.../GrammarFaelligScreen.kt`, route `ROUTE_GRAMMATIK_FAELLIG`, one tile "Grammatik fällig" (tag `fortschritt_tool_Grammatik-faellig`) in Fortschritt > Werkzeuge.

Content rule: sentences are the bundled real-text cloze batches (Wikipedia/Wikinews/Tatoeba, gapped by rules, no AI text); source credit is shown after each answer.
The base has no `ArticleExerciseKind`; `ArticleExerciseExtractor` only makes one kind (content-word gap), which is not grammar-specific, so it is not used for rounds.
`GrammarPatternCatalog.forArticleExercise` maps an extractor gap to a pattern when its answer is a closed-class marker word, but nothing calls it yet.
Passiv and Präposition + Dativ are NOT in the catalogue: no real-text source with a reliable rule exists, and the owner rule forbids written items. Owner decision needed
(or a rule-based extractor on real text for participle II + werden / dative-only prepositions) before they are added.

Due rule: a pattern is due when its card's FSRS due time passed, or it has no card yet but the unmastered Fehler-Journal points at it (GRAMMAR/WORD_CHOICE/CASE_ENDING entry
whose correct form contains a marker word). New learners with an empty journal see nothing due plus a "Weitere Muster" list for free practice; first practice creates the card.
Not due-listed on Heute: the other agent's Schwachstellen screen (claude/weak-spot-review) can call `GrammarDueQueue.due(...)` fed by `loadGrammarFaelligData` (internal, app module).

Backup decision: the card states live in `filesDir/fsrs/grammar_patterns.tsv`, inside the directory already in `BackupScope.FILE_DIRS` ("fsrs", flat, file name passes `isSafeFileName`)
and already deleted by "Alle Lerndaten löschen". So they are backed up and wiped with no change to `BackupScope`, `BackupScopeDriftTest` or `backup-format.md`. Reasoning: they are learner progress
(not a derived calibration like `sonare_exercise_feedback`), and a new top-level store would have forced a schema bump because `BackupPayload` requires every scope entry. Older backups simply have no file.

Unverified, with what would verify each:
1. Compile + tests: `flock /tmp/gradle.lock ./gradlew --no-daemon :app:compileDebugKotlin :app:testDebugUnitTest --tests 'com.example.GrammarPatternSrsTest' --tests 'com.example.ui.screens.GrammarFaelligScreenTest' --tests 'com.example.ui.screens.FortschrittWerkzeugeWiringTest' --tests 'com.example.LaneHDockRouteTest'`.
2. Backup round trip of `grammar_patterns.tsv` (export, wipe, import): `LearnerDataBackupTest` covers the directory generically, not this file; check on device.
3. Emulator: Heute > Fortschritt > Werkzeuge > "Grammatik fällig"; with an empty journal it shows no due pattern and "Weitere Muster"; a round of 3 sentences, "Fertig", then the pattern is not due (interval
   from FSRS) and `filesDir/fsrs/fsrs_review_log.tsv` has a `gram_*` line. `rc_walk.py` is untouched; it does not open this screen and does not count Werkzeuge tiles (checked by grep), but a tile-count test could exist outside what grep found.
4. Mixing grammar into the vocabulary FSRS fit: the personalizer fits one global weight set over all card ids. Grammar rounds are coarser events (one per round) and the grade scale is share-correct, not recall; with few reviews
   this is small, but judge from real logs whether it biases the fit; the `gram_` prefix makes it easy to filter out in `FsrsPersonalizer` if needed.
5. German quality: pattern names and hints are written by Claude Code (UI text, not learner content); they need an editorial look. Hint for `konnektor_final_modal` lists "sodass" as Folge, `damit`/`indem` as Zweck/Art und Weise.
6. Some cloze items accept two answers (rule-made distractors); the screen does not say so (the article card does). Tatoeba Konjunktiv items offer inflected forms of one verb, fine; Wikipedia Funktionsverbgefüge items are verb-only gaps.
7. A round only records when the learner taps "Fertig" on the result card; leaving mid-round records nothing.

## 9 Dec 2026, branch claude/writing-feedback: "Eigenen Text prüfen" (free writing on the learner's own text)

Entry: Studio > Schreibaufgaben > new tile "Eigenen Text prüfen" (tag `schreiben_own_text`) under the four Textsorten tiles; opens `OwnTextFeedbackScreen`.
Offline part: `OwnTextFeedback.metrics/observations/weakSpotHints` (words, sentences, variety, repeated 5+ letter words at 4x, connectors from a closed list defined in
`OwnTextFeedback.CONNECTORS` because `ClauseExerciseGenerators` is not on this base, unmastered Fehler-Journal wrong forms). Gate: 40 words minimum, 6000 chars maximum.
AI part: on tap only, `AiTask.WRITING_EVALUATION` through `AiOrchestrator` (key and model fallback chain unchanged), prompt id `own_text_feedback-v1`.
`parse` rejects the whole reply unless all four criteria occur once with a valid estimate and every quote is verbatim (folded) in the learner's text. Mistakes are optional and dropped
individually (non-verbatim quote, identical correction, correction longer than 2x quote + 40 chars). Cache: `filesDir/own_text_feedback/<sha256>.json`, raw reply, re-validated on load.
Journal: only after "In Journal übernehmen" (`MistakeSkill.WRITING`).

Unverified, with what would verify each:
1. Tests: `:app:testDebugUnitTest --tests 'com.example.OwnTextFeedbackTest' --tests 'com.example.ui.screens.OwnTextFeedbackScreenTest' --tests 'com.example.ui.screens.SchreibenAufgabenInteractionTest'` (see report for what actually ran).
2. Emulator with a real Gemini key: paste a ~100 word German text, "Regeln prüfen", "KI-Einschätzung": does Gemini return quotes that survive the verbatim check, or does strictness produce "keine Einschätzung" too often? Tune prompt, not the validator.
3. `filesDir/own_text_feedback` is not in the backup scope; it must be excluded in `backup_rules.xml` / `data_extraction_rules.xml` if those are include-only on main (the new directory is simply not included then; confirm).
4. `rc_walk.py` not run and not changed: the first Schreiben step has one extra tile; the walk only checks the Studio tile subtitle "Textsorten üben".
5. Early `return` in `SchreibenAufgabenScreen` when the own-text screen is open: state-slot behaviour on toggling back is untested on a device.
6. German wording of the offline observations and the prompt is not editorially reviewed. Connector list is a hand-made closed list ("da", "doch", "denn" can be non-connectors).
7. Whole text is sent to Gemini on tap (learner's own key); the note on screen says so only in general terms.
## Gesprächspartner (KI) (branch claude/conversation-partner, 8 Dec 2026)

What it is: Sprechen > "Gesprächspartner (KI)" (`speak_ki_partner_btn`, SpeakHomeScreen, additive: one state + one button + early return, like the Teil-2 partner).
Six fixed situation cards (`ConversationPartner.scenarios`, neutral task descriptions, no drafted dialogues). The learner writes (or dictates, consent from
`ContentPrefs.VOICE_RECORDING_CONSENT` like Nachsprechen/Hörbuch retell) and the KI answers in role. Every KI turn carries the label "KI" (`kipartner_ai_label_<i>`);
the optional correction ("Korrektur (KI-Einschätzung)" toggle, default on) is the learner's own sentence with at most 3 minimal changes, each `original` verified
to occur in the learner's turn and each fix to occur in the corrected sentence (`ConversationPartner.parse`); otherwise the correction is dropped. End-of-session summary
(`ConversationPartner.summarize`, no model call) groups identical errors and offers "Ins Fehler-Journal" per error (`MistakeSkill.SPEAKING`).
Files: `app/.../ConversationPartner.kt` (pure), `ui/screens/ConversationPartnerScreen.kt`, tests `ConversationPartnerTest`, `ui/screens/ConversationPartnerScreenTest`.
Shared edits: `SpeakHomeScreen.kt` (+22 lines), `AiOrchestrator.run(..., maxRetries: Int = 2)` (additive, default unchanged; the partner passes 0 so the provider-level retry loop does not run).
Bounds: last 8 turns, 500 chars per learner turn, 600 per history turn and reply, 15 learner turns per session, one call per tap, no automatic retry (the learner's text stays in the field).
The Gemini model fallback inside `GeminiApiClient` (429/5xx to the next text model) still runs inside that one call; that is the existing chain, not a new retry.

Unverified, with what would verify each:
1. Compile and the two new test classes: `./gradlew :app:compileDebugKotlin :app:testDebugUnitTest --tests 'com.example.ConversationPartnerTest' --tests 'com.example.ui.screens.ConversationPartnerScreenTest'` (see the report for what ran locally).
2. Real model behaviour: no live Gemini call was made. Whether the model returns the requested JSON shape, stays in role, answers within 3 sentences and quotes `original` verbatim is unknown; the validator drops what does not fit, so the symptom would be "Die Antwort der KI war nicht brauchbar" lines. Needs one emulator run with a real key.
3. Whether `AiTask.COACH_CONVERSATION` (STRONG_CONVERSATIONAL, one model in the tier) plus `temperature = 0.6` is a good fit; the German quality of KI replies and corrections is not editorially reviewed.
4. Dictation on a device: permission prompt, consent card, `speech.finalTranscription` landing in the field; untested (Robolectric has no recogniser).
5. Layout on 360 dp and with the keyboard open (input row is below a scroll area, `imePadding` is not applied); contrast of the dark cards; long KI replies.
6. Prompt-injection safety is by sanitising and fencing plus an instruction; a model can still be talked out of role. Impact is limited to a wrong KI line (no tools, no data access, nothing executed).
7. `rc_walk.py` does not touch the Sprechen area and was not changed or run; `speak_partner_btn` and `speak_bundestag_btn` are untouched.
8. Privacy: learner text goes to Gemini via the learner's own key; the conversation is not stored. The screen says so (`kipartner_privacy`).
## Heute as one daily path (branch `claude/heute-paths`, 8 Dec 2026) — WRITTEN, see unverified list
(a) `HeutePathCard` (`HeutePath.kt`, tag `heute_path_card`) sits under the cover and above the route: headline "Heute: Hören · Spontan · Satzrahmen, ca. 22 Min" (distinct beat kinds
of the not-yet-done beats, minutes = their own estimates), one segment per beat (done/next/open) from the persisted session progress of today's exact queue, the honest streak line and the
rules sentence, and the length chips `heute_length_quick|standard|long` ("5 Min" / "Standard" / "Lang"). The cover keeps every tag and the "Jetzt eintauchen · N Min" label; with 5 Min/Lang the
label shows the planned minutes and the duration chip is hidden (it would contradict the plan).
(b) `StreakPolicy` (domain-engine, pure): a day counts with at least one recorded answer/minute; one missed day per seven is forgiven (not counted); two in a row end it; today is never a miss.
It is derived from the activity days (daily_activity + valid observations), so no stored flag. The cover's streak number now comes from it. The controller's stored `streakDays`
(DiagnosticController.updateDailyActivity, +1 only on consecutive days, no grace, never decays while idle) is NOT changed: Fortschritt still shows that number, so the two can differ after a forgiven day.
(c) `SessionLengthPlanner` (domain-engine, pure) is applied in `MainViewModel.controlState` after `orderOptionalPractice` (a manual queue edit wins). It never creates a beat or type:
QUICK = at most 3 beats, one due-review beat first (also pulled from `availableSessionBeats`), then highest EV/min within 8 min; LONG = up to 3 extra `availableSessionBeats` of beat types not in the queue
(max 15 extra min), Behalten beats stay last. Queues with a repoUnit, authentic lesson or adaptive task are returned unchanged (same guard as `orderOptionalPractice`); the card says so.
(d) Persistence: `SessionLengthPrefs`, SharedPreferences `sonare_session_length`. Learner preference, device-local, NOT in `BackupScope` (BackupPayload requires every SHARED_PREFS entry, so adding it needs a schema
bump for a one-tap setting) and not in backup_rules (include-only). "Alle Lerndaten löschen" clears it. Decision for the owner: back it up with the next schema bump if wanted.
(e) Reminder: one already exists (Profil toggle + hour, `LearningReminderWorker`, quiet hours). Its default is ON when the key was never written (`REMINDERS_ENABLED ?: true`, also the worker); the request was "off by default".
Not changed here (behaviour change for installed users; the wipe already writes false). Owner decision: flip both defaults and the `NotificationPreferences` default to false.

Unverified, with what would verify each:
1. Compile and the new tests: `./gradlew :app:testDebugUnitTest --tests 'com.example.domain.engine.StreakPolicyTest' --tests 'com.example.domain.engine.SessionLengthPlannerTest' --tests 'com.example.ui.screens.HeutePathTest'`;
   regression: `HeuteCoverSemanticsTest`, `CoachHomeScreenTest`, `RealContentShotTest`, `RedesignShotTest`, `HeuteNextStepTest`, `BackupScopeDriftTest`, `ExerciseFeedbackPrefsTest`.
2. Screenshot baselines: the new card shifts everything under the cover on Heute; shot tests that compare baselines will differ (CI "Compare baselines" job is red by design; refresh baselines deliberately).
3. Emulator: `rc_walk.py` not run. It taps "Jetzt eintauchen" (unchanged, with ymin=300) and the dock labels; the new chips sit below the cover, so check that the walk still finds the CTA and that 5 Min / Lang start a session ending in "Weiter".
4. Changing the length changes the queue signature, so partial progress of the same day is not restored under the other length (resume row disappears). By design, untested on device.
5. `restorableSessionBeatIds()` is read in composition (existing pattern for the resume row); the card's progress updates when Heute recomposes after returning from the session, not live.
6. A very short "5 Min" queue is ~8-10 min when the due-review beat is long (cap is soft: at least two beats are kept). The card shows the real planned minutes, not "5".
7. Streak line on 360 dp: the card wraps, the cover line stays the short wording. The week strip still uses the controller's stored streak for the gold dots.
8. German wording ("verziehen", "Pausentag") is mine and unreviewed.
## Verlauf: progress charts (branch `claude/progress-charts`, 8 Dec 2026)

Fortschritt gets a "Verlauf" header and one ghost button "Verlauf ansehen" (tag `fortschritt_verlauf_entry`) that expands three Canvas charts in place (no new route, no new dependency):
"Wörter behalten" (Schätzung, FSRS review log, 30/90-day shares plus weekly line), "Hörzeit pro Woche" (Gemessen, bars), "Geschätztes Niveau" (Schätzung, placement theta line with band cut points).
Aggregation is the pure `ProgressSeries` (domain-engine); files: `ProgressHistoryStores.kt` (stores + `ListeningRecorder` + `ListeningTime`), `ProgressCharts.kt` (UI).
Minimum samples (below them: no chart, only "Noch zu wenig Daten" + the note): 20 recall reviews per 30/90-day share, 5 per weekly point and 2 weekly points; 2 listening days and 5 minutes; 2 calibrated placements in different weeks.
Retention ignores each card's first logged review (learning, not recall); the log is capped, so for old cards "first logged" can be a later review, hence "Schätzung".
Listening was recorded nowhere before. New append-only `filesDir/progress/listening_seconds.tsv` (day, seconds) fed from: `HoerbuchPlayer` (play/pause/complete/error/release), `VideoLearningPlayer` (`onIsPlayingChanged`, dispose), `HybridC1AudioController.isPlaying` (podcast and lesson audio, includes AI-voice lesson audio). Wall-clock between start and stop, capped at 3 h per stretch, attributed to the end day. Not counted: `AssetAudioPlayer`, Aussprache/Diktat clips, speaking recordings, TTS outside the controller.
Level history is new: `filesDir/progress/level_history.tsv`, one line per finished adaptive placement (`MainViewModel.submitPlacement`, theta/SE/band/calibrated). Nothing is back-filled; the first point is the first placement after this ships. Only the `PlacementCat` scale is used (no mixing with the Lesen comfort band).
Backup decision: NOT added to `BackupScope`. A new `FILE_DIRS` entry makes `BackupPayload.validateComplete` reject every existing snapshot ("Dateien fehlen"); it needs a schemaVersion bump and a tolerant read first. Listed in `DEVICE_LOCAL_NOT_BACKED_UP`, wiped by `deleteAllLearnerData` (drift test checks the literal "progress"). Consequence: a restore on a new phone keeps retention (fsrs is backed up) but starts listening minutes and level history empty. Owner decision if that matters.

Unverified, with what would verify each:
1. Compile of all touched modules: `./gradlew :app:compileDebugKotlin :app:compileDebugUnitTestKotlin` (audio-app and ui-media are compiled through app).
2. Unit: `:app:testDebugUnitTest --tests com.example.ProgressSeriesTest` (domain-engine unit tests do not compile in Gradle: junit is not on its test classpath); Robolectric: `:app:testDebugUnitTest --tests 'com.example.ui.screens.ProgressChartsTest' --tests 'com.example.ui.screens.FortschrittWerkzeugeWiringTest'`; `:data-app:testDebugUnitTest --tests '*BackupScopeDriftTest'`.
3. Emulator: play a Hörbuch clip ~1 min, pause; play a news video; Fortschritt > "Verlauf ansehen": the listening panel shows "Noch zu wenig Daten" until 2 days and 5 minutes exist (then bars); retention and level panels show their empty states on a fresh install. rc_walk.py was not changed; it only sees one more header and button below Werkzeuge.
4. Canvas look (axis labels via `drawText`, bar/line colours, 360 dp width, TalkBack description on each chart) was not inspected on a rendered screen.
5. A killed process loses the running stretch (the stop event never fires); minutes can only be undercounted. A stretch across midnight is not split.
6. The weekly buckets use the device time zone at read time; changing zone moves old points between weeks.
## Meine Quellen (8 Dec 2026, branch `claude/my-sources`)

What it is: Studio > Lesen > tile "Meine Quellen" (tag `studio_tool_meine_quellen`, detail "Eigener Link oder Text", route `meine_quellen`; one additive tile, no existing label or detail changed).
The learner pastes an https link or German text; a single link line is fetched with `PublicLearningSourceFetch` (https, public hosts, size cap) and read with `NativeArticleRepository.parse`; pasted text is used directly.
Both pass `MySourceText` (pure: cleaning, 40-word minimum, stopword-ratio German check vs English, 60 000-char cap with a "gekürzt" note). Items live in `filesDir/my-sources` (`MySourceStore`: one file per item, temp + rename, max 30, a full list refuses instead of evicting, delete per item with a second tap).
The reader reuses `TextLevelLabel`, `TappableGermanText`, `ArticleExercisesSection` (with its feedback row) and `ArticleWordsSection`. Provenance: "Quelle: <host | eingefügter Text> · Vom Lernenden hinzugefügt" in list, reader header and footer; the full link is in the info sheet.

Backup decision: NOT in the backup scope, but wiped by "Alle Lerndaten löschen" (added to `deleteAllLearnerData` and to `BackupScope.DEVICE_LOCAL_NOT_BACKED_UP`, which `BackupScopeDriftTest` checks against the wipe; documented in `docs/design/backup-format.md` 1.2).
Reasons: the learner can paste it again, it may be copyrighted or private text, and a backup area needs a schema bump (`BackupPayload` requires every scope entry). It is outside the include-only Android backup rules already. Change this only on an owner decision.

Share target: NOT added. `MainActivity` is `exported=false` (launcher lives on the aliases); an ACTION_SEND filter needs either exporting it (also exposes `EXTRA_OPEN_DESTINATION`) or a new exported forwarding activity plus intent plumbing in `MainActivity`. Not a small safe manifest addition, and not emulator-verifiable here.

Unverified, with what would verify each:
1. Ran locally (all green after merging origin/main): `:app:testDebugUnitTest --tests 'com.example.domain.engine.MySource*' --tests '...MeineQuellenScreenTest' --tests '...StudioModelTest' --tests '...StudioHubTest' --tests '...NavigationRouteArgsTest'` (pure tests live in `app/src/test`, because `:domain-engine` has no JUnit dependency and its own test sources do not compile). NOT run: `:data-app:testDebugUnitTest --tests '*BackupScopeDriftTest'` (the wipe, `BackupScope` and the doc were edited consistently by hand), the full suite, lint.
2. Emulator: a real https article link (needs `<article>` or ld+json `articleBody`; pages without them get the existing "Kein vollständig lesbarer Artikeltext erkannt" message), a paste of German text, an English paste (rejected), delete, kill-and-reopen persistence, TalkBack on the delete control.
3. `rc_walk.py` not changed and not run: TILES does not list "Meine Quellen"; the new detail "Eigener Link oder Text" contains no existing needle (Fortschritt, Aussprache, Nachsprechen, Lehrwerk, Vokabelkarten, "Echte Stimmen, echter Text", "Echte Autoren, kein Lehrbuch", "Textsorten üben", Nachrichtenvideos) and `StudioModelTest.rcWalkNeedlesAreUniquePerTile` still passes. The Lesen group now has three tiles; the odd-tile layout on a 360 dp screen is not inspected.
4. Visual acceptance not done (no rendered screenshot): the input field, the "Wirklich?" delete state on a 360 dp screen, and long titles.
5. Language check is a heuristic: short German with many nouns/names may be refused, mixed German/English text may pass. Thresholds (15 % German stopwords, 6 distinct, 1.5x English share) are priors, not fitted.
6. Word taps use `viewModel.lookupTappedWord` with the item title as source; tapped words are saved to the learner's vocabulary like in Originaltexte. Wrong exercise answers go to the Fehler-Journal via the same callback as Originaltexte.
7. The level estimate and exercises need `de_frequency_ranks.json` (bundled); the German "Niveau (Schätzung)" is hidden for texts under 40 words by `TextLevelEstimator`.


## 8 Dec 2026: Whisper transcript cache + "Transkript vorbereiten" (branch `claude/whisper-transcript-cache`), UNVERIFIED list
1. Nothing here was run on a device or emulator. On-device Whisper (native lib), a real 190 MB model download, a real episode download and a real resume after a killed worker are all unverified.
2. `TranscriptCache` (audio-app) replaces the inline "newest 20 files" eviction: same file names and JSON format (existing caches stay valid), 20 MB total / 10 MB per entry, LRU by file timestamp (touched on read).
3. Resume: audio is downloaded with the existing Range-resumable fetch to `<key>.audio` (+ `.audio.done` marker); text is saved to `<key>.partial` after every 120 s chunk; a restart skips finished chunks. Only one episode's leftovers are kept. Unverified: resume across a real process kill; a 416 on a finished-but-unmarked audio file restarts that download.
4. `PodcastTranscriptWorker` (WorkManager, unique per episode, KEEP) is enqueued only from the "Transkript vorbereiten" tap. Constraints: UNMETERED (default on) or CONNECTED, optional charging, storage not low. It is NOT a foreground service: WorkManager's ~10 min job limit will stop long runs; they resume from the last chunk via retry. A foreground service/notification would make long episodes smoother (needs manifest permissions, not added).
5. The worker also installs the Whisper model when missing. The card states the 190 MB cost before the tap, the tap is the consent; the player card's own confirm dialog (foreground path "Transkript erzeugen (KI, lokal)") is unchanged and still works.
6. Foreground and background paths share one process-wide mutex; if both are started the second reports "läuft bereits" (worker retries later).
7. Honest label unchanged: cached text is rebuilt as provenance AI_GENERATED with `NOTICE_DE`. Rule that machine transcripts never feed exercises/questions: gate in the player card (now `PublishedTranscript.feedsExercises()`), plus second guards in `podcastTranscriptExtras` and `podcastTranscriptExercises`.
8. `rc_walk.py` not run; no existing tag or string was changed. New tags: `podcast_transcript_prepare`, `_prepare_start`, `_prepare_status`, `_prepare_progress`, `_prepare_cancel`, `podcast_transcript_wifi_only`, `podcast_transcript_charging_only`.
9. The prepare block is only on the Podcasts detail card (`TranscriptActionCard`), not in the Entdecken sheets.
10. On finishing while the card is watched, the transcript opens from the cache; a stale SUCCEEDED from an earlier session never auto-opens (that would trigger the player's auto-start).
## Word-level speaking feedback (9 Dec 2026, branch `claude/speaking-feedback`, not merged)
- WRITTEN + compiled + unit/Robolectric run locally: `WordAlignment` (domain-engine, stem-aware ordered diff and unordered key-word cover, one German next step),
  `SpeakingFeedback.kt` card under Nachsprechen result and Nacherzählen result (tags `hoerbuch_shadowing_feedback_*`, `hoerbuch_retell_feedback_*`; no existing tag/string changed),
  Fehler-Journal entries (Aussprache for missed/other-ending words in shadowing, Wortwahl for missed retell key words, max 3 per attempt),
  optional "KI-Einschätzung · modellgeschätzt" on explicit tap (AiTask.SPEAKING_EVALUATION, learner's Gemini key, text only).
- UNVERIFIED: emulator walk (rc_walk.py unchanged; recording needs a speech service the emulator lacks, so the card is never shown there); visual acceptance at phone widths;
  real Gemini call and its failure messages on a device; CI lint counts (new file adds no known entries but not run); journal write on device.
- Limits: the Android recogniser reports no word confidences, so "unklar" in Nachsprechen comes from the existing model-estimated acoustic words only; Nacherzählen shows no "unklar".
  A word the recogniser did not catch is not proof of a wrong pronunciation (the card says so). Pronunciation FSRS: Nachsprechen already logs line-level results via onPronunciationResult; no per-word logging added (pronunciation accuracy is not a recall measure).
  Journal may re-record the same attempt if a screen with a restored evaluated retelling is re-entered.
## 8 Dec 2026: rule-made exercise kinds (branch `claude/exercise-types`), UNVERIFIED list

Built: `ArticleExerciseKind` {GAP, CONNECTOR, WORD_ORDER, PREPOSITION}; `ArticleExerciseExtractor.extract(paragraphs|text, ranks, kinds, max, seed)` (gapExercises unchanged);
`ClauseExerciseGenerators` (closed lists and ambiguity rules documented in its header); `ExerciseTypeSelector.pick(...)`; tap-the-chunks UI with undo in
`ArticleExercisesSection`; `DefaultSessionExercisePicker(ranks, kinds)` so "Text des Tages" gets the picked choice kinds (WORD_ORDER is not rendered there);
per-kind accuracy store `sonare_exercise_kind_stats` (not in the backup include list, so never backed up). No exam, no AI text, nothing generated.
Ran: `:app:compileDebugKotlin`, `:app:compileDebugUnitTestKotlin` (green); `ArticleExerciseKindsTest`, `ExerciseTypeSelectorTest`, `ArticleExerciseExtractorTest` via JUnitCore (20 pass).
Unverified:
1. Robolectric tests (`ArticleExercisesSectionTest` incl. the new word-order test, `LesetexteReaderTest`, `LiveTextPoolTest`, `SessionTextOfDay` tests): Maven 429 on robolectric nativeruntime; run `:app:testDebugUnitTest --tests '*ArticleExercisesSectionTest'`.
2. Emulator: exercise 1 is kept a gap exercise on purpose (rc_walk expects "_____" and "Übung 1 von"); a word-order item appears from item 2 only when the Fehler-Journal holds WORD_ORDER errors. rc_walk has not been run.
3. German quality of generated items is unreviewed: connector distractors (same syntax, other class) can still allow a second reading; preposition items test case government only (distractors are the other case); word-order accepts only the original order and uses 2-3 chunks (4 rejected on purpose).
4. Journal mapping is an assumption: GRAMMAR -> CONNECTOR, CASE_ENDING/GENDER_ARTICLE -> PREPOSITION; wrong answers now journal under `exercise.mistakeCategory` (GRAMMAR / CASE_ENDING / WORD_ORDER / WORD_CHOICE) at the three MainActivity sites and in the session card.
5. Kind selection is read once, asynchronously, before "Übungen starten"; whether it lands before a fast tap on a real device is unobserved.
## Fehler melden (branch claude/fehler-melden), unverified
1. Emulator: Profil > Diagnose > "Fehler melden" opens the full-screen preview; the shown text is exactly what "Teilen" (system share sheet via FileProvider `<applicationId>.fehlerbericht`, cache/fehlerbericht) and "Bericht speichern" (CreateDocument text/plain) write. Share sheet and document picker never exercised on a device.
2. FileProvider authority/paths and the manifest merge (`:app:processDebugManifest` compiled, but no installed-APK run; `rc_walk.py` untouched and not run).
3. Preview dialog layout on a 360 dp screen (three buttons in one Row may wrap/clip); uses plain Material3, not the Immersive design system.
4. Only `ErrorReportTest` (pure, core-diagnostics) ran. No test covers `collectFehlerbericht` (needs Context/Room/Keystore) or the FileProvider path.
5. Redaction is allowlist-by-shape: crash exception MESSAGES are dropped, frames and class names kept. A class or method name is assumed never to hold learner text. Funnel props are dropped, only event names stay.
6. `ErrorLog` call sites: MainViewModel.reportFailure, beginAuthenticLessonStage, startup job, ArticleReader preference write. `reportFailure(what, ...)` callers must pass a fixed label, not learner text (not audited for every caller).
7. `ErrorLog` file (filesDir/error-log/errors.log) is not removed by "Berichte löschen"; it is bounded to 50 lines.
8. Schema version is read from the open Room DB (`openHelper.readableDatabase.version`); on a DB that is not yet open this opens it on the IO thread.

## 9 Dec 2026: Schwachstellen review queue (branch `claude/weak-spot-review`), UNVERIFIED list

Built: `WeakSpotQueue.build(records, fsrsDue, now)` (domain-engine, pure): active journal records with >= 2 sightings, last seen within 30 days; score = occurrences x recency (7-day half-life) x FSRS factor
(1 + 0.25 per lapse of a matching card, capped at +1, + 0.25 if a matching card is due); grouped by category, plain German reason ("3× in 10 Tagen: Kasus", plus "Karte 2× vergessen").
`WeakSpotRound.build` pairs a spot with a rule-made exercise (`SessionExercisePicker`, kinds PREPOSITION/CONNECTOR/GAP) only if the real sentence contains the spot's correct or wrong form; otherwise a plain repeat of the journal pair.
`SchwachstellenScreen` + route `schwachstellen`, one additive tile `fortschritt_tool_Schwachstellen` in Fortschritt > Werkzeuge (no existing tile or string changed). "Gemeistert" calls the new `ErrorJournalStore.markMastered` (applies `ErrorJournalEngine.markCorrect` x MASTERY_STREAK).
Unverified:
1. Robolectric/unit runs may not have completed (see report); run `:domain-engine:testDebugUnitTest --tests '*WeakSpotQueueTest'` and `:app:testDebugUnitTest --tests '*SchwachstellenScreenTest' --tests '*ErrorJournalStoreTest' --tests '*FortschrittWerkzeugeWiringTest'`.
2. Emulator: screen never rendered on a device; rc_walk not run (it does not touch the new tile). Visual acceptance (hierarchy, spacing, Daylight chrome reuse via LaneHDaylightScreen) not inspected.
3. FSRS link is an assumption: a saved-word card counts for a mistake only when its word/lemma equals (case-insensitive) the wrong/correct form or a word inside it. Pronunciation and other opaque card ids never match. The signal is therefore often absent.
4. Targeted exercises are rare by design (real texts in `LiveTextPool` must contain the form); most steps are plain pair repeats. The pool is only filled after the warm-up, so a cold start has none.
5. A correct pair pick calls `journalCorrectForm` (existing path), so three correct rounds retire a record; "Gemeistert" is an immediate manual override. Recency window (30 days) and weights are priors, not fitted.
6. WORD_ORDER exercises are not rendered in this round (multiple choice only).
## Passiv + Präposition + Dativ real-sentence batches (branch claude/grammar-passiv-dativ, 9 Dec 2026), unverified

Built: `scripts/build_grammar_cloze_ud.py` (+ offline `scripts/test_build_grammar_cloze_ud.py`) and three assets `c1_cloze_gram_010_passiv_vorgang.json`, `_011_passiv_modal.json`, `_012_praep_dativ.json` (150 items each; UD German-GSD CC BY-SA 4.0 and Tatoeba CC BY 2.0 FR; nothing written, every sentence is an original with one token gapped). Catalogue entries `passiv`, `passiv_modal`, `praep_dativ`; pillars reuse SATZGEFUEGE (Passiv) and NOMINALISIERUNG (Dativ), no new `C1Pillar`.
Unverified:
1. No human spot check yet (the doc asks for 50 items per topic). German correctness of the selection is rule-based only; Tatoeba items rest on regex plus a UD-derived participle/noun lexicon, so wrong picks are possible.
2. Vorgangspassiv options wird/wurde/werden/wurden: tense (wird vs wurde) is often not fixed by context, so two options can both be grammatical. The prompt is the existing "Welches Wort stand im Originalsatz?" (original wording), but a learner can read it as a grammar question. Passiv-mit-Modalverb distractor "sein" can be grammatical (Zustandspassiv reading). Editorial decision needed (e.g. restrict to cued tense, or drop wird/wurde pairs).
3. UI hints (`hintDe`) and names ("Passiv mit werden", "Passiv mit Modalverb", "Präposition + Dativ") are my wording, not editorially reviewed.
4. Pillar choice (NOMINALISIERUNG for Dativ) is a stop-gap; no pillar fits Präposition + Dativ.
5. UD HDT: licence note is "text for academic use" (heise). With the no-text-modification rule HDT yields zero items (its text is tokenised with a space before punctuation), so nothing from HDT ships. Do not enable HDT without an owner decision on that note.
6. Tatoeba per-sentence licence column was not re-checked (convention CC BY 2.0 FR, as in the existing batch); UD source URL points at the repository (master as fetched 9 Dec 2026), not a pinned commit.
7. Emulator: Grammatik-fällig screen with the new rows, round flow and rc_walk.py not run; CI/lint baseline not run.
## 9 Dec 2026: Umgangssprache cloze batches (branch `claude/umgangssprache-content`), UNVERIFIED list
Built: `scripts/build_colloquial_batches.py` (+ offline tests), 893 real-sentence cloze items (Wiktionary 633, Tatoeba 260), 6 unwired pairs, three new `GrammarPatternCatalog` patterns. Ran: python tests (11 OK); `ClozeBatchIntegrityTest`, `GrammarClozeLoaderTest`, `GrammarPatternSrsTest`, `GrammarFaelligScreenTest` (26 pass).
Unverified:
1. Emulator: the three new rows in Grammatik fällig / Weitere Muster were never seen on a device; `rc_walk.py` not run.
2. Wiktionary licence (CC BY-SA 4.0) taken from general knowledge of Wikimedia; no live footer read. Whether unreferenced Wiktionary examples are original editor text cannot be verified.
3. Tatoeba sentences may be CC0 or CC BY 2.0 FR individually; all are labelled CC BY 2.0 FR. Tatoeba audio not used (audio licences blank or NC).
4. German quality: ambiguous particle distractors, regional/rare words and odd sense labels were not reviewed by a human; the pattern names and hints are drafts.
5. Common Voice, Leipzig, Wikiquote, UD, FOLK, OpenSLR: not inspected.
6. Full CI, lint baseline counts and the screenshot job not run.

## Unverified: YouTube channels in-app (9 Dec 2026, branch claude/youtube-channels, not merged)

Nothing below ran on a device or emulator. Unit tests only (see Tests). `rc_walk.py` untouched and not run; no string it matches was changed (added only: "YouTube", "Kanäle" headers and `yt_*` tags on the Podcasts screen).

What was built
- `com.example.youtube` (domain-engine): channel registry (11 channels, Easy German first), Atom feed parser, official IFrame embed helper (youtube-nocookie.com/embed/ID + IFrame API JS bridge page), caption parser (json3 + track list), caption kind labels.
- `YouTubeChannelRepository` / `YouTubeCaptionRepository` (data-app): channel feed fetch with filesDir cache (stale list offline, honest failure when nothing cached); caption fetch that returns `Unavailable` on any miss.
- `YouTubeLearningPlayer` (ui-media): WebView + IFrame API, currentTime polling, seek by tapping a caption line, `onError` 100/101/150 -> "Auf YouTube öffnen", 20 s not-ready timeout -> same fallback, synced tap-a-word captions (TappableGermanText -> existing lookup/save sheet) only when captions were really fetched.
- Podcasts screen: section "YouTube / Kanäle" with channel cards and a video list per channel. Entdecken: the Easy German, ARTE and Terra X link-out cards now open the in-app channel (`ExploreOpenRoute.YOUTUBE_CHANNEL`) instead of the browser.
- Daily session: `LiveVideoPool.updateFromYouTube` (3 channels/day from MainViewModel warm-up, no Shorts); `attachmentFor` ranks by channel topics + title keywords through `InterestTopics.preferMatching` with the normal VARIETY_PERIOD; the session's "ORIGINALVIDEO" card plays a YouTube item with `YouTubeLearningPlayer`.
- Deutsch perfekt: two curated link-outs (Deutsch lesen, Deutsch hören), no text copied.

Findings from the sandbox (9 Dec 2026)
- Channel Atom feeds: work (HTTP 200) for all 11 channels. The feed returns ~15 newest entries and many are Shorts for Easy German.
- Captions: `https://www.youtube.com/api/timedtext` (type=list, lang=de, kind=asr, fmt=json3/vtt/srv3, video.google.com variant) returned HTTP 200 with an EMPTY body for every video tried, including a video that certainly has captions (jNQXAC9IVRw). The watch page returns playabilityStatus LOGIN_REQUIRED from this sandbox and contains no captionTracks. So no real caption response was captured; the caption code path is unproven against real YouTube. Expect "Kein Transkript" to be the NORMAL outcome until someone tests on a phone. I did not use stream extraction, innertube or any key.
- oEmbed works (HTTP 200 for embeddable videos); not used in code.
- Embedding: iframe page `youtube-nocookie.com/embed/ID` returns 200 from the sandbox. Whether it plays inside the app WebView (Referer/origin, error 153, consent) is untested.

Needs a real-phone check
1. Easy German: Podcasts > YouTube > Easy German > tap a video: does the player start, does audio play, do Shorts-free long videos load?
2. A channel/video with embedding disabled: expect the message and "Auf YouTube öffnen".
3. Does the transcript ever appear (see captions above)? If never, the next step is an owner decision (e.g. a different legitimate caption source), not more scraping.
4. Daily session on a Tuesday/Saturday (LISTENING focus) online: ORIGINALVIDEO card with a YouTube item; offline: no card.
5. WebView back/rotation behaviour, WebView memory when several players are opened in a list (each opened player is destroyed on close).
6. "Holzkopf" (UCKvJtakYfTEn-JqqwKbiuOg) is the channel titled "Holzkopf"; confirm it is the "ein Holzkopf" the owner means. "Terra X" has no single main channel found by handle; Terra X History, Lesch & Co and Nature were registered instead.

UI strings to review (German): "YouTube", "Kanäle", "Aktuelle Videos der Kanäle, abgespielt im YouTube-Player. Transkripte erscheinen nur, wenn YouTube Untertitel herausgibt.", "Videos werden geladen …", "Die Videos lassen sich gerade nicht laden", "Du bist offline und diese Liste war noch nie geladen.", "Gespeicherte Liste; neue Videos erscheinen, sobald du online bist.", "Kanal auf YouTube öffnen", "Quelle: <Kanal> (YouTube) · YouTube-Player, das Video wird nicht gespeichert", "Auf YouTube öffnen", "Kein Transkript: …", "Transkript wird gesucht …", labels "Untertitel des Kanals" / "automatische YouTube-Untertitel" with the notices in `YouTubeCaptionKind`, and the two Deutsch perfekt cards. Rule 4 (no AI-written content) is kept: transcripts, if ever shown, are YouTube's own tracks with a source label; the existing curated-bank rule "auto captions never served for study" in `VideoTranscriptIngestion` is NOT changed, YouTube auto captions are a separate, labelled path per the owner request: say if you want them gated off.

Deutsch perfekt verdict (9 Dec 2026): `deutsch-perfekt.com/deutsch-lesen` is freely readable without login (page is described by the site as "kostenlose Lesetexte"), robots.txt allows /deutsch-lesen/ and /deutsch-hoeren/ for all agents, a sitemap exists (`/sitemap.xml`, 866 URLs, 234 under deutsch-lesen, 114 deutsch-hoeren, 37 audio-gratis), no RSS (`/feed`, `/rss` are 404). The publisher is ZEIT SPRACHEN; its online terms (unternehmen.zeit-sprachen.de/online-agb) give no right to copy texts. Verdict: link-out only (in-app study card with source credit), no copying or caching of article text. Deep-linking individual articles from the sitemap is possible later, but needs an owner decision on copying/cached reading.

## Update 9 Dec 2026: YouTube channels on the CI emulator (branch claude/youtube-channels)

Workflow `.github/workflows/yt-smoke.yml` + `tools/emulator/yt_walk.py` (API 34 x86_64 emulator on a GitHub runner, real internet, WebView 113). Runs: 48282669186 (f5fcddad), 48284936171 (1e52332f), 48286614736 (754725c2, emulator step hung after finishing; cancelled), 48296974726 (c51ba12c, artifact `yt-smoke-evidence`).
- 1 Podcasts screen "YouTube / Kanäle" + Easy German card: PASS (screenshot yt_01_channels_section.png).
- 2 Channel lists real videos from the official feed: PASS (8 rows, dates 2026-12-06 / 12-02 / 11-29; app log feed chars=32441; runner curl feed HTTP 200, 32718 bytes).
- 3 Player reaches playing: FAIL / NOT VERIFIED. Bug found and fixed on this branch: the IFrame measured 372x0 (player never rendered; fixed in 754725c2 with a 16:9 wrapper, thumbnail + play button now render). After the tap the player reports state -1, 3, then error 150 (diag errorCode "auth") for all three tested videos (9ckIoiTFgAY, 0wMd6GlTlbE, EyZhg_o6V84). A tap that opened the watch page in the system WebView showed "Sign in to confirm you're not a bot": YouTube bot-checks the GitHub datacenter IP. So playback is NOT proven on any device; whether a phone on a home connection plays needs a real phone. No audio was ever audible-checked. The error text now says "... oder YouTube verlangt hier eine Anmeldung".
- 4 Transcripts: none fetched. Runner curl: api/timedtext (type=list, lang=de json3, asr) answered HTTP 200 with 0 bytes for all 3 ids. App log: `list ... bodyChars=0` for every video, panel shows "Kein Transkript: ..." (honest state). Runner curl of the watch page showed captionTracks present for 2 of 3 ids (watch page 467-471 kB, playabilityStatus OK) and LOGIN_REQUIRED for the third; the app does not read the watch page, so the transcript feature currently yields nothing.
- 5 Daily-session ORIGINALVIDEO card: NOT VERIFIED. session_walk ran without crash (no FATAL) but the card never appeared (0 dumps contain ORIGINALVIDEO); no YouTube attachment was surfaced to a fresh-install session.
- Crash check: PASS in every run. Needs a real phone: playback + audio, residential-IP embed behaviour, transcript availability, session card.
- Walk bug noted: yt_walk's per-video log parser matched "SonareYT:" instead of "SonareYT(" so its verdict lines say onReady=False; the evidence is in logcat_tail.txt (fixed in the last commit, unrun).
