#!/usr/bin/env bash
# Local-dev only. Run unit test classes through the shared Gradle lock, offline for Robolectric.
#   scripts/local-test.sh ArticleExercisesSectionTest LesetexteReaderTest
# Class names may be simple or fully qualified. Run scripts/local-dev-prefetch.sh once first.
set -uo pipefail
[ $# -ge 1 ] || { echo "usage: $0 <TestClass> [...]" >&2; exit 2; }
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
[ -f local.properties ] || echo "sdk.dir=${ANDROID_HOME:-/opt/android-sdk}" > local.properties
export ANDROID_HOME="${ANDROID_HOME:-/opt/android-sdk}" LC_ALL=C.UTF-8 LANG=C.UTF-8
FLAT="${ROBO_DIST_DIR:-$HOME/.m2/robolectric-dist}"
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Dsun.jnu.encoding=UTF-8 -Dfile.encoding=UTF-8 -Drobolectric.offline=true -Drobolectric.dependency.dir=$FLAT"
ls "$FLAT"/android-all-instrumented-*.jar >/dev/null 2>&1 || { echo "run scripts/local-dev-prefetch.sh first" >&2; exit 2; }

args=()
for c in "$@"; do args+=(--tests "*${c}"); done
LOG="${TMPDIR:-/tmp}/local-test-$$.log"
flock /tmp/gradle.lock ./gradlew --no-daemon -I scripts/local-dev-init.gradle :app:testDebugUnitTest "${args[@]}" >"$LOG" 2>&1
rc=$?

# Summary from JUnit XML (this run's classes only).
python3 -I - "$ROOT/app/build/test-results/testDebugUnitTest" "$@" <<'PY'
import sys, glob, xml.etree.ElementTree as ET
d, names = sys.argv[1], sys.argv[2:]
t = f = e = s = 0
for p in sorted(glob.glob(d + "/TEST-*.xml")):
    r = ET.parse(p).getroot()
    cls = r.get("name", "")
    if not any(cls.endswith(n) or cls == n for n in names): continue
    a = [int(r.get(k, 0)) for k in ("tests", "failures", "errors", "skipped")]
    t += a[0]; f += a[1]; e += a[2]; s += a[3]
    print(f"  {cls}: tests={a[0]} failures={a[1]} errors={a[2]} skipped={a[3]}")
print(f"TOTAL tests={t} failures={f} errors={e} skipped={s}")
PY
if [ $rc -eq 0 ]; then echo "RESULT: PASS"; else echo "RESULT: FAIL (gradle exit $rc) - log: $LOG"; grep -E "FAILED|429|BUILD FAILED|What went wrong" "$LOG" | head -15; fi
exit $rc
