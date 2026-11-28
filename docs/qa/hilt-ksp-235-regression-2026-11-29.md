# Hilt Application crash after KSP 2.3.6 bump (28–29 Nov 2026)

**Symptom (device pass):** app crashes on startup with
`ClassNotFoundException: com.example.GermanC1App`, suppressed
`NoClassDefFoundError: com.example.Hilt_GermanC1App`.

**Root cause:** commit `61836e2` bumped KSP `2.3.5 → 2.3.6`. With KSP 2.3.6 the
Hilt-generated `Hilt_GermanC1App.java` exists under
`build/generated/hilt/component_sources/debug` but is not compiled into the APK:
`apkanalyzer dex packages` shows `C r` (reference) only, no `C d` (definition).
`Hilt_MainActivity` (KSP-generated) is fine — only the Application base class,
produced by the Hilt Gradle plugin path, is affected.

**Fix:** restore `googleDevtoolsKsp = "2.3.5"` in `gradle/libs.versions.toml`.
Verified by clean `:app:assembleDebug` + `apkanalyzer dex packages`:
`C d 6 6 377 com.example.Hilt_GermanC1App`.

**Evidence:** `docs/qa/device-pass-evidence/device-pass-20261128T224607Z.json`
records the failing device run. The previous run
(`device-pass-20261128T224257Z.json`) failed earlier on an androidTest import.

Do not re-bump KSP to 2.3.6 until the Hilt/AGP/KSP compatibility is verified by a
device launch, not just by compilation.
