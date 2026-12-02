# Phase 2: remove redundant Android coroutine runtime dependencies

**Date:** 2 December 2026  
**Scope:** build configuration only

## Change

Removed the direct `kotlinx-coroutines-android` dependency from:

- `:ai-gemini`
- `:data-app`
- `:ui-components`
- `:ui-media`
- `:ui-visual-learning`

All five modules retain `kotlinx-coroutines-core`, which provides the APIs they use, including `Dispatchers.IO`, coroutine scopes, and Flow primitives.

## Reference audit

Repository-wide source searches on the reconciled tree found no references under those five modules to:

- `Dispatchers.Main` or `Dispatchers.Main.immediate`
- `MainCoroutineDispatcher`
- `asCoroutineDispatcher`
- Android `Handler(Looper.getMainLooper())`

The relevant remaining Android-dispatcher use is in `:audio-app`: `GeminiLiveVoiceController` and `StreamingAsrService` dispatch work to `Dispatchers.Main`. Its direct Android coroutine dependency is retained. The app dependency is also retained because instrumentation tests create scopes with `Dispatchers.Main.immediate`.

The audit deliberately did not remove adjacent dependencies from `:ui-components`: `LiveVoiceRoleplayDeck` uses `LocalLifecycleOwner.current` for the permission re-check on resume; multiple components use Activity Result launchers; and `ThemeIcon` has a Preview. Those direct dependencies remain.

The modules retain `kotlinx-coroutines-core`; the change removes only redundant direct Android dispatcher declarations. No Kotlin source, public signature, runtime logic, content, or UI changed.

## Validation

- Checked all five build files: exactly one Android coroutine dependency declaration in each, with core retained.
- Confirmed the direct Android coroutine dependency remains in `:audio-app` and `:app`.
- Repository-wide symbol searches returned no Android-dispatcher API matches in the five edited modules.
- No test source set exists in `:ai-gemini`, `:ui-components`, or `:ui-visual-learning`; `:data-app` and `:ui-media` test sources do not use Android dispatchers according to the same repository-wide search.
- This is source/dependency evidence only. No local Gradle dependency resolution or Kotlin compilation is claimed; CI must verify the edited configurations.
