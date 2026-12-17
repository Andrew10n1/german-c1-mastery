#!/usr/bin/env bash
set -euo pipefail
source_harness="$GITHUB_WORKSPACE/harness/tools/emulator"
source_product="$GITHUB_WORKSPACE/product"
product_sha=99ecd419e8c21abd967b67567316fc8d3310f815
qa_uid=$(id -u sonareqa)
qa_home="/tmp/sonare-gradle-99ecd419-${GITHUB_RUN_ID}"
harness="$qa_home/harness"
product="$qa_home/product"
proxy_port=18763
proxy_pid=''
base_env=("HOME=$qa_home" "GRADLE_USER_HOME=$qa_home/gradle" "JAVA_HOME=$JAVA_HOME" "ANDROID_HOME=$ANDROID_HOME" "ANDROID_USER_HOME=$qa_home/.android" "ANDROID_SDK_ROOT=$ANDROID_HOME" "PATH=$JAVA_HOME/bin:/usr/bin:/bin")
runner_gradle=$(readlink -f "$(command -v gradle)")
runner_gradle_dir=$(dirname "$(dirname "$runner_gradle")")
gradle_bin="$qa_home/gradle-dist/bin/gradle"
stop_proxy() {
    if [[ -n "$proxy_pid" ]]; then
        kill "$proxy_pid"
        wait "$proxy_pid" || true
        proxy_pid=''
    fi
}
trap stop_proxy EXIT
run_gradle() {
    cd "$product"
    sudo -u sonareqa -- env -i "${base_env[@]}" "$@"
}
# No build task or local user data exists at this phase. The dedicated UID has no direct egress.
sudo install -d -o sonareqa -g sonareqa -m 0755 "$qa_home" "$qa_home/gradle" "$qa_home/gradle/caches" "$qa_home/.android" "$harness"
# Stage only the immutable product and the four QA harness files. Source
# checkout and runner-private ancestors remain untouched. The transfer is local only.
test "$(git -C "$source_product" rev-parse HEAD)" = "$product_sha"
# Preserve the depth-1 checkout boundary. This file-transport fetch configures no remote.
sudo git init --quiet "$product"
sudo env -u GIT_PROTOCOL_FROM_USER GIT_ALLOW_PROTOCOL=file GIT_CONFIG_COUNT=1 GIT_CONFIG_KEY_0=safe.directory GIT_CONFIG_VALUE_0="$source_product"     git -C "$product" fetch --quiet --update-shallow --depth=1 --no-tags "file://$source_product" HEAD
sudo git -C "$product" checkout --quiet --detach "$product_sha"
sudo install -o sonareqa -g sonareqa -m 0600 "$source_product/debug.keystore" "$product/debug.keystore"
for file in daily_journey_qa.py qa_gradle_repo_proxy.py qa_gradle_prefetch.init.gradle qa_gradle_offline_build.sh; do
    sudo install -o sonareqa -g sonareqa -m 0644 "$source_harness/$file" "$harness/$file"
done
# Stage the already-provisioned, pinned Gradle; the Actions installation parent
# is runner-private. Do not change permissions on the original tooling paths.
test -x "$runner_gradle_dir/bin/gradle"
test -r "$runner_gradle_dir/lib/gradle-launcher-9.3.1.jar"
sudo cp -a "$runner_gradle_dir" "$qa_home/gradle-dist"

# Copy trusted restored cache inputs into a runner-local QA-only Gradle home. Nothing is saved remotely.
cache="${GRADLE_USER_HOME:-$HOME/.gradle}/caches"
if [[ -d "$cache/modules-2" ]]; then sudo cp -a "$cache/modules-2" "$qa_home/gradle/caches/"; fi
sudo chown -R sonareqa:sonareqa "$qa_home"
sudo iptables -I OUTPUT 1 -m owner --uid-owner "$qa_uid" -j REJECT
sudo ip6tables -I OUTPUT 1 -m owner --uid-owner "$qa_uid" -j REJECT
# Gradle's single-use JVM daemon needs local TCP IPC even with --no-daemon.
# Restrict both address and interface; all non-loopback output keeps the UID reject below.
sudo iptables -I OUTPUT 1 -m owner --uid-owner "$qa_uid" -o lo -d 127.0.0.1/32 -j ACCEPT
sudo ip6tables -I OUTPUT 1 -m owner --uid-owner "$qa_uid" -o lo -d ::1/128 -j ACCEPT
sudo iptables -C OUTPUT -m owner --uid-owner "$qa_uid" -o lo -d 127.0.0.1/32 -j ACCEPT
sudo ip6tables -C OUTPUT -m owner --uid-owner "$qa_uid" -o lo -d ::1/128 -j ACCEPT
sudo iptables -C OUTPUT -m owner --uid-owner "$qa_uid" -j REJECT
sudo ip6tables -C OUTPUT -m owner --uid-owner "$qa_uid" -j REJECT
# Positively test launchers and traversal under the same dropped UID, with
# off-host egress already blocked and before the repository proxy is opened.
precheck_failures=0
precheck() {
    local label="$1"; shift
    printf 'QA UID precheck: %s\n' "$label"
    if ! run_gradle "$@"; then
        printf '::error::QA UID precheck failed: %s\n' "$label"
        precheck_failures=$((precheck_failures + 1))
    fi
}
qa_require() { precheck "$1 $2" test "$1" "$2"; }
qa_require -x "$gradle_bin"
qa_require -r "$qa_home/gradle-dist/lib/gradle-launcher-9.3.1.jar"
qa_require -x "$JAVA_HOME/bin/java"
qa_require -r "$JAVA_HOME/lib/modules"
qa_require -r "$product/settings.gradle.kts"
qa_require -r "$product/gradle/libs.versions.toml"
qa_require -r "$product/gradle/gradle-daemon-jvm.properties"
qa_require -r "$product/app/build.gradle.kts"
qa_require -r "$product/debug.keystore"
qa_require -w "$product"
qa_require -w "$qa_home/gradle/caches"
for f in daily_journey_qa.py qa_gradle_repo_proxy.py qa_gradle_prefetch.init.gradle qa_gradle_offline_build.sh; do
    qa_require -r "$harness/$f"
