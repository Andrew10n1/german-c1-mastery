# Local dev loop: Robolectric unit tests without Maven Central 429s (8 Dec 2026)

Scope: local/sandbox tooling only. No production code, build files or CI changed.

## Root cause

Maven Central (`repo.maven.apache.org`, `repo1.maven.org`) answers HTTP 429 ("per-IP download
limit for this file") for the two very large Robolectric artifacts a test run needs:

1. `org.robolectric:nativeruntime-dist-compat:1.0.18` (159 MB). A normal Gradle test
   dependency (transitive of `libs.robolectric`, 4.16.1). Fails at dependency resolution,
   even during configuration ("Could not download nativeruntime-dist-compat-1.0.18.jar").
2. `org.robolectric:android-all-instrumented:<sdk>` jars. Downloaded by Robolectric itself
   at test time (`MavenArtifactFetcher`, shows as `classMethod FAILED ... IOException` on every
   Robolectric class). SDKs in use: `@Config(sdk=[35])` (217 uses), `[34]` (23), `[33]` (1),
   plus the default (target 36). Versions:
   `13-robolectric-9030017-i7`, `14-robolectric-10818077-i7`,
   `15-robolectric-13954326-i7`, `16-robolectric-13921718-i7`.

`app/src/test/resources/robolectric.properties` only sets `application=android.app.Application`;
no offline config exists in the repo.

## What was added (all under scripts/)

- `local-dev-prefetch.sh` downloads the five jars (+ pom) with retry/backoff via curl and the
  sandbox CA (`/root/.ccr/ca-bundle.crt`, TLS verification on) from Google's Maven Central mirror
  `maven-central.storage-download.googleapis.com` (the proxy allows it; same bytes) into
  `~/.m2/repository`, and hard-links the android-all jars flat into `~/.m2/robolectric-dist`.
- `local-dev-init.gradle` Gradle init script: puts `~/.m2/repository` first for group
  `org.robolectric` so the 429 on `nativeruntime-dist-compat` never happens.
- `local-test.sh <TestClass>...` runs `:app:testDebugUnitTest --tests *Class` under
  `flock /tmp/gradle.lock`, sets `-Drobolectric.offline=true
  -Drobolectric.dependency.dir=~/.m2/robolectric-dist` through `JAVA_TOOL_OPTIONS` (inherited by the
  forked test JVM) and the UTF-8 locale, then prints per-class and total counts from the JUnit XML
  and `RESULT: PASS|FAIL`.

## Commands

```
scripts/local-dev-prefetch.sh                       # once per machine (idempotent)
scripts/local-test.sh ArticleExercisesSectionTest LesetexteReaderTest AiOutputGuardTest
```

## Proof (run on this branch, local sandbox)

```
com.example.AiOutputGuardTest: tests=6 failures=0 errors=0 skipped=0           (pure JVM)
com.example.ui.screens.ArticleExercisesSectionTest: tests=1 failures=0 errors=0 skipped=0
com.example.ui.screens.LesetexteReaderTest: tests=7 failures=0 errors=0 skipped=0
TOTAL tests=14 failures=0 errors=0 skipped=0
RESULT: PASS
```

Before the fix the same two Robolectric classes failed with `MavenArtifactFetcher` 429 for
`android-all-instrumented-15-robolectric-13954326-i7.jar`. Not run: the full unit suite and
sdk 33/34/36 classes (jars are prefetched, but no class using them was executed).
The wall time of 11m49s for that proof run was dominated by waiting for `/tmp/gradle.lock`
held by other agents plus a cold build; it is not a measure of a warm run.

## Gotchas and what remains flaky

- `org.gradle.configuration-cache=true` is on. The first run of any new task/flag set prints
  "Calculating task graph" and may report
  `hiltAggregateDepsDebugUnitTest ... error writing value of type ArrayList`; that message is only
  a serialization symptom when a dependency download failed (here: the 429). After prefetch it
  stores and reuses the entry. Passing `-I scripts/local-dev-init.gradle` changes the cache key, so
  always use the same flags (the script does).
- Locale: without `LC_ALL=C.UTF-8` plus `-Dsun.jnu.encoding=UTF-8 -Dfile.encoding=UTF-8`
  German file names/strings break (the sandbox default is POSIX). `local-test.sh` sets both.
- Configuration clones whisper.cpp v1.5.4 ("whisper.cpp not found; cloning") on first configure;
  needs github.com reachable and can fail or be slow.
- Always `--no-daemon` and the lock: the repo sets `-Xmx12g`; parallel builds from several
  agents exhaust memory. Expect minutes of waiting when the lock is busy.
- Still flaky: Maven 429 on any other artifact not prefetched (retry after a minute); the mirror
  being unavailable; the first cold build is slow. The `HangWatchdogRule`/40 min task timeout still
  apply.
- `JAVA_TOOL_OPTIONS` also reaches the Gradle daemon JVM; harmless but prints "Picked up ...".
