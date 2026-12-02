# Premium profile controls: rotary goal knob + interest image cards

> **Update 2 Dec 2026 (Berlin), Instinct:** the reduced-motion feature (setting, `LocalReducedMotion`, all code paths and tests) was removed app-wide on the owner's directive. Mentions below are historical. See `docs/changes/2026-12-02-reduced-motion-removal.md`.

What: applies the two interaction upgrades discussed for the profile
screen, in the existing Annotated Reader design language (obsidian
surface, lime accent, existing token system — no new tokens).

## Daily goal: `DsGoalKnob` (`ui/components/DsGoalKnob.kt`, new)

Replaces the horizontal pill row under "Deine Zeit". A 176 dp knurled
dark knob: 270° track arc, one tick per option (10–45 min), accent arc up
to the selection, minutes in the centre. Interaction:

- drag vertically (or horizontally) — about 28 dp per step, haptic tick
  per step; drag ends are decoupled from selection so a fast fling
  cannot overshoot
- tap anywhere on the arc to jump to the nearest option
- 44 dp −/+ step buttons flank the knob for pointer/keyboard users
- screen reader: `stateDescription` ("Tagesziel 30 Minuten") plus custom
  increase/decrease actions; the centre readout is
  `clearAndSetSemantics`-excluded so it is not read twice
- The arc animates to the selected goal using its standard 220 ms transition.

The app-level reduced-motion setting and animation branches were removed on 26 Nov 2026;
the knob now always uses its standard transition.

## Interests: `DsTopicInterestCard` (`ui/components/DsTopicInterestCard.kt`, new)

Replaces the pill row under "Deine Interessen" with a horizontally
scrollable gallery of 132 dp image cards (real photos from the existing
Pixabay source set: `topic_technologie/gesellschaft/sport.jpg` new,
`img_reader_hero_*` reused for the rest). Selected cards show an accent
border and check chip; label sits on a gradient scrim for contrast.
Card semantics: checkbox role with "Thema auswählen/abwählen" labels.
A "Ausgewählt: n von 7 Themen" line under the row gives feedback without
opening anything. `toggleContentInterest` and the session tie-breaker
wiring are unchanged.

## Checks

- `./gradlew :app:compileDebugKotlin` — BUILD SUCCESSFUL
- `./gradlew :app:testDebugUnitTest` — BUILD SUCCESSFUL, summary
  tests=609 failures=0 errors=0 skipped=46
- Not visually verified (no emulator in this environment); layout uses
  only existing tokens plus the new components.
