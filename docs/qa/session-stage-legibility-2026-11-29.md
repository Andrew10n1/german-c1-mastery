# Session-stage legibility — G9 decision record (29 Nov 2026)

> **Update 2 Dec 2026 (Berlin), Instinct:** the reduced-motion feature (setting, `LocalReducedMotion`, all code paths and tests) was removed app-wide on the owner's directive. Mentions below are historical. See `docs/changes/2026-12-02-reduced-motion-removal.md`.


## Landing note — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- Landed as part of `373cb4f5` ("Üben one-task-one-focus + G9 record", 29 Nov 2026).
- This document is accurate and honest as written: the 0.16-alpha `SceneStageMotif` correction,
  the pill contrast figures carried from code comments (not re-measured), the `DiscussionMap`
  % demotion still open (`DiscussionMap.kt:297`), and device re-measurement open. No
  correction was needed in this pass.

**Decision (binding for the session surfaces): backdrops are atmosphere, not
competition. If a backdrop reduces the legibility of the sentence or the task
by any amount, the backdrop loses.**

Scope: `ui/screens/VisualSessionBeat.kt` (beat stage + its ambient
backdrops), `ui/screens/ThemedSessionWrapper.kt` (session shell +
`SessionAmbientBackdrop` / `EnergyFlowBackdrop`), and, by reference only,
`ui/ds/SceneStage.kt` (the scene-stage backdrop the beat renders behind its
content — not a W5 file, not edited here).

Base HEAD: `a61460ff` (verified live via `list_commits`, 29 Nov 2026).
All values below were read from the live code at that HEAD — none copied
from the brief without verification. Where the brief's shorthand was
inaccurate, the correction is recorded, not smoothed over.

## The contract, as implemented

1. **Backdrop art is faint.** Every ambient wash in the two W5 files draws
   at **0.12 alpha or less** (see the table). The art is a texture the eye
   can ignore, never a layer the eye must fight.
2. **Content sits on opaque surfaces.** The top bar
   (`VisualBeatTopBar`), the empty card (`VisualBeatEmptyCard`) and the
   session header (`SessionHeader` in `ThemedSessionWrapper.kt`) all render
   on **`imprintStageSurface` at 0.92 alpha** with a border — bare text
   over a backdrop is not permitted on the stage.
3. **Scrims deepen toward the edges, never over the task.** The beat's
   radial scrim runs `Transparent → canvasBg 0.15 → canvasBg 0.35`; the
   wrapper's vertical scrim runs `canvasBg 0.00 → 0.15 → 0.35`; the scene
   stage's scrim runs `canvasBg 0.55 → 0.72 → 0.97` (top to bottom).
   Scrims are legibility devices, not decoration, and they stay.
4. **Bare text over a backdrop gets an opaque pill.** Where a label must
   sit directly on the stage (deck counter, mastery line, phase
   instructions, unchanged-draft warning, eval error), it renders on an
   `elevatedSurface` pill. The contrast figures recorded at those sites
   (4.85:1, 5.53:1, 12.53:1, 6.48:1 / 14.68:1) are worker-A measurements
   carried from the code comments — **not re-measured in this run**
   (no device here); the device lane re-measures them per directive §6.
5. **Geometry is size-relative.** No backdrop may assume a phone-width
   stage. The beat's radial scrim used fixed pixels (`Offset(300f, 180f)`,
   radius `600f`) and therefore did not cover wide/tablet stages — fixed
   29 Nov 2026 (worker W5): the scrim is now drawn in a Canvas draw scope
   with centre `Offset(size.width * 0.5f, size.height * 0.22f)` and radius
   `maxOf(size.width, size.height) * 0.75f`. The wrapper's backdrops were
   already size-relative (all coordinates derive from the canvas `size`).

## Measured values (live code, HEAD `a61460ff`)

### `VisualSessionBeat.kt` — `SessionAmbientBackdrop` and its three live backdrops

