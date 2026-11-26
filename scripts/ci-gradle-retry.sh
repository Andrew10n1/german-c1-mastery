#!/usr/bin/env bash
# Retry only recognizable dependency/network flakes. Preserve the complete output for CI diagnosis.
set -uo pipefail
if [[ -n "${CI_DIAGNOSTIC_LOG:-}" ]]; then
  log="$CI_DIAGNOSTIC_LOG"
  mkdir -p "$(dirname "$log")"
else
  log="$(mktemp)"
fi
: > "$log"
for attempt in 1 2 3; do
  echo "===== Gradle attempt $attempt/3: $* =====" | tee -a "$log"
  started=$(date +%s)
  ./gradlew "$@" 2>&1 | tee -a "$log"
  status=${PIPESTATUS[0]}
  elapsed=$(( $(date +%s) - started ))
  echo "Gradle attempt $attempt completed in ${elapsed}s (exit ${status})" | tee -a "$log"
  if [ "$status" -eq 0 ]; then exit 0; fi
  if grep -qE "MavenArtifactFetcher|Could not (resolve|download|GET)|Connection (reset|timed out)|SocketTimeoutException|UnknownHostException|Read timed out|HTTP/[0-9.]+ 429|status code: 429|Too Many Requests|Premature end of Content-Length" "$log"; then
    if [ "$attempt" -lt 3 ]; then
      delay=$((attempt * 60))
      echo "::warning::Attempt $attempt failed with a network/dependency flake; retrying in ${delay}s" | tee -a "$log"
      sleep "$delay"
    else
      echo "::error::Dependency/network retry limit reached; see preserved log" | tee -a "$log"
      exit "$status"
    fi
  else
    echo "::error::Non-network Gradle failure; no retry. See preserved log." | tee -a "$log"
    exit "$status"
  fi
done
exit 1
