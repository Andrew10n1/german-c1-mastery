# Phase 2: correct the shared word-tap component boundary

Date: 2 December 2026

## Finding

Android CI run [#1422](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/46799326355) for cleanup commit `8722eaac` failed in both `:ui-media:compileDebugKotlin` and `:ui-media:compileReleaseKotlin`. The compiler reported unresolved `TappableGermanText` at three podcast-player call sites and two video-player call sites.

The previous Slice F audit incorrectly concluded that `:ui-media` had no source dependency on `:ui-visual-learning`. The component was referenced without an import because both files declare package `com.example.ui.components`; the audit had checked feature-package imports but missed the same-package symbol dependency.

## Architectural correction

`TappableGermanText` is used by:
- `:ui-media` podcast and video transcript cues;
- `:ui-visual-learning` reading/lesson surfaces;
- `:app` Explore, Article Reader, and media-beat surfaces.

It is therefore a cross-feature shared reading interaction and belongs in `:ui-components`, which all three consumers already depend on.

Moved only `TappableGermanText` and its private gesture-resolution helpers into `ui-components/src/main/java/com/example/ui/components/TappableGermanText.kt`.

The move preserves:
- package name `com.example.ui.components`;
- public function name, parameters, defaults, and callback contract;
- token resolution, UTF-16 offsets, tap/long-press behavior, nested-scroll handling, and highlighting implementation.

The remainder of `WordTapComponents.kt` stays in `:ui-visual-learning`. In particular, `rememberCollocationsFor` depends on `collocationCardsFor` from that module, so moving the entire file would create a reverse feature dependency and is intentionally avoided.

The existing `:ui-media -> :ui-visual-learning` edge remains removed. Both feature modules already expose `:ui-components`; the app also declares `:ui-components` directly. No feature-to-feature dependency is restored.

## Documentation

- Updated `docs/architecture/app-architecture.md` to distinguish shared reading interaction ownership from lesson-specific interaction components.
- Indexed this correction in `docs/README.md`.

## Regression coverage and validation

The existing `app/src/test/java/com/example/ui/components/WordTapGestureTest.kt` covers:
- tap inside nested scroll containers invokes the word callback;
- flat-layout tap continues to work;
- a drag past touch slop does not invoke a word tap.

Those tests remain unchanged and continue to target the same fully qualified component name. `WordTapComponentsTest` remains with the visual-learning-specific provenance helper.

Source checks for this commit verify that the moved implementation is byte-for-byte identical, the old module no longer declares it, all existing call sites remain, and both feature modules retain their shared-module dependency. Kotlin tests and Gradle compilation were not run in this GitHub-API-only environment. A fresh Android CI run is required to verify the compile fix.

## Scope

No visual redesign, learner-facing curriculum/content, database schema/migration, public Kotlin signature, or learning-engine behavior was changed. The previous unused-edge removal remains valid after relocating the missed shared component; the earlier source-audit claim is superseded by this correction.
