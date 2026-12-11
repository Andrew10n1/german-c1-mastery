#!/usr/bin/env bash
set -euo pipefail
apk=app/build/outputs/apk/personal/app-personal.apk
pkg=com.aistudio.germanc1.vxmqpl.personal
out=personal-smoke
mkdir -p "$out"
sha256sum "$apk" | tee "$out/apk.sha256"
adb wait-for-device
adb shell input keyevent 82
adb install "$apk" | tee "$out/install.txt"
grep -qx 'Success' "$out/install.txt"
adb shell pm path "$pkg" | tee "$out/package.txt"
grep -q '^package:' "$out/package.txt"
adb logcat -c
activity=$(adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER "$pkg" | tr -d '\r' | tail -1)
[[ "$activity" == "$pkg/"* ]]
adb shell am start -W -n "$activity" | tee "$out/launch.txt"
grep -q '^Status: ok' "$out/launch.txt"
sleep 20
adb shell pidof "$pkg" | tee "$out/process.txt"
test -s "$out/process.txt"
adb shell dumpsys activity activities > "$out/activities.txt"
grep -E 'mResumedActivity|topResumedActivity' "$out/activities.txt" | grep -F "$pkg/"
adb exec-out screencap -p > "$out/first-launch.png"
adb logcat -d -b crash > "$out/crash.txt"
! grep -F "Process: $pkg," "$out/crash.txt"
test -s "$out/first-launch.png"
