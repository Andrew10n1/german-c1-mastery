#!/usr/bin/env bash
set -euo pipefail
harness="$GITHUB_WORKSPACE/harness/tools/emulator"
product="$GITHUB_WORKSPACE/product"
qa_uid=$(id -u sonareqa)
qa_home="/tmp/sonare-gradle-99ecd419-${GITHUB_RUN_ID}"
proxy_port=18763
proxy_pid=''
base_env=("HOME=$qa_home" "GRADLE_USER_HOME=$qa_home/gradle" "JAVA_HOME=$JAVA_HOME" "ANDROID_HOME=$ANDROID_HOME" "ANDROID_SDK_ROOT=$ANDROID_HOME" "PATH=$JAVA_HOME/bin:/usr/bin:/bin")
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
sudo install -d -o sonareqa -g sonareqa "$qa_home" "$qa_home/gradle" "$qa_home/gradle/caches"
# Stage the already-provisioned, pinned Gradle; the Actions installation parent
# is runner-private. Do not change permissions on the original tooling paths.
test -x "$runner_gradle_dir/bin/gradle"
test -r "$runner_gradle_dir/lib/gradle-launcher-9.3.1.jar"
sudo cp -a "$runner_gradle_dir" "$qa_home/gradle-dist"

# Copy trusted restored cache inputs into a runner-local QA-only Gradle home. Nothing is saved remotely.
cache="${GRADLE_USER_HOME:-$HOME/.gradle}/caches"
if [[ -d "$cache/modules-2" ]]; then sudo cp -a "$cache/modules-2" "$qa_home/gradle/caches/"; fi
sudo chown -R sonareqa:sonareqa "$qa_home" "$product"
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
qa_require() {
    if ! run_gradle test "$1" "$2"; then
        printf '::error::QA UID lacks %s access: %s\n' "$1" "$2"
        exit 1
    fi
}
qa_require -x "$gradle_bin"
qa_require -r "$qa_home/gradle-dist/lib/gradle-launcher-9.3.1.jar"
qa_require -x "$JAVA_HOME/bin/java"
qa_require -r "$product/settings.gradle.kts"
qa_require -r "$harness/qa_gradle_prefetch.init.gradle"
qa_require -r "$harness/daily_journey_qa.py"
qa_require -r "$ANDROID_HOME/platforms/android-36/android.jar"
qa_require -r "$ANDROID_HOME/platforms/android-36.1/android.jar"
qa_require -x "$ANDROID_HOME/build-tools/36.1.0/aapt2"
qa_require -r "$ANDROID_HOME/ndk/28.2.13676358/source.properties"
qa_require -x "$ANDROID_HOME/cmake/3.22.1/bin/cmake"
run_gradle "$JAVA_HOME/bin/java" -version
version=$(run_gradle "$gradle_bin" --offline --version)
printf '%s\n' "$version"
grep -Fxq 'Gradle 9.3.1' <<< "$version"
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
