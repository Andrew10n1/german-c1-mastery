# Lane L bug scan, chunk 1 (3 Dec 2026, Berlin, Instinct)

Static scan of all modules (no emulator, no APK). Findings fixed in this chunk:

1. Raw exception text on screens (62 sites, 15 files). `throwable.localizedMessage ?: "..."`
   showed English library text ("Unable to resolve host", SQLite messages) in the German UI.
   New `Throwable?.userFacingGerman(fallback)` in core-model passes only short German app
   lines and otherwise returns the fallback. Diagnostic fields (rawFailure, validityReason,
   failure lists) keep the raw text.
2. Feed fetch ignored cancellation. `HttpURLConnection` blocked for up to 8 s connect plus
   10 s read per feed after the caller was cancelled. This is the likely cause of the
   "MainViewModel jobs did not finish within 10000ms after cancel" unit-test flake
   (run 47038119560: MainViewModelPersistenceFailureTest x2, TouchTargetAuditTest,
   FirstInstallHomeSmokeTest). The in-flight connection is now disconnected on cancel.

Proof level: compiled and tested only through CI, see the run id in the lane report.
