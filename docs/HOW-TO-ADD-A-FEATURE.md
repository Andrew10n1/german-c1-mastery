# How to add a feature to Sonare

19 December 2026 (Instinct). Use the single [landing procedure](quality/MAIN-LANDING.md).

A short path from idea to main without breaking the learner’s daily app. The current rules are in
[AGENTS.md](../AGENTS.md) and the [agent standard](quality/AGENT-STANDARD.md); this page puts them in working order.

## 1. Before you write code

- Read the current [root rules](../AGENTS.md), applicable product requirements and existing implementation. Preserve the free, private distribution, source/AI review and current dark design requirements.
- Name the visible outcome and the important failure/return cases. Check live main and concurrent ownership. Use an isolated candidate when needed; use no routine pull requests or unapproved remote refs.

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

## 3. Use feature flags when there is a rollout or approval boundary

A risky, experimental or approval-bound path can land default **off**. Do not flag ordinary fixes just for ceremony. The mechanism is `app/src/main/java/com/example/FeatureFlags.kt`.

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
   (see `SchnellHoerenRoute.kt`) and call it from the NavHost in one line. Keep route ownership explicit so independent work does not have to edit the same wiring unnecessarily.
3. In tests, use `FeatureFlags.override(Feature.MY_FEATURE, true)` and `FeatureFlags.resetOverrides()` in
   teardown. Test both states: off shows nothing, on works.
4. To try it on the phone: Profil, scroll to "Diagnose", tap the heading **seven times**. The section
   "Versteckte Funktionen" appears with one An/Aus switch per feature. The choice stays on that device only.
5. To enable an approved feature by default: a later, reviewed change sets `defaultOn = true` and goes through the gate. This is not permission to distribute an APK.
   Retire the flag only after explicit rollout/stability review and preserve device settings and deliberate exclusions.

Worked example: the exams. `ExamFeature.enabled` is now an alias for `Feature.EXAMS` (default off since
7 Dec), so the Studio "Prüfung" tile and Fortschritt "Prüfungstraining" can be switched on from the hidden
section without a new build.

Keep flags for features, not for settings the learner chooses (those belong in the normal Profil settings
with their own prefs file, see `SessionLengthPrefs.kt`).

## 4. Tests

- Robolectric unit tests under `app/src/test/...` with `@RunWith(SonareRobolectricTestRunner::class)`.
  Test what the learner sees and what is stored, not private functions. See `docs/quality/TESTING_STRATEGY.md`.
- Use relevant visual evidence, including real emulator interaction for motion, accessibility and material route checks. Host screenshots can be useful, but a frozen render is not motion or navigation proof.
- Update `tools/emulator/rc_walk.py` or related selectors only if the changed behavior, rendered label or state is part of the actual walk. Never weaken, skip or delete a test to force green, or add lint baseline entries.

## 5. Merge

Follow the [exact landing procedure](quality/MAIN-LANDING.md). One authorized coordinator serializes the verified rollback and fast-forward; no routine extra approval or PR ritual. Record the actual CI and required RC result on the candidate SHA.

## 6. If something goes wrong after a merge

- A flagged feature misbehaves: switch it off on the device (hidden section) or set `defaultOn = false`.
- Main itself is broken: create a reviewed `git revert` candidate from current main and send it through the gate. The `rollback-pre-<name>` branch shows the exact pre-merge state and
  is where an APK can be rebuilt from in an emergency. Do not reset or force-push main.

## 7. Done means

Show the implemented behavior, actual relevant visual/device evidence and exact run IDs with the SHA. State what's still unverified. A suitable cloud emulator counts for the interactions it actually proved; a hardware-only claim still needs hardware evidence.
