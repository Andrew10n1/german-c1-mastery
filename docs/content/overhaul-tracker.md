# Content overhaul tracker (Workstreams 01–09, start 23 Nov 2026)

Historical baseline: `docs/content/content-overhaul-audit.md` (WS01). Current media status:
`docs/content/media-linked-vocabulary-audit.md`; current requirements status:
`docs/qa/master-spec-traceability.md`. Rules: document out-of-scope findings instead of fixing
them; no fabricated sources; every change validated and committed.

## Status reconciliation (27 Nov 2026)

Current repo state: `main` @ `291f323`; suite 159 classes / 929 tests / 0 failures /
0 errors / 79 skipped (`--rerun-tasks`, 27 Nov 2026 evening). Since the 26 Nov reconciliation, the work has been engine-side
(ultra-precision calibration `a39b898`, tier-gate enforcement `205ead4`, reliability pass
`8be3e7c`), diagnostics-side (session-start crash fix `d8aa421`, crash-report export `9659fd4`),
visual-side (Focus Stage batches `5ef748c`/`04564c5`, the §47.7 Coach-hub + photography batch,
then the premium visual/UX mission `a60263c`/`3f8ba4b`/`291f323` — all committed on `main`).
Curriculum content itself did not change in this window; the counts in the 26 Nov reconciliation
below still describe the bundle.
Releases v1.2.4 and v1.2.5 (signed `app-release.apk`) are on GitHub Releases.

## Status reconciliation (26 Nov 2026)

This tracker records historical workstream outcomes, not current release sign-off. Later
media curation supersedes the earlier listening counts: all 36 lesson entries now have reviewed
source content and `keyTerms`; all 25 configured direct audio URLs returned HTTP 206 with an
audio MIME type to a one-byte Range request. Four exact SWR episodes were resolved from the
official SWR Wissen RSS feed. The remaining 11 DLF Kultur pages returned HTTP 200 but expose no
verified exact-episode audio in the inspected markup. Approved publisher pages are embedded
in-app, but playback and local Whisper access depend on the exact source. Three Explore videos
have reviewed captions and embedded publisher pages; the lesson-video transcript remains
separate. See
`docs/content/media-linked-vocabulary-audit.md` and `docs/qa/master-spec-traceability.md`.

The 26 Nov pass also fixed the legacy media-quiz answer-order leak, removed the answer term
from the `c1x-data-percent` listening task, and added an optional first-listen main-idea note.
The latest focused ASR/content run compiled Kotlin but could not reach tests because Android
Gradle selected a JRE without `jlink` for the Android JDK-image transform; see the traceability
validation note. Earlier `UebenHubScreen.kt` `dp` failures are not reproduced in that run.

## WS01 — Audit
- Status: **COMPLETE** (was already on main).

## WS02 — Curriculum rebuild (assets)
- Status: **COMPLETE (core)**. Committed on 23 Nov 2026.
- `s2-data` (Sport · U17-Passquoten, Partizipialattribute) replaced by `s2-psy-attention`
  (Psychologie/Arbeitswissenschaft, wer/was-Relativsätze + Gewissheitsgrade) — full schema parity
  (contexts ×6, content ×18 fields incl. ~700-word reading, deck with pre-shuffled clause puzzle,
  curated listening reference). 36 units / 36 decks / 36 lesson-listening entries / 27 bridges.
- 78 context strings across all 27 remaining legacy `s*` units re-framed out of the forced
  EV/U-Youth-football/Swabian triangle into 11 varied domains (health, university, media, municipal,
  commerce, IT, culture, logistics, psychology, generic engineering, association work).
- Eight `c1x-*` stub listening dialogues (121–202 chars) replaced with genuine multi-turn dialogues
  (550–750 chars) exercising each unit's grammar target; eight listening episodes added on the
  already-verified DW/DLF/SWR feeds → listening parity now 36/36 units.
- **Book bridges deliberately NOT added for c1x units**: the existing bridges cite physical course
  books whose exact lesson mapping could not be verified from here; inventing one violates the
  no-fabrication rule. Tracked as open item (needs the physical books).
- Full 600–1000-word reading rewrites for the REWRITE-disposition legacy units (`s0-repair`,
  `s4-challenge`, `s4-present`, `s2-register`, `s3-deescalate`, `s3-agree`, `s2-summarise`,
  `s2-mediate`): context frames + listening episodes are re-framed already; the readings themselves
  remain legacy. **Tracked as open item, priority for a follow-up editorial pass.**
- Pseudo-Swabian orthography inside legacy readings (self-disclaimed "nicht regional validiert")
  remains where the dialect is the analytical object of the lesson; the forced framing around it is
  gone. Native-editorial decision still needed → open item.
- Validation: JSON parses; `UnitSessionContentIntegrityTest` (deck/check/readingQuestion integrity,
  listening-parity test updated on purpose, clause-puzzle test updated to new unit list) — all pass,
  gradle exit 0.
