#!/bin/bash
# CI screenshot QA (30 Nov 2026, Instinct): boots an x86_64 emulator, installs the debug APK,
# captures launch + each tab, uploads PNGs to the private ntfy topic given as $1.
TOPIC="$1"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/android-sdk}"
SDK="$ANDROID_HOME/cmdline-tools/latest/bin"
PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
say() { echo "$*" | curl -s -d @- "https://ntfy.sh/$TOPIC" >/dev/null; }
sudo chmod 666 /dev/kvm 2>/dev/null; ls -l /dev/kvm 2>&1 | head -1
yes | "$SDK/sdkmanager" --licenses >/dev/null 2>&1
"$SDK/sdkmanager" 'emulator' 'platform-tools' 'system-images;android-34;google_apis;x86_64' >/dev/null 2>&1 || { say "SCREENS: sdk install failed"; exit 0; }
echo no | "$SDK/avdmanager" create avd -n ci -k 'system-images;android-34;google_apis;x86_64' -d pixel_6 --force >/dev/null 2>&1
nohup emulator -avd ci -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -accel on > /tmp/emu.log 2>&1 &
adb wait-for-device
for i in $(seq 1 90); do [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && break; sleep 5; done
[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] || { say "SCREENS: emulator did not boot. $(tail -c 600 /tmp/emu.log)"; exit 0; }
adb shell settings put global window_animation_scale 0; adb shell settings put global transition_animation_scale 0; adb shell settings put global animator_duration_scale 0
APK=$(ls app/build/outputs/apk/debug/*.apk | head -1)
adb install -r -g "$APK" >/dev/null 2>&1 || { say "SCREENS: install failed"; exit 0; }
PKG=$(aapt2 dump packagename "$APK" 2>/dev/null || $(ls -d $ANDROID_HOME/build-tools/*/ | tail -1)aapt2 dump packagename "$APK")
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 25
mkdir -p /tmp/shots
shot() { adb exec-out screencap -p > "/tmp/shots/$1.png"; curl -s -T "/tmp/shots/$1.png" -H "Filename: $1.png" "https://ntfy.sh/$TOPIC" >/dev/null; }
tap_text() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml /tmp/u.xml >/dev/null 2>&1
  python3 - "$1" <<'PY'
import re,sys
t=sys.argv[1].lower(); x=open('/tmp/u.xml',encoding='utf8').read()
for m in re.finditer(r'<node[^>]*>',x):
    n=m.group(0); a=dict(re.findall(r'(\S+?)="([^"]*)"',n))
    if t in (a.get('text','')+a.get('content-desc','')).lower() and a.get('bounds'):
        b=list(map(int,re.findall(r'\d+',a['bounds']))); print((b[0]+b[2])//2,(b[1]+b[3])//2); break
PY
}
shot 00_launch
for tab in HEUTE ENTDECKEN STUDIO BIBLIOTHEK; do
  xy=$(tap_text "$tab")
  if [ -n "$xy" ]; then adb shell input tap $xy; sleep 4; shot "tab_$tab"; else say "SCREENS: no node for $tab"; fi
done
xy=$(tap_text "STUDIO"); [ -n "$xy" ] && adb shell input tap $xy && sleep 3
for room in Sprechen Hören Lesen Schreiben; do
  xy=$(tap_text "$room"); if [ -n "$xy" ]; then adb shell input tap $xy; sleep 5; shot "room_$room"; adb shell input keyevent KEYCODE_BACK; sleep 2; fi
done
adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml /tmp/shots/last.xml >/dev/null 2>&1
adb logcat -d -b crash,main -v brief *:E 2>/dev/null | grep -v "^E/\(Surface\|OpenGL\|EGL\|chatty\)" | tail -c 3500 | curl -s -H "Title: LOGCAT errors" -d @- "https://ntfy.sh/$TOPIC" >/dev/null
adb logcat -d -s AndroidRuntime Room RepoBundleLoader 2>/dev/null | tail -c 3000 | curl -s -H "Title: LOGCAT runtime" -d @- "https://ntfy.sh/$TOPIC" >/dev/null
say "SCREENS DONE pkg=$PKG"
exit 0
