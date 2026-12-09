#!/usr/bin/env bash
# Evidence-only: run the daily-session walk, then report whether the YouTube ORIGINALVIDEO card appeared and whether the app survived.
python3 tools/emulator/session_walk.py || true
{
  echo "alive: $(adb shell pidof com.aistudio.germanc1.vxmqpl.debug)"
  echo "ORIGINALVIDEO seen in session dumps: $(grep -l 'ORIGINALVIDEO' emulator-shots/sess_*.xml 2>/dev/null | wc -l)"
  echo "fatal lines: $(adb logcat -d -b crash | grep -c 'FATAL EXCEPTION')"
} > emulator-shots/yt_session_verdict.txt
cat emulator-shots/yt_session_verdict.txt
