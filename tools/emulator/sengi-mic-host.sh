#!/usr/bin/env bash
set -Eeuo pipefail
printf 'SONARE_SENGI_NON_GATING=host-only\n'
test "$(git rev-parse HEAD)" = "$GITHUB_SHA"
test "$(locale charmap)" = UTF-8
java scripts/ci-checks/CiUtf8AssetPath.java
printf 'SONARE_SENGI_SHA=%s\n' "$GITHUB_SHA"
free -m | awk '/^Mem:/{printf("MEM_TOTAL_MB=%s\n", $2)}'
sdkmanager --install 'platforms;android-36' 'platforms;android-36.1' 'build-tools;36.0.0' 'build-tools;36.1.0'

# Host only. This job neither accesses an account nor creates/distributes a signed/installable package.
# Public Maven Robolectric SDK downloaded from its official Google-hosted mirror only.
v=15-robolectric-13954326-i7
m2="$HOME/.m2/repository/org/robolectric/android-all-instrumented/$v"
mkdir -p "$m2"
for ext in jar pom; do
  f="$m2/android-all-instrumented-$v.$ext"
  if ! test -s "$f"; then
    curl -fSL --connect-timeout 15 --max-time 95 --speed-limit 50000 --speed-time 20 -o "$f.tmp" \
      "https://maven-central.storage-download.googleapis.com/maven2/org/robolectric/android-all-instrumented/$v/android-all-instrumented-$v.$ext"
    mv "$f.tmp" "$f"
  fi
done
# The project checks for the debug keystore during configuration; use an ephemeral name/password only.
if ! test -e debug.keystore; then
  keytool -genkeypair -keystore debug.keystore -alias androiddebugkey -keypass android -storepass android \
    -keyalg RSA -keysize 2048 -validity 1 -dname 'CN=Disposable Android debug,O=Android,C=US'
  trap 'rm -f debug.keystore' EXIT
fi
./gradlew --no-daemon --max-workers=2 --no-configuration-cache --no-build-cache --console=plain \
  '-Dorg.gradle.jvmargs=-Xmx12g -XX:MaxMetaspaceSize=768m -Dfile.encoding=UTF-8' \
  -PskipWhisperClone :app:testDebugUnitTest \
  --tests 'com.example.AuthenticLessonAssessmentTest' \
  --tests 'com.example.AuthenticPodcastPreparationHostTest' \
  --tests 'com.example.AuthenticContentSessionLoopTest' \
  --tests 'com.example.ui.screens.AuthenticPreparationUiTest'
python3 - <<'PY'
from pathlib import Path
import xml.etree.ElementTree as ET
classes = [
    'com.example.AuthenticLessonAssessmentTest',
    'com.example.AuthenticPodcastPreparationHostTest',
    'com.example.AuthenticContentSessionLoopTest',
    'com.example.ui.screens.AuthenticPreparationUiTest',
]
for cls in classes:
    p = Path('app/build/test-results/testDebugUnitTest', f'TEST-{cls}.xml')
    suite = ET.parse(p).getroot()
    counts = {k: int(suite.get(k, 0)) for k in ('tests', 'failures', 'errors', 'skipped')}
    assert counts['tests'] >= 1 and counts['failures'] == counts['errors'] == counts['skipped'] == 0, (cls, counts)
    print(f'SONARE_SENGI_TEST {cls} {counts["tests"]} PASS')
print('SONARE_SENGI_HOST_RESULT=PASS')
PY
