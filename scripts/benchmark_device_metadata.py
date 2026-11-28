#!/usr/bin/env python3
"""Capture reproducible physical-device details for Macrobenchmark artifacts."""
import json, os, subprocess, datetime

def adb(*args):
    try:
        return subprocess.check_output(["adb", *args], text=True, stderr=subprocess.STDOUT, timeout=15).strip()
    except Exception as e:
        return "unavailable: " + str(e)

qemu = adb("shell", "getprop", "ro.kernel.qemu")
record = {
    "captured_utc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
    "commit_sha": os.getenv("GITHUB_SHA", "local"),
    "workflow": os.getenv("GITHUB_WORKFLOW", "local"),
    "serial": adb("get-serialno"),
    "manufacturer": adb("shell", "getprop", "ro.product.manufacturer"),
    "model": adb("shell", "getprop", "ro.product.model"),
    "device": adb("shell", "getprop", "ro.product.device"),
    "android_release": adb("shell", "getprop", "ro.build.version.release"),
    "api_level": adb("shell", "getprop", "ro.build.version.sdk"),
    "build_fingerprint": adb("shell", "getprop", "ro.build.fingerprint"),
    "cpu_abi": adb("shell", "getprop", "ro.product.cpu.abi"),
    # ro.kernel.qemu is "1" on an emulator and absent (empty) on a physical
    # phone; some images report "0". Only "1" means emulator, so test for
    # that — the old `== "0"` check marked every real phone non-physical and
    # benchmark_normalize.py then rejected every physical-device run.
    # Matches the workflow's own check (benchmark-device.yml: test "$EMULATOR" != "1").
    "is_physical": qemu != "1",
    "qemu_property": qemu,
    "cpu_cores": adb("shell", "cat", "/sys/devices/system/cpu/present"),
    "memory_kb": adb("shell", "cat", "/proc/meminfo"),
}
os.makedirs("benchmark-evidence", exist_ok=True)
with open("benchmark-evidence/device.json", "w", encoding="utf-8") as f:
    json.dump(record, f, indent=2)
print(json.dumps(record, indent=2))
