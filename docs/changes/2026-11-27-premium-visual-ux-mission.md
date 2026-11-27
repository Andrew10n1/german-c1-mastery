# 2026-11-27 — Premium visual & UX mission (batches 1–5)

Implementation pass against the ten-item "requested change list" in
[product-visual-ux-audit](../qa/audits/product-visual-ux-audit.md) and the wider visual/UX brief.
Work was committed and pushed to `main` in two batches; the audit file now carries a per-item
status block rather than a fresh claim of completeness.

## What was asked

The brief asked for the app to stop reading as a typographic document and start reading as a
premium, visual-first product: photography as structure, one primary action per surface, a real
state system, honest a11y, no clipped text, and rendered evidence at 320/390/840 dp.

## Batch 1 — `a60263c`

- **Heute cover CTA.** `TodayPathHero` (`ui/screens/TodayJourney.kt`) gained an in-cover start
  action (`HeroStartAction`, `testTag "start_session_btn"`), so the session starts from the
  photograph instead of a button below the fold. The existing button stays as the secondary
  path below the timeline.
- **Üben opener.** The first block is now "HEUTE IM REVIEW": icon cover, collocation count, the
  first expression always visible, and the full reference list plus transfer prompt behind
  "Alle Wendungen & Transferaufgabe" (`testTag "uben_collocation_toggle"`). The
  "Spontan sprechen" card gained a 132 dp `DomainHeroBand` photo.
- **Touch targets and a11y.** New `DsIconAction` (48 dp minimum) for icon-only controls;
  `DsIconChip` gained `contentDescription`; Explore back/save moved to it.
- **Reduced motion.** Stage glow and anchor morphs honour `LocalReducedMotion`.

## Batch 2–5 — `3f8ba4b`

- **Entdecken.** Hero-less sources get a designed `TypographicCover` (`ExploreScreen.kt:774`)
  instead of an icon block; hero images carry descriptions; "Original öffnen (extern)" spacing
  fixed.
- **Fortschritt.** No clipped chips: the tier moves to a caption line and values render uncut.
- **Coach Lernprofil.** Designed empty state (`DsStateView`) instead of a paragraph.
- **Session.** "Überspringen" replaces "Skip"; designed empty/retry state on the player; theatre
  glow honours reduced motion.
- **Video.** `PublisherMediaPage` gained a provider header, an "Im Browser öffnen" action, a
  rights caption and an accessibility description. It is still a WebView — no native scrub,
  transcript or theatre surface.
- **Tests.** The Lernprofil empty-state assertions follow the new copy.

## Follow-up fixes — `291f323`

- `MainViewModel.restorableSessionSkippedBeatIds()` mirrors the completed-beat pass-through via
  `SessionResumePlanner.plan(...).skippedBeatIds`, fixing a resume path that the concurrent
  session work had left uncompilable.
- Heute hero is 264 dp when the cover CTA is present; at 320 dp the path node stays in the first
  viewport (292 dp pushed it out and failed `RealContentNarrowShotTest`).
- `SessionInterruptionTest.completedIdsTakePrecedenceOverRestoredSkippedIds` now expects no
  active beat and a completed stint. The earlier expectation (`beat-2` active) contradicted
  `SessionController`, where restored skipped ids stay skipped and `skipBeat()` only adds the
  current id. This is a test correction, not a behaviour change.

## Evidence

- Render passes `RealContentShotTest`, `RealContentNarrowShotTest`, `RealContentWideShotTest`
  (320/390/840 dp) generate PNGs under `app/build/screenshots/`; the Heute cover with CTA was
  inspected at all three widths.
- Suite result for the tree at this head is recorded in [docs/README](../README.md) and in the
  audit status block.

## Still open

Native audio/video programme, unified credit component, second hero set, computed contrast
check, Coach/Heute/Fortschritt/Üben skeletons, remaining icon-only controls outside Explore, and
the whole on-device pass (no emulator or phone in this workspace).
