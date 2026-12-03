#!/usr/bin/env bash
# Lane P (3 Dec 2026, Instinct): evidence collector for the device-smoke walk.
# Runs in the background from the start of the walk. Streams logcat (all buffers) and samples
# app + emulator-host state every 10 s, so a run that dies keeps its last minutes of evidence.
# Never fails the job.
OUT=emulator-shots
PKG=com.aistudio.germanc1.vxmqpl.debug
mkdir -p "$OUT"
( adb logcat -b all -v threadtime > "$OUT/logcat_stream.txt" 2>&1 ) &
while true; do
  TS=$(date -u +%H:%M:%S)
  {
    echo "=== $TS adb state: $(timeout 5 adb get-state 2>&1)"
    echo "--- host free -m"; free -m
    echo "--- host emulator/qemu procs"; ps -eo pid,pcpu,pmem,rss,etime,comm | grep -iE "qemu|emulator" | grep -v grep
    echo "--- host load"; cat /proc/loadavg
  } >> "$OUT/host_samples.txt" 2>&1
  {
    echo "=== $TS"
    timeout 8 adb shell dumpsys meminfo "$PKG" 2>&1 | head -40
    timeout 8 adb shell "top -b -n 1 -m 8 2>/dev/null | head -20" 2>&1
    timeout 8 adb shell dumpsys gfxinfo "$PKG" 2>&1 | grep -E "Total frames|Janky|percentile" 
    timeout 8 adb shell "ls /data/anr 2>/dev/null"
  } >> "$OUT/device_samples.txt" 2>&1
  sleep 10
done