- Known remaining refs: `MainActivity.kt:573` keeps an unused `"s2-data"` art-URI entry and lacks one
  for `s2-psy-attention` (UI code = out of WS02 scope; wire in WS08). `DiagnosticController.kt:1238`
  carries a stale "28 units" comment (engine = out of WS02 scope) — cosmetic only.

## WS06 — Reading library
- Status: **COMPLETE (standalone passages)**. Committed 23 Nov 2026.
- Two new standalone passages close the audited domain gaps: `rp_psychology_07` (PSYCHOLOGY_SOCIETY,
  EDITORIAL, 627 w) and `rp_environment_08` (ENVIRONMENT_URBAN, REPORTAGE_ANALYSIS, 734 w).
- Both carry the honest source label (KI-generiert, fiktiv, keine übernommene Veröffentlichung) per
  the authenticity rule; no fabricated publishers/URLs. Each has 6 comprehension tasks incl.
  implicit meaning, author tone, vocabulary-in-context, text structure and cross-text synthesis.
- Standalone library now 8 passages / 7 domains (was 6 / 6, automotive-heavy per audit).
- Word counts synchronized to actual text length; JSON validated; integrity tests pass.

## WS07 — Authentic listening
- Status: **COMPLETE for the 23 Nov mission-label/feed scope; later lesson-media curation is separate.**
- Missions: honest provenance label on every mission ("KI-generierte Übungsaufgabe; Audio läuft
  über den echten Podcast-Feed der Quelle (RSS), kein übernommenes Transkript"); the two fake
  YouTube-search "externalUrl" values replaced with verified publisher landing pages
  (auto-motor-und-sport.de/podcast, rasenfunk.de).
- Feeds: c1_content_sources.json rebuilt on a no-fabrication basis. Live-verified with HTTP 200
  + audio enclosures: tagesschau-in-100-Sekunden (100 enclosures), SWR2 Wissen (1308), DLF Der Tag
  (100). Three feeds that could not be verified live (Rasenfunk, AMS Moove, BR Radiowissen) were
  demoted to curated landing-page entries WITHOUT feed URLs — a guessed feed URL is exactly the
  defect WS07 exists to remove.
- Per-pack documentation rule: no UI consumer exists for the immersion check fields
  (checkQuestionDe / activeReactionPromptDe / sampleSovereignReactionDe) — documented instead of
  built (UI = WS08 scope). Segment replay UI likewise deferred to WS08.
- Playback follow-up (25 Nov): lesson curation later reached 36/36 reviewed entries, but only
  21/36 have a direct audio URL. The direct-audio player now supports seeking, speed changes,
  and bounded replay for curated segments; publisher pages are embedded for approved sources.
  Page-only Whisper access and device playback verification remain open.

## WS09 — Final QA
- Status: **HISTORICAL AUDIT COMPLETE — NOT RELEASE SIGN-OFF**. See `docs/qa/ws09-final-verification.md`: full suite 426/63 failed
  (identical to pre-overhaul baseline — pre-existing, not overhaul-related), assembleDebug PASS
  (28.8 MB APK) after providing the missing debug.keystore, structural content checks all PASS.
- Historical open items at audit time: stale C1ContentExpansionIntegrityTest fixture
  (pre-WS02 "nodes" shape), immersion-check UI, segment-replay UI, 8 legacy reading rewrites,
  c1x book bridges, and real-device pass (§40). Later player/segment changes are recorded
  above; the remaining device and content checks are tracked in the current traceability doc.

## Current open work (26 Nov 2026)
- **WS03 Grammar — PARTIAL:** Relativsatz/Passiv reachability was fixed; distinct
  Adjektivdeklination and Verben-mit-Präpositionen modules are now available and covered by
  the module-rotation test. A full editorial coverage audit of all 16 topics remains open.
- **WS04 Speaking — PARTIAL:** discussion/simulation and reformulation surfaces exist; full mode
  coverage, mediation integration, and physical-device voice QA remain open.
- **WS05 Writing — PARTIAL:** the revision loop is wired; writing-format breadth and journeys
  beyond two rounds remain unverified.
- **WS06 Reading — PARTIAL:** standalone passages exist; authentic licensed publisher texts and
  full comprehension/task coverage remain open.
- **WS07 Listening — PARTIAL:** 11/36 entries still lack verified direct audio, so local Whisper
  cannot process them; page embeds do not close this gap. Optional listen/question/transcript/
  summary/argument/response modes, first-listen main-idea note, shuffled quiz answers, segment
  seek/replay, publisher-page embedding, and chunked local transcription with cancellation are
  implemented. Long ASR work remains dependent on device capacity/storage; end-to-end source
  availability, adaptive feedback, semantic quiz review, and real-device playback checks remain
  open. A five-minute timeout still applies to each individual Whisper chunk; there is no
  fixed per-episode duration cap.
- **WS08 Integration — PARTIAL:** some previously unreachable features are wired; full transfer
  across reading, vocabulary, grammar, speaking and writing is not verified.
- **WS09 QA — NOT RELEASE SIGN-OFF:** the historical test run above is not current validation;
  the 26 Nov focused run is blocked by the `UebenHubScreen.kt` compile errors noted above;
  full E2E and physical-device QA remain pending.