done
qa_require -x "$ANDROID_HOME/platform-tools/adb"
qa_require -r "$ANDROID_HOME/platforms/android-36/android.jar"
qa_require -r "$ANDROID_HOME/platforms/android-36.1/android.jar"
qa_require -x "$ANDROID_HOME/build-tools/36.0.0/aapt2"
qa_require -x "$ANDROID_HOME/build-tools/36.1.0/aapt2"
qa_require -r "$ANDROID_HOME/ndk/28.2.13676358/source.properties"
qa_require -x "$ANDROID_HOME/cmake/3.22.1/bin/cmake"
precheck 'immutable Git HEAD and clean staged product tree' bash -c '[[ $(git rev-parse HEAD) == "$1" ]] && [[ -z $(git status --porcelain) ]]' precheck "$product_sha"
precheck 'Java launcher' "$JAVA_HOME/bin/java" -version
precheck 'Gradle 9.3.1 launcher offline' bash -c 'set -e; v=$("$1" --offline --version); printf "%s\n" "$v"; grep -Fxq "Gradle 9.3.1" <<< "$v"' precheck "$gradle_bin"
if ((precheck_failures > 0)); then
    printf '::error::%s QA UID prechecks failed; no repository or guest started\n' "$precheck_failures"
    exit 1
fi
ready="$RUNNER_TEMP/sonare-proxy.ready"
rm -f "$ready"
python3 "$harness/qa_gradle_repo_proxy.py" "$proxy_port" "$ready" &
proxy_pid=$!
for _ in {1..30}; do [[ ! -e "$ready" ]] || break; sleep 0.2; done
kill -0 "$proxy_pid"
test -f "$ready"
# Test the forbidden branch locally; no packet to this hostname leaves the runner.
denied=$(sudo -u sonareqa -- curl --silent --show-error --max-time 5 --noproxy "" --proxy "http://127.0.0.1:$proxy_port" -o /dev/null -w '%{http_connect}' https://example.invalid/ 2>&1 || true)
grep -q '403' <<< "$denied"
opts="-Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=$proxy_port -Dhttp.proxyHost=127.0.0.1 -Dhttp.proxyPort=$proxy_port -Dhttp.nonProxyHosts= -Dorg.gradle.java.installations.auto-download=false"
common=(-PallAbis=true -PskipWhisperClone --no-build-cache --no-daemon --stacktrace)
run_gradle "JAVA_TOOL_OPTIONS=$opts" "$gradle_bin" -I "$harness/qa_gradle_prefetch.init.gradle" "${common[@]}" --no-configuration-cache qaResolveDebugDependencies
stop_proxy
sudo iptables -C OUTPUT -m owner --uid-owner "$qa_uid" -j REJECT
sudo ip6tables -C OUTPUT -m owner --uid-owner "$qa_uid" -j REJECT
# Offline preflight and package build keep loopback IPC only, with the repository proxy stopped.
marker='org.gradle.toolchains.foojay-resolver-convention'
marker_path="$marker/$marker.gradle.plugin/1.0.0"
check_cache() {
    local glob="$1" label="$2" file
    while IFS= read -r file; do
        if [[ -s "$file" ]]; then printf 'Offline preflight found %s\n' "$label"; return; fi
    done < <(compgen -G "$glob" || true)
    printf '::error::Offline preflight missing %s\n' "$label"; return 1
}
cache="$qa_home/gradle/caches"
check_cache "$cache/modules-*/files-*/$marker_path/*/*.pom" 'Foojay 1.0.0 marker POM'
check_cache "$cache/modules-*/metadata-*/descriptors/$marker_path/*/descriptor.bin" 'Foojay 1.0.0 marker descriptor'
check_cache "$cache/modules-*/metadata-*/descriptors/org.gradle.toolchains/foojay-resolver/1.0.0/*/descriptor.bin" 'Foojay 1.0.0 implementation descriptor'
run_gradle "$gradle_bin" "${common[@]}" --offline help
run_gradle "$gradle_bin" "${common[@]}" --offline :app:assembleDebug
run_gradle git diff --exit-code HEAD --
