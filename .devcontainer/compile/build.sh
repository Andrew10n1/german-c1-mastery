#!/usr/bin/env bash
# Compile check inside a free-allowance GitHub Codespace (30 Nov 2026, Instinct).
# Posts a result line to the private ntfy topic. Unverified until it reports.
set -u
TOPIC=sonare-ci-955e0c374a1ad6e6
SHA=$(git rev-parse --short HEAD 2>/dev/null || echo nosha)
LOG=/tmp/gradle.log
post() { curl -s -d "$1" "https://ntfy.sh/$TOPIC" >/dev/null || true; }
trap 'post "CS SCRIPT EXIT $SHA rc=$?"' EXIT
post "CS START $SHA $(pwd) $(whoami) $(nproc) cpu $(free -g | awk '/Mem/{print $2}')GB"
if ! command -v java >/dev/null 2>&1; then
  post "CS JAVA MISSING $SHA - installing OpenJDK 17"
  sudo apt-get update -qq >/dev/null 2>&1
  sudo apt-get install -y -qq openjdk-17-jdk-headless unzip zip curl git >/tmp/apt.log 2>&1 || { post "CS APT FAILED $SHA: $(tail -c 400 /tmp/apt.log)"; exit 1; }
fi
export JAVA_HOME=$(dirname $(dirname $(readlink -f $(which java))))
export ANDROID_HOME=$HOME/android-sdk ANDROID_SDK_ROOT=$HOME/android-sdk
mkdir -p "$ANDROID_HOME/cmdline-tools"
curl -sL -o /tmp/cmd.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
unzip -q -o /tmp/cmd.zip -d "$ANDROID_HOME/cmdline-tools"
rm -rf "$ANDROID_HOME/cmdline-tools/latest"; mv "$ANDROID_HOME/cmdline-tools/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
yes | "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --licenses >/dev/null 2>&1 || true
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" 'platforms;android-36' 'platforms;android-36.1' 'build-tools;36.0.0' 'build-tools;36.1.0' 'ndk;27.0.12077973' 'cmake;3.22.1' >/tmp/sdk.log 2>&1 || { post "CS SDK INSTALL FAILED $SHA: $(tail -c 600 /tmp/sdk.log)"; exit 1; }
[ -d app/src/main/cpp/whisper.cpp ] || git clone --branch v1.5.4 --depth 1 https://github.com/ggerganov/whisper.cpp.git app/src/main/cpp/whisper.cpp
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
chmod +x gradlew
./gradlew assembleDebug --no-daemon -Dorg.gradle.workers.max=3 \
  -Dorg.gradle.jvmargs="-Xmx8g -XX:MaxMetaspaceSize=1g" \
  -Pkotlin.compiler.execution.strategy=in-process -Pkotlin.incremental=false >"$LOG" 2>&1
RC=$?
if [ $RC -eq 0 ]; then
  post "CS BUILD OK $SHA $(ls -la app/build/outputs/apk/debug/*.apk | awk '{print $5}')"
else
  post "CS BUILD FAILED $SHA $( { grep -E '^e: ' "$LOG" | head -25; grep -E 'What went wrong' -A4 "$LOG" | head -12; } | head -c 3300)"
fi
# Unit tests, reported separately.
./gradlew testDebugUnitTest --no-daemon -Dorg.gradle.workers.max=3 \
  -Dorg.gradle.jvmargs="-Xmx8g -XX:MaxMetaspaceSize=1g" \
  -Pkotlin.compiler.execution.strategy=in-process -Pkotlin.incremental=false >/tmp/test.log 2>&1
TRC=$?
if [ $TRC -eq 0 ]; then post "CS TESTS OK $SHA"; else post "CS TESTS FAILED $SHA $( { grep -E 'FAILED|^e: ' /tmp/test.log | head -25; } | head -c 3000)"; fi
