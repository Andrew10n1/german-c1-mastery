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
