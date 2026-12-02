# Session chrome: visible exit + reduced-motion skeleton

> **Update 2 Dec 2026 (Berlin), Instinct:** the reduced-motion feature (setting, `LocalReducedMotion`, all code paths and tests) was removed app-wide on the owner's directive. Mentions below are historical. See `docs/changes/2026-12-02-reduced-motion-removal.md`.

Date: 27 Nov 2026

## Why

Two gaps from `docs/qa/audits/product-visual-ux-audit.md` (rows 4 and 8):

- The session is fully immersive and the only way out was the system back gesture.
  A screen-reader user had no named control, and a user who does not know the gesture
  was stuck inside the session.
- The app's first frame (`AppStartupSkeleton`) pulsed forever regardless of the
  reduced-motion setting.

The header also packed the eyebrow, phase title, `nn / 07` counter, profile pill and
live indicator into a single row, which crowded at 320 dp.

## What changed

- `ThemedSessionWrapper` takes an optional `onExit`. When provided, a "Sitzung
  verlassen" `DsIconAction` (chevron, 48 dp target) sits at the end of the eyebrow row;
  the phase title gets its own row with ellipsis overflow. The counter, pill and live
  indicator stay together on the title row.
- `SessionPlayerScreen` passes `onExit`: stops narration audio and the ambience bed,
  then calls `onExitToHome()` — the same path the back gesture already took.
- `AppStartupSkeleton` holds a static 0.7 alpha when `LocalReducedMotion` is on.

No session logic, persistence, domain code or CI changed.

## Tests

- `SessionExitControlTest` / `SessionExitControlNarrowTest` / `SessionExitControlWideTest` /
  `SessionExitControlDesktopTest` — render the real `SessionPlayerScreen` and assert the
  exit control is named, has a >= 44 dp touch target, fires exactly once, and that
  eyebrow + counter + exit all render at 390 dp, 320 dp, 1024 dp and 1280 dp (the wide
  two-column layouts). Standalone (not `RealContentBase`) because that base skips every
  test unless `BEAT_SCREENSHOTS` is set.
- `StartupSkeletonMotionTest` — draws two frames 450 ms apart; identical under
  reduced motion, different when motion is allowed.
- `SessionChromeShotTest` / `SessionChromeWideShotTest` — render proof,
  `build/screenshots/session_chrome_exit_390.png` and `..._1024.png` (gated behind
  `BEAT_SCREENSHOTS=1` like the other shot tests).
