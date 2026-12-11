---
name: visual-preview
description: See rendered screens of this Android app from a cloud session that has no Android SDK. Use when asked to look at, check, or verify how a screen looks, or after a UI change that needs visual acceptance.
---

# Visual preview loop

Cloud sessions cannot run the app. The `Visual preview` workflow (`444192096`) renders Robolectric shot tests on a runner, downsizes the PNGs, and commits JPGs under `docs/preview/` on the same branch.

1. Pick shot tests that cover the screen (`app/src/test/java/com/example/ui/screens/*ShotTest.kt`). Known useful ones: `HeuteFortschrittPreviewShotTest` (Heute), `StudioBibliothekShotTest` (Studio, Bibliothek), `ExploreTabsShotTest` (Entdecken), `AudioReadingPreviewShotTest` (Hörbuch, Lesetexte, flashcards), `SessionChromeShotTest`, `BeatCardScreenshotTest`, `FoundationPreviewShotTest`.
2. Edit `scripts/visual_preview_run.json`: add the fully qualified class names to `tests` and increment `run`. Commit and push. The workflow triggers on pushes to `claude/**` and `feat/**` that touch that file.
3. Wait for the run to finish (about 5-7 min), then `git pull --rebase --autostash origin <branch>`. The workflow stashes tracked build files itself.
4. Open the JPGs in `docs/preview/` with the Read tool and judge them against `docs/quality/VISUAL_ACCEPTANCE.md`.
5. Report status in the repo's vocabulary: Visual verified, Implemented but not visually verified, Visual issues found, or Blocked. Shot tests render with animations frozen, so motion cannot be judged this way; say so.
