#!/usr/bin/env bash
set -euo pipefail

root="$(mktemp -d)"
trap 'rm -rf "$root"' EXIT
cp "$(dirname "$0")/ci-gradle-retry.sh" "$root/ci-gradle-retry.sh"
cat > "$root/gradlew" <<'MOCK'
#!/usr/bin/env bash
count_file="$FAKE_GRADLE_COUNT_FILE"
count=0
if [[ -f "$count_file" ]]; then count="$(cat "$count_file")"; fi
count=$((count + 1))
echo "$count" > "$count_file"
if [[ "$count" -eq 1 ]]; then
  echo "Could not resolve dependency due to network timeout"
  exit 7
fi
echo "Compilation failed: unresolved reference"
exit 23
MOCK
chmod +x "$root/gradlew" "$root/ci-gradle-retry.sh"

count_file="$root/count"
diagnostic="$root/diagnostic.log"
set +e
(
  cd "$root"
  FAKE_GRADLE_COUNT_FILE="$count_file" CI_DIAGNOSTIC_LOG="$diagnostic" CI_RETRY_BASE_DELAY_SECONDS=0 \
    "${BASH:-bash}" ./ci-gradle-retry.sh testDebugUnitTest
)
status=$?
set -e
[[ "$status" -eq 23 ]] || { echo "Expected exit 23, got $status"; exit 1; }
[[ "$(cat "$count_file")" -eq 2 ]] || { echo "Expected exactly 2 Gradle attempts, got $(cat "$count_file")"; exit 1; }
grep -q "Non-network Gradle failure; no retry" "$diagnostic" || { echo "Expected non-network failure classification"; exit 1; }
echo "PASS: retries transient first failure, then stops on non-network failure"

# Config-cache flake (21s BUILD FAILED) must be retried, then succeed.
root2="$(mktemp -d)"
cp "$(dirname "$0")/ci-gradle-retry.sh" "$root2/ci-gradle-retry.sh"
cat > "$root2/gradlew" <<'MOCK'
#!/usr/bin/env bash
count=0
if [[ -f "$FAKE_GRADLE_COUNT_FILE" ]]; then count="$(cat "$FAKE_GRADLE_COUNT_FILE")"; fi
count=$((count + 1)); echo "$count" > "$FAKE_GRADLE_COUNT_FILE"
if [[ "$count" -eq 1 ]]; then echo "Configuration cache state could not be cached"; echo "BUILD FAILED in 21s"; exit 1; fi
exit 0
MOCK
chmod +x "$root2/gradlew" "$root2/ci-gradle-retry.sh"
(cd "$root2" && FAKE_GRADLE_COUNT_FILE="$root2/count" CI_DIAGNOSTIC_LOG="$root2/d.log" CI_RETRY_BASE_DELAY_SECONDS=0 "${BASH:-bash}" ./ci-gradle-retry.sh assembleDebug)
[[ "$(cat "$root2/count")" -eq 2 ]] || { echo "Expected 2 attempts for config-cache flake"; exit 1; }
rm -rf "$root2"
echo "PASS: config-cache flake retried once then succeeded"
