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
  attempt_log=$(mktemp)
  echo "===== Gradle attempt $attempt/3: $* =====" | tee -a "$log"
  started=$(date +%s)
  "${BASH:-bash}" ./gradlew "$@" 2>&1 | tee -a "$log" "$attempt_log"
  status=${PIPESTATUS[0]}
  elapsed=$(( $(date +%s) - started ))
  echo "Gradle attempt $attempt completed in ${elapsed}s (exit ${status})" | tee -a "$log"
  if [ "$status" -eq 0 ]; then rm -f "$attempt_log"; exit 0; fi
  # Test failures trump everything (2 Dec 2026): a failing test's stack trace
  # can contain a network-looking string (e.g. UnknownHostException inside a
  # fixture), and matching that used to retry the whole suite for 30+ minutes
  # and fail identically. A FAILED test line or the Gradle failure summary
  # means this is a real failure, never a flake.
  if grep -qE " > .*FAILED$|tests completed, [0-9]+ failed" "$attempt_log"; then
    rm -f "$attempt_log"
    echo "::error::Test failures detected; not a network/dependency flake. No retry." | tee -a "$log"
    exit "$status"
  fi
  if grep -qE "MavenArtifactFetcher|Could not (resolve|download|GET)|Connection (reset|timed out)|SocketTimeoutException|UnknownHostException|Read timed out|HTTP/[0-9.]+ 429|status code: 429|Too Many Requests|Premature end of Content-Length|Could not resolve host|fatal: unable to access|TLS connection was non-properly terminated|Configuration cache state could not be cached|Premature EOF|Failed to install the following SDK components" "$attempt_log"; then
    rm -f "$attempt_log"
    if [ "$attempt" -lt 3 ]; then
      delay=$((attempt * ${CI_RETRY_BASE_DELAY_SECONDS:-60}))
      echo "::warning::Attempt $attempt failed with a network/dependency flake; retrying in ${delay}s" | tee -a "$log"
      sleep "$delay"
    else
      echo "::error::Dependency/network retry limit reached; see preserved log" | tee -a "$log"
      exit "$status"
    fi
  else
    rm -f "$attempt_log"
    echo "::error::Non-network Gradle failure; no retry. See preserved log." | tee -a "$log"
    exit "$status"
  fi
done
exit 1
