# Phase 2: declare the notification permission at the audio-library boundary

Date: 2 December 2026

## Finding

The `:audio-app` library calls `NotificationManagerCompat.notify()` from `StreamingAsrService` after checking `POST_NOTIFICATIONS` at runtime on Android 13 and later. Its own manifest did not declare that permission, so the library lint task reported `MissingPermission`. The application manifest already declared the permission, but a library should describe the permission required by its own implementation.

## Change

- Added `android.permission.POST_NOTIFICATIONS` to `audio-app/src/main/AndroidManifest.xml`.
- Kept the runtime permission check and notification behavior unchanged.
- The application manifest already declares the same permission; manifest merging deduplicates the declaration.

## Validation

- Static assertions verify the library manifest now declares the permission exactly once and the app manifest still declares it.
- The previous CI lint failure on `StreamingAsrService.kt:423` identified this missing library-manifest declaration. A fresh lint result on this commit is pending.
- No Kotlin source, public signature, or runtime permission-request flow changed.