| Element | Value in code | Location |
|---|---|---|
| `TrackTelemetryGrid` grid lines | `heroSecondaryAccent` 0.06; horizontal lines 0.04 | `VisualSessionBeat.kt` (~:2607) |
| `EnergyFlowBackdrop` flow lines | `primaryAccent` 0.06, `secondaryAccent` 0.04, `heroSecondaryAccent` 0.05 | `VisualSessionBeat.kt` (~:2644) |
| `PitchZonesBackdrop` pitch lines | `primaryAccent` 0.04, `secondaryAccent` 0.05 | `VisualSessionBeat.kt` (~:2668) |
| Fallback (any other accent) | vertical gradient `canvasBg` 1.0 → 0.95 → 1.0 (opaque ink, no art) | `SessionAmbientBackdrop` else-branch |
| Radial scrim | `Transparent → canvasBg 0.15 → canvasBg 0.35`, centre/radius now size-relative | `SessionAmbientBackdrop` |
| `VisualBeatTopBar` surface | `imprintStageSurface` 0.92, border 0.30 | `VisualBeatTopBar` |
| `VisualBeatEmptyCard` surface | `imprintStageSurface` 0.92, border 0.30 | `VisualBeatEmptyCard` |
| Tinted fills inside beat surfaces (impulse / recall cues) | accent 0.10 with 0.40 rule line | production / transfer beats |

`DynoGraphBackdrop` (0.05 / 0.04) was private to this file with zero call
sites — deleted 29 Nov 2026 (worker W5) as dead code, not a legibility
element.

### `ThemedSessionWrapper.kt` — `SessionAmbientBackdrop` / `EnergyFlowBackdrop`

| Element | Value in code | Location |
|---|---|---|
| `EnergyFlowBackdrop` flow lines | `primaryAccent` 0.06, `secondaryAccent` 0.04, `heroSecondaryAccent` 0.05 | `EnergyFlowBackdrop` |
| `EnergyFlowBackdrop` dots | `primaryAccent` **0.12** (the maximum art alpha in either file) | `EnergyFlowBackdrop` |
| `EnergyFlowBackdrop` regen path | `tertiaryAccent` 0.08 | `EnergyFlowBackdrop` |
| Vertical scrim | `canvasBg` 0.00 → 0.15 → 0.35 | `SessionAmbientBackdrop` |
| `SessionHeader` surface | `imprintStageSurface` 0.92, border 0.50 | `SessionHeader` |

Both backdrops are static by construction (no animation), so they are safe
under reduced motion without gating.

### `ui/ds/SceneStage.kt` — reference only (not a W5 file, not edited)

| Element | Value in code | Location |
|---|---|---|
| Stage scrim | `canvasBg` **0.55 → 0.72 → 0.97** (vertical gradient) | `SceneStageBackdrop` (~:157) |
| Per-scene motif strokes | accent **0.16**, 3px geometric strokes, top-end corner only | `SceneStageMotif` (~:196) |

## Correction to the brief

The brief's shorthand "art ≤ 0.12 alpha" does **not** hold repo-wide: the
`SceneStageMotif` strokes in `SceneStage.kt` draw at **0.16 alpha**. That
is a thin (3px) geometric signature confined to the top-end corner, over
the 0.55+ scrim — not a backdrop wash — but it is above the cap as stated.
It is recorded here as an open item for the file's owner (or the device
lane, which measures G9 on device): either cap the motif at 0.12 or record
why the stroke motif is exempt. It was not changed in this run because
`SceneStage.kt` is outside the W5 file set.

## What "the backdrop loses" means in practice

- A new backdrop element that needs more than 0.12 alpha to be visible is
  not added; the stage gets a stronger scrim or a more opaque surface
  instead.
- Text is never placed bare over art. If a new label must sit on the
  stage, it goes on a 0.92 surface or an opaque pill first, and the
  contrast is measured (device lane) before the screen is called complete.
- The radial scrim and the scene scrim are the only gradients on the
  session stage, and both exist for legibility. No decorative gradient or
  glow is added to the stage (directive §1.6 / §4.2 — the breathing
  "theater glow" and particle drift in `SessionPlayerScreen.kt` were
  deleted in the same run).

## Open items (not W5)

- **DiscussionMap collapsed-% headline** (lane D P5, recorded here for the
  parent): `ui/components/visuallearning/DiscussionMap.kt:297` —
  `"Diskussions-Rückmeldung · ${feedback.scorePercent} %"` rendered as a
  `titleMedium` headline, with the split feedback (concession /
  counter-argument / perspectives / next step) underneath. The % must be
  demoted to a quiet line, as was done for the writing eval in
  `VisualSessionBeat.kt` in this run. `DiscussionMap.kt` is outside the
  W5 file set, so it was not edited here.
- **SceneStageMotif 0.16 alpha** (above) — owner/device-lane decision.
- **Device re-measurement** — the pill contrast figures above are carried
  from code comments; the device lane (SM-S918B / `german-c1-api35`)
  re-measures G9 on device per directive §6 before any session screen is
  called complete. No baseline exists yet (`docs/qa/visual-baselines/`
  holds only `README.md`); none is fabricated here.
