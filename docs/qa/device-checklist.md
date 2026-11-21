# Device QA checklist

**Status: PENDING-DEVICE.** No physical-device or emulator results are claimed by this checklist.

Run on at least one current Android phone and one smaller-screen device. Record the device model, Android version, app build, date, and pass/fail notes for every row.

| Screen / flow | Checks to perform | Result |
|---|---|---|
| Onboarding | Complete onboarding; verify selected theme, context, and daily goal persist after relaunch. | PENDING-DEVICE |
| Learn / Hub | Start a session at each offered duration; verify the primary action starts a non-empty controller-selected session and rationale is readable. | PENDING-DEVICE |
| Session | Complete a scored quiz and a production task; verify only validated scores update evidence and completion alone does not. | PENDING-DEVICE |
| Explore | Refresh on Wi-Fi and offline; verify live-feed loading, empty/error states, source title/attribution, and that source links open the intended publisher. | PENDING-DEVICE |
| Speak | Grant and deny microphone permission; test live voice start/stop, interruption, reconnect, timing, and graceful offline/error handling. | PENDING-DEVICE |
| Learning Outcomes | Verify only observed skills appear, hypotheses are labeled, baselines compare like-for-like tasks, and no score is described as certification. | PENDING-DEVICE |
| Profile | Change settings and optional learner context; verify persistence and visible disclosure that context is sent with AI evaluations. | PENDING-DEVICE |
| Offline assessments | Submit a response while AI evaluation is unavailable; verify the response is queued, does not update mastery, then retries and disappears only after a valid scored result is saved. | PENDING-DEVICE |
| Delete learner data | Confirm deletion; verify progress, queued responses, recordings, caches, profile, and interests are removed after app relaunch. | PENDING-DEVICE |
| Accessibility | Test TalkBack labels/order, font scaling to 200%, contrast, touch targets, and reduced-motion behavior across screens. | PENDING-DEVICE |
| Backup / restore | Verify the configured backup behavior on supported Android versions. `android:allowBackup` is still `true`; product owner decision is pending. | PENDING-HUMAN / PENDING-DEVICE |

## Run record

Do not mark a row complete without recording the device/build and observed outcome here or in the release QA record.
