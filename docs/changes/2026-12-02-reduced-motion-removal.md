# Remove the reduced-motion feature app-wide

Date: 2 December 2026 (Instinct, on Andrew's directive)

## What changed

The reduced-motion feature is removed from the whole app: the setting, the
`LocalReducedMotion` composition local, every code path and branch that read
it, and the tests that existed only to cover it.

- **Design system**: `Motion.kt` no longer ships `rememberReducedMotion`,
  `readReducedMotion`, `LocalReducedMotion`, or `reducedDuration`; `Theme.kt`
  drops the `animateThemeColor` reduced-motion parameter and always provides
  the full motion spec (`DRAMATIC_MS`).
- **Feature screens**: every `LocalReducedMotion.current` read is replaced
  with the full-motion behaviour. Single-branch `if (reducedMotion)` blocks
  were deleted; balanced `if/else` pairs were collapsed to the full-motion
  branch (session cover, immersive effects, focus immersion and celebration,
  podcast transcript player, video learning player, roadmap path).
- **Tests**: tests that only exercised the reduced-motion feature were
  removed with it (mascot typing x2, grammar-diagrams reduced-motion, startup
  skeleton reduced-motion, focus celebration reduced-motion, visual
  responsive reduced-motion collapse). Composition-local providers that only
  overrode `LocalReducedMotion` were stripped from reusable-lesson-roles,
  podcast-player-card scroll, and profile-archive-reveal tests.

## Rationale

Andrew's directive, 2 December 2026, 07:58: remove the whole reduce-motion
feature, setting and tests first; keep animations on the normal full-motion
path.

## Consequence for render tests

With reduced motion gone, every screen behind `AmbientVibeBackdrop` runs an
unconditional infinite transition, so auto-advance-clock render tests never
reach idle. Render tests freeze the frame clock in `@Before` and advance it
manually (1000 ms after `setContent`, 200-300 ms after clicks and text
input).
