#!/usr/bin/env bash
set -euo pipefail
out=emulator-shots
app=com.aistudio.germanc1.vxmqpl.debug
adb shell dumpsys connectivity | grep -F 'Active default network: none' | tee "$out/egress.txt"
adb shell pm list instrumentation | tee "$out/runners.txt"
runner=$(awk -v app="$app" '$2=="(target=" app ")" && $1 ~ /\/com\.example\.StaticFramesTestRunner$/ {sub(/^instrumentation:/,"",$1); print $1}' "$out/runners.txt")
test "${runner##*/}" = com.example.StaticFramesTestRunner
result=0
adb shell am instrument -w -r -e class com.example.ui.screens.OptionalDwListeningPanelDeviceTest "$runner" > "$out/instrumentation.txt" || result=$?
adb logcat -d -s OptionalDwProbe:I AndroidRuntime:E > "$out/optional_dw_events.txt"
adb pull /sdcard/Download/sonare-optional-dw/ "$out/" || echo 'No screenshots were captured before failure'
cat "$out/instrumentation.txt"
test "$result" -eq 0
grep -F 'OK (2 tests)' "$out/instrumentation.txt"
printf '%s\n' 'OPTIONAL_DW_PANEL: PASS' > "$out/optional_dw_probe.txt"
