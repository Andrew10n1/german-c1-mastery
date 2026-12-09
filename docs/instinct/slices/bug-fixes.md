# Bug fixes from the 9 Dec 2026 audit (branch claude/bug-fixes)

Role: data and persistence / audio. Source: `docs/instinct/2026-12-09-bug-audit.md` (on `claude/bug-audit`).
Not touched: AppNotIdle section (other owner), BA-07, BA-13. No new UI strings.

## Per finding
| ID | Change | Test |
|---|---|---|
| BA-02 | `app/src/main/AndroidManifest.xml`: `<queries>` for `android.speech.RecognitionService` and `android.intent.action.TTS_SERVICE`. | `AndroidManifestPermissionTest.speechAndTtsEnginesAreVisibleUnderPackageVisibility` |
| BA-01 | `WhisperRecognizer`: new `WhisperInitGate`. `release()` during `initialize()` is remembered; `initialize()` checks after the blocking `nativeInitialize`, calls `nativeRelease()` and returns false without setting the owner token. | `WhisperInitGateTest` (3). The native path itself cannot run in unit tests. |
| BA-03 | `BackupScope.isSensitiveKey`: keys starting `bm_`, `notes_`, `scrollpos_` (the URL-keyed `ReaderPrefs`) are exempt; every other key is still screened. | `SonareBackupFormatTest.readerKeysWithSecretLookingUrlsAreNotDropped` |
| BA-04 | `MainViewModel.deleteAllLearnerData` also deletes `filesDir/own_text_feedback`; `BackupScope.DEVICE_LOCAL_NOT_BACKED_UP` lists `filesDir/own_text_feedback`. | `BackupScopeDriftTest` (existing, passes with the new literal) + `ownTextFeedbackIsListedAsWipedDeviceLocal` |
| BA-05 | `PodcastLocalAsrRepository`: `AudioDownloadCheck` checks magic bytes before `.audio.done` is written; failure calls `discardPartial` and throws. Decoder "unusable audio" errors also call `discardPartial`. Duration comparison with the feed label NOT done. | `AudioDownloadCheckTest` (4) |
| BA-11 | `HybridC1AudioController.togglePodcastStream`: removed the `finally { isLoading = false }`; loading is cleared by the prepared/error listeners, `stop()`, or the catch path. A tap while loading no longer calls `resume()`. | none (MediaPlayer) |
| BA-12 | `abandonAudioFocus()` in the WAV-sequence end and both single-player completion listeners; `resume()` re-requests focus when none is held (replay after completion). | none (MediaPlayer) |
| BA-06 | `PublicLearningSourceFetch`: 416 is now `RangeNotSatisfiable(total)`, parsed from `Content-Range`. If the file size equals the total the file is kept (returns success, caller verifies the checksum). Any other 416 still deletes. If the server sends no `Content-Range` on 416, behaviour is unchanged (delete). | `PublicLearningSourceFetchRangeTest` (2) |

## Test counts (all green)
- `scripts/local-test.sh` (app module): WhisperInitGateTest 3, AudioDownloadCheckTest 4, PublicLearningSourceFetchRangeTest 2, AndroidManifestPermissionTest 2, plus DialogueTtsControllerTest 6, SpeechPipelineE2eTest 6, LocalPodcastAsrContractTest 6 = 29/29.
- data-app: SonareBackupFormatTest 34, BackupScopeDriftTest 3, LocalProfileAndPreviewTest 8 = 45/45.

## UNVERIFIED
- BA-02 on a real Android 11+ phone (needs a device).
- BA-01 end to end (real Whisper model load with an early stop); only the gate logic is tested.
- BA-05 against a real bad download; BA-11 and BA-12 on a device (no unit test for MediaPlayer).
- BA-06 against a real server's 416 / Content-Range.
- Lint baseline and the full CI gate not run locally.
- `own_text_feedback` is deleted by the wipe but not backed up, as before (device-local).
