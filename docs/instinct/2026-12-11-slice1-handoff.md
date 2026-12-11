# Premium redesign: slice 1 handoff (11 Dec 2026)

Read first: `docs/instinct/2026-12-11-premium-redesign-handoff.md`.

## Branch
- `claude/premium-redesign-slice1`, tip is the commit that adds this note (after `29462da99`).
- Not merged to `main`. Merge gate not run.

## What slice 1 changed
- `app/src/main/java/com/example/ui/screens/SessionShell.kt`: the live step in the session rail gets a soft ember halo (`sonareGlow`, `DaylightColors.Ember`).
- `scripts/visual_preview_run.json`: run 18.

## Visual status
- Preview run 18 finished and committed `docs/preview/session_chrome_exit_390.jpg`.
- That render is the session **cover** only. `SessionChromeShotTest` does not capture the in-activity rail, so the halo is **not visually verified**.
- Status: Implemented, not visually verified.
- To verify: add a shot test that renders an active beat with the session header on (`showHeader = true`, not the cover), then run the visual preview.

## Not done
- Practice rooms (Lesen, Hören, Sprechen, Schreiben): no changes yet.
- No compile check (cloud session, no Android SDK). CI compile on the branch is the first real check.
- Merge gate (`sonare-merge-gate`): not run.

## Next steps
1. Dispatch compile check (workflow `436170213`) on the branch tip; confirm it's green.
2. Add the in-activity shot test and re-run the visual preview.
3. Judge renders against `docs/quality/VISUAL_ACCEPTANCE.md`.
4. Start slice 1 practice rooms work only after 1-3.
