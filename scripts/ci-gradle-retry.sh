#!/usr/bin/env bash
# Runs ./gradlew with the given args, retrying (max 3 attempts) ONLY when the failure looks like
# a network/dependency-download flake (Robolectric android-all fetch, Maven/Gradle resolution).
# Genuine test or compile failures fail on the first attempt.
set -uo pipefail
log="$(mktemp)"
for attempt in 1 2 3; do
  ./gradlew "$@" 2>&1 | tee "$log"
  status=${PIPESTATUS[0]}
  if [ "$status" -eq 0 ]; then exit 0; fi
  if grep -qE "MavenArtifactFetcher|Could not (resolve|download|GET)|Connection (reset|timed out)|SocketTimeoutException|UnknownHostException|Read timed out|HTTP/[0-9.]+ 429|status code: 429|Too Many Requests|Premature end of Content-Length" "$log"; then
    echo "::warning::Attempt $attempt failed with a network/dependency flake, retrying in $((attempt * 60))s (HTTP 429 needs a real back-off)"
    sleep $((attempt * 60))
  else
    exit "$status"
  fi
done
exit 1
