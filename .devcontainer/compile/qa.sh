#!/usr/bin/env bash
# Screenshot QA inside the Codespace (30 Nov 2026, Instinct): runs the
# BEAT_SCREENSHOTS-gated Robolectric shot suites (no emulator needed).
# PNGs land in app/build/screenshots/ and are pulled PRIVATELY via
# `gh codespace cp` (scp over SSH) - never uploaded to any externally
# accessible notification service. ntfy carries text status lines only.
# Prerequisite: build.sh has already installed the SDK in this codespace.
set -u
TOPIC=sonare-ci-955e0c374a1ad6e6
SHA=$(git rev-parse --short HEAD)
post() { curl -s -d "$1" "https://ntfy.sh/$TOPIC" >/dev/null || true; }
export ANDROID_HOME=$HOME/android-sdk ANDROID_SDK_ROOT=$HOME/android-sdk
post "CS QA START $SHA"
BEAT_SCREENSHOTS=1 ./gradlew testDebugUnitTest --no-daemon \
  --tests 'com.example.ui.screens.*ShotTest' \
  -Dorg.gradle.workers.max=2 \
  -Dorg.gradle.jvmargs="-Xmx8g -XX:MaxMetaspaceSize=1g" \
  -Pkotlin.compiler.execution.strategy=in-process -Pkotlin.incremental=false >/tmp/qa.log 2>&1
RC=$?
COUNT=$(ls app/build/screenshots/*.png 2>/dev/null | wc -l)
if [ $RC -eq 0 ]; then post "CS QA TESTS OK $SHA ($COUNT png)"; else post "CS QA TESTS FAILED $SHA $(grep -E 'FAILED' /tmp/qa.log | head -10 | head -c 1500)"; fi
post "CS QA DONE $SHA $COUNT png in app/build/screenshots (pull via gh codespace cp)"
