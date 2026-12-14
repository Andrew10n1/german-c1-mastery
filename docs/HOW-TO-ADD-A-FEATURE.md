# How to add a feature to Sonare (12 Dec 2026)

A short path from idea to main without breaking the app Andrés uses every day. The binding rules stay in
`AGENTS.md`, `docs/quality/AGENT-STANDARD.md` and `CLAUDE.md`; this page puts them in working order.

## 1. Before you write code

- Check the owner rules in `CLAUDE.md`: free only, no unlabelled AI-written learner content
  ("modellgeschätzt" label when model-drafted), private distribution, violet-only art direction.
- Search for an existing implementation first (`grep -rn`). Sonare is large; most "new" features have a half
  of themselves somewhere already.
- Write two or three acceptance criteria you can observe on a screen or in a test.
- Make a branch from current `origin/main`. One feature per branch. Do not stack branches on unmerged work.

## 2. Where code goes

Dependencies point one way: `app` → `ui-*` → `audio-app` → `domain-*` / `data-app` → `data-local` /
`data-resource-api` / `ai-api` → `core-model`. Never add an edge the other way.

| Kind of change | Module |
|---|---|
| Plain data types shared everywhere | `core-model` |
| Room entities, DAOs, migrations | `data-local` (never edit an old migration; add a new one) |
| Repositories, feeds, readers' data | `data-app`, `data-resource-api` |
| Learning logic: planner, FSRS, learner model, scoring | `domain-engine`, `domain-vocabulary` (high-risk: trace evidence → model → plan first) |
| Gemini calls (free tier only) | `ai-api` (interface), `ai-gemini` (implementation) |
| Recording, playback, Whisper | `audio-app` |
| Reusable composables | `ui-components`; media players `ui-media`; visual teaching `ui-visual-learning` |
| Screens, navigation (`NavigationRoutes.kt`, `MainActivity.kt`), `MainViewModel*` | `app` |

Compose notes: query `clickable` children with `useUnmergedTree = true`; keep code API-24 safe (no
`java.time` without the existing desugaring patterns).

## 3. Ship it switched off: feature flags

New user-visible features land behind a switch, default **off**, so main stays safe while the feature
matures. The mechanism is `app/src/main/java/com/example/FeatureFlags.kt`.

1. Add an entry to `enum class Feature`:
   ```kotlin
   MY_FEATURE(
       key = "my_feature",            // stored on the device; never rename or reuse
       title = "Mein Feature",        // shown in the hidden settings section
       description = "Was es tut, in einem Satz.",
       defaultOn = false
   ),
   ```
2. Gate every entry point (tile, row, button) on `FeatureFlags.isEnabled(Feature.MY_FEATURE)`. Reading it in
   a composable is enough; a changed switch shows the next time that screen opens.
   If the feature has its own route, also guard the route in `MainActivity` the way the exam routes are
   guarded, so a stray `navigate()` cannot reach it.
   Put the route in its own file as `fun NavGraphBuilder.<feature>Route(...)` with plain lambdas for what it needs
   (see `SchnellHoerenRoute.kt`) and call it from the NavHost in one line. `MainActivity.kt` is 2,100 lines and every
   branch edits it, so keeping new routes out of it avoids merge conflicts.
3. In tests, use `FeatureFlags.override(Feature.MY_FEATURE, true)` and `FeatureFlags.resetOverrides()` in
   teardown. Test both states: off shows nothing, on works.
4. To try it on the phone: Profil, scroll to "Diagnose", tap the heading **seven times**. The section
   "Versteckte Funktionen" appears with one An/Aus switch per feature. The choice stays on that device only.
5. To release it to everyone: a later, reviewed change sets `defaultOn = true` (and goes through the gate).
   Once it has been on for a while, delete the flag and its checks in their own small change.

Worked example: the exams. `ExamFeature.enabled` is now an alias for `Feature.EXAMS` (default off since
7 Dec), so the Studio "Prüfung" tile and Fortschritt "Prüfungstraining" can be switched on from the hidden
section without a new build.

Keep flags for features, not for settings the learner chooses (those belong in the normal Profil settings
with their own prefs file, see `SessionLengthPrefs.kt`).

## 4. Tests

- Robolectric unit tests under `app/src/test/...` with `@RunWith(SonareRobolectricTestRunner::class)`.
  Test what the learner sees and what is stored, not private functions. See `docs/quality/TESTING_STRATEGY.md`.
- Screenshot ("shot") tests for new screens; look at them with the `visual-preview` skill (cloud sessions
  have no Android SDK, so you compile and test through CI).
- Changing a visible string, tag, dock label, Studio tile or the "Weiter" button? Update
  `tools/emulator/rc_walk.py` in the same change, or RC smoke goes red. A feature that is off by default does
  not change what the smoke walk sees.
- Never weaken, skip or delete a test to get green. Never add entries to a lint baseline file.

## 5. The merge gate (every merge to main)

Skills `ci-dispatch` and `sonare-merge-gate` hold the exact commands.

1. Pin the tip sha of your branch. Any new commit restarts the gate.
2. Full Android CI on that sha with `full=true` (4 unit shards, lint, APK size/dex, R8). Known flaky reds
   (Maven/Robolectric 429, config-cache 21 s, runner cancel, NDK EOF) clear with rerun-failed-jobs.
3. RC smoke (emulator walk, about 35 min) green on the same sha.
4. Rollback point: push current main to a branch `rollback-pre-<name>` (tag pushes are refused from cloud
   sessions). Never delete rollback branches or tags.
5. Fast-forward main to your tip, one merge at a time. `git merge-base --is-ancestor origin/main <tip>` must
   hold; if main moved, merge main into your branch and run the gate again. Never force-push main.

When several sessions work at once, one coordinator hands out merge slots; ask before you push to main.

## 6. If something goes wrong after a merge

- A flagged feature misbehaves: switch it off on the device (hidden section) or set `defaultOn = false`.
- Main itself is broken: fast-forward is not possible backwards, so revert the merge with `git revert` on a
  branch and send that through the gate. The `rollback-pre-<name>` branch shows the exact pre-merge state and
  is where an APK can be rebuilt from in an emergency. Do not reset or force-push main.

## 7. Done means

Emulator-verified on the exact commit (RC smoke), screens looked at, honest labels, and a short note: what
changed, which runs prove it (ids and sha), what is still unverified (for example "needs a real-phone check").
