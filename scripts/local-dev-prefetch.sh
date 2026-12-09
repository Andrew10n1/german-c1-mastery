#!/usr/bin/env bash
# Local-dev only. Prefetch the Robolectric artifacts that Maven Central answers with
# HTTP 429 (per-IP download limit) into ~/.m2/repository, from a Central mirror
# (Google's maven-central mirror; same bytes, TLS verified with the sandbox CA).
#   1. org.robolectric:nativeruntime-dist-compat:1.0.18 (Gradle test dependency)
#   2. org.robolectric:android-all-instrumented:<sdk> for SDK 33-36 (fetched by Robolectric
#      at test time; sdk=[33]/[34]/[35] appear in app tests, 36 is the default target)
# Also hard-links the android-all jars into ~/.m2/robolectric-dist (flat layout for
# -Drobolectric.offline=true -Drobolectric.dependency.dir=...). Idempotent; retries with backoff.
set -euo pipefail
MIRROR="${MIRROR:-https://maven-central.storage-download.googleapis.com/maven2}"
REPO="${M2_REPO:-$HOME/.m2/repository}"
FLAT="${ROBO_DIST_DIR:-$HOME/.m2/robolectric-dist}"
CA="${CURL_CA_BUNDLE:-/root/.ccr/ca-bundle.crt}"
[ -f "$CA" ] || CA=""
mkdir -p "$FLAT"

fetch() { # path-under-repo
  local rel="$1" dest="$REPO/$1" tries=6 delay=5 n=1
  [ -s "$dest" ] && return 0
  mkdir -p "$(dirname "$dest")"
  while :; do
    if curl -sS --fail ${CA:+--cacert "$CA"} -o "$dest.part" "$MIRROR/$rel"; then
      mv "$dest.part" "$dest"; echo "ok   $rel"; return 0
    fi
    rm -f "$dest.part"
    [ $n -ge $tries ] && { echo "FAIL $rel" >&2; return 1; }
    echo "retry $n/$tries in ${delay}s: $rel" >&2; sleep $delay; n=$((n+1)); delay=$((delay*2))
  done
}

NR=org/robolectric/nativeruntime-dist-compat/1.0.18/nativeruntime-dist-compat-1.0.18
fetch $NR.jar
fetch $NR.pom
for v in 13-robolectric-9030017-i7 14-robolectric-10818077-i7 15-robolectric-13954326-i7 16-robolectric-13921718-i7; do
  f=org/robolectric/android-all-instrumented/$v/android-all-instrumented-$v.jar
  fetch "$f"
  ln -f "$REPO/$f" "$FLAT/android-all-instrumented-$v.jar" 2>/dev/null || cp -n "$REPO/$f" "$FLAT/"
done
echo "prefetch done: $REPO, $FLAT"
