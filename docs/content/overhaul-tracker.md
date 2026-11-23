# Content overhaul tracker (Workstreams 01–09, start 23 Nov 2026)

Source of truth: `docs/content/content-overhaul-audit.md` (WS01). Rules: document out-of-scope
findings instead of fixing them; no fabricated sources; every change validated and committed.

## WS01 — Audit
- Status: **COMPLETE** (was already on main).

## WS02 — Curriculum rebuild (assets)
- Status: **COMPLETE (core)**. Committed on 23 Nov 2026.
- `s2-data` (Sport · U17-Passquoten, Partizipialattribute) replaced by `s2-psy-attention`
  (Psychologie/Arbeitswissenschaft, wer/was-Relativsätze + Gewissheitsgrade) — full schema parity
  (contexts ×6, content ×18 fields incl. ~700-word reading, deck with pre-shuffled clause puzzle,
  listening episode via verified DW feed). 36 units / 36 decks / 36 episodes / 27 bridges.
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
- Status: **COMPLETE (labels, URLs, feeds)**. Committed 23 Nov 2026.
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

## WS09 — Final QA
- Status: **COMPLETE**. See `docs/qa/ws09-final-verification.md`: full suite 426/63 failed
  (identical to pre-overhaul baseline — pre-existing, not overhaul-related), assembleDebug PASS
  (28.8 MB APK) after providing the missing debug.keystore, structural content checks all PASS.
- Open: stale C1ContentExpansionIntegrityTest fixture (pre-WS02 "nodes" shape), immersion-check
  UI, segment-replay UI, 8 legacy reading rewrites, c1x book bridges, real-device pass (§40).

## WS03 — Grammar rebuild
- Status: PENDING. Note: `d9e20dd` (Windows machine) already added Relativsatz/Passiv visual
  modules — verify against current code before re-fixing.
## WS04 — Speaking · WS05 — Writing · WS06 — Reading · WS07 — Listening · WS08 — Integration · WS09 — Final QA
- Status: PENDING.
