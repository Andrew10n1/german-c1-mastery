#!/usr/bin/env bash
# QA-only debug emulator. Fixtures are empty or arbitrary bytes, not recordings.
set -euo pipefail
package=com.aistudio.germanc1.vxmqpl.debug
adb shell dumpsys connectivity | grep -F 'Active default network: none'
launch() { adb shell am start -W -n "$package/com.example.IconDefault"; }
launch
adb shell am force-stop "$package"
if adb shell pidof "$package"; then echo 'Unexpected running process'; exit 1; fi
adb shell "run-as $package sh -c 'mkdir -p cache/studio-retell; printf test > cache/studio-retell/take-1.m4a; touch cache/studio-retell/take-2.m4a; printf keep > cache/studio-retell/reference.m4a; printf keep > cache/take-3.m4a'"
adb shell "run-as $package ls -l cache/studio-retell"
launch
adb shell pidof "$package"
adb shell "run-as $package sh -c 'test ! -e cache/studio-retell/take-1.m4a && test ! -e cache/studio-retell/take-2.m4a && test -s cache/studio-retell/reference.m4a && test -s cache/take-3.m4a'"
adb shell "run-as $package ls -l cache/studio-retell"
printf '%s\n' 'STUDIO_CACHE_COLD_START: PASS'
