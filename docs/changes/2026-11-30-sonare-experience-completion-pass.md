# Sonare experience completion pass (30 Nov 2026)

## Scope

A focused implementation pass against the owner's product UI/UX overhaul brief. Work was made directly on `main`, preserving the existing learning engine, Room-backed library, placement controller, Google Play Billing manager, navigation routes and session state.

## Implemented

- **Brand foundation:** the dark palette now uses Obsidian `#111214`, Graphite `#252528`, Editorial Paper `#EEE9DF` for reading, and Antique Gold `#D2A452`. The Zinnober accent was recalibrated for contrast on Graphite. The default launcher mark and its accent variants now use an original two-stroke Sonare sound mark rather than the inherited section-sign glyph. The Heute hero carries the lowercase Sonare wordmark.
- **Primary actions:** the shared primary button no longer uses a decorative gradient, shimmer or colored shadow. It uses a solid signal color and retains tactile press feedback.
- **Studio:** removed the fabricated static waveform from the listening room. Studio photo overlays and text now consume the shared stage palette.
- **Placement:** rebuilt the presentation as a Sonare editorial assessment, preserving the existing six-pillar PlacementEngine submission and restorable answer state. The screen continues to state that the short placement only covers grammar and does not assess productive skills.
- **Exam simulation:** redesigned the exam introduction as an editorial paper brief, with the actual sections, task counts, section budgets and total duration. The timed runner, answer persistence, writing feedback and report pipeline remain unchanged.
- **Premium:** redesigned the offer surface around the actual entitlement in the current navigation: the full Goethe-C1 exam simulation. Product titles and prices still come from Google Play; purchase, pending, restore and unlocked state remain owned by `PremiumBillingManager`.
- **First run:** added a one-screen, skippable Sonare introduction. It has no questionnaire or goal/level setup, writes only a local first-run preference, and leaves learner data and the curriculum unchanged. A reminder deep link bypasses the introduction. Added a Robolectric Compose interaction test for the welcome action.
- **Documentation:** README navigation and status language now reflect the four-destination shell and the current verification limitation.

## Key files

- `app/src/main/java/com/example/ui/theme/Color.kt`
- `app/src/main/java/com/example/ui/theme/AccentStyle.kt`
- `app/src/main/java/com/example/ui/ds/DesignSystem.kt`
- `app/src/main/java/com/example/MainActivity.kt`
- `app/src/main/java/com/example/ui/screens/HeuteCover.kt`
- `app/src/main/java/com/example/ui/screens/StudioScreen.kt`
- `app/src/main/java/com/example/ui/screens/PlacementScreen.kt`
- `app/src/main/java/com/example/ui/screens/ExamSimulationScreen.kt`
- `app/src/main/java/com/example/ui/screens/SonareWelcomeScreen.kt`
- `app/src/main/java/com/example/billing/PaywallScreen.kt`
- `app/src/test/java/com/example/ui/screens/SonareWelcomeScreenTest.kt`
- `app/src/main/res/drawable/ic_launcher_mark_section*.xml`

## Verification

- Source files and navigation wiring were reviewed through the current `main` branch after the edits.
- The GitHub Actions Android workflow was triggered by pushes. Its self-hosted runner failed in the **Use Android Studio SDK and Java 17** setup step. Gradle setup, Kotlin compilation, unit tests and Android test compilation were skipped. This is not a passing build and does not establish whether the new Kotlin code compiles.
- No current emulator or physical-device screenshot pass was completed. The visual approval gate remains open.
- No claim is made that every remaining screen has passed the final product-quality gate. The new placement, exam introduction, Premium and onboarding presentations are implemented in source but remain subject to a successful Android build and rendered review.

## Remaining verification work

1. Restore the self-hosted runner's Android Studio SDK / Java 17 setup.
2. Run `:app:testDebugUnitTest`, Android test compilation and `:app:assembleDebug` on the resulting HEAD.
3. Install on an emulator and a physical device; capture Heute, Entdecken, Studio, Bibliothek, placement, exam, paywall, Coach, Profile, reader, audio and video states at realistic dimensions.
4. Review font scaling, TalkBack order, touch targets, small-device overflow, loading/error/empty states, media fallback and offline behavior.
5. Update the visual audit only from actual screenshots and test results, not from source inspection alone.
