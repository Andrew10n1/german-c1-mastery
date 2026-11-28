#!/usr/bin/env python3
"""Automated local device pass for German C1 Mastery.

Starts the configured AVD (if no device is attached), waits for boot, runs the
bounded instrumented smoke suite, captures logcat and writes a dated evidence
report. No device row is marked done without this record.

Usage:
  python scripts/device_pass.py --avd german-c1-api35
  python scripts/device_pass.py --avd german-c1-api35 --shutdown-after
"""

from __future__ import annotations

import argparse
import datetime as dt
import json
import os
import re
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
EVIDENCE_DIR = ROOT / "docs/qa/device-pass-evidence"


def sdk_root() -> Path:
    env = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
    if env:
        return Path(env)
    props = (ROOT / "local.properties").read_text(encoding="utf-8")
    match = re.search(r"^sdk\.dir=(.*)$", props, re.MULTILINE)
    if not match:
        raise RuntimeError("sdk.dir missing from local.properties")
    return Path(match.group(1).replace("\\:", ":").replace("\\\\", "\\").strip())


def run(cmd: list[str], *, capture: bool = True, timeout: int | None = None) -> subprocess.CompletedProcess:
    print("+ " + " ".join(str(c) for c in cmd), flush=True)
    return subprocess.run(
        [str(c) for c in cmd], cwd=ROOT, capture_output=capture, text=True,
        encoding="utf-8", errors="replace", timeout=timeout,
    )


def attached_devices(adb: Path) -> list[str]:
    result = run([adb, "devices"], timeout=30)
    lines = (result.stdout or "").splitlines()[1:]
    return [line.split("\t")[0] for line in lines if "\tdevice" in line]


def boot_completed(adb: Path, serial: str) -> bool:
    result = run([adb, "-s", serial, "shell", "getprop", "sys.boot_completed"], timeout=30)
    return (result.stdout or "").strip() == "1"


def wait_for_boot(adb: Path, timeout_sec: int) -> str:
    deadline = time.monotonic() + timeout_sec
    while time.monotonic() < deadline:
        devices = attached_devices(adb)
        if devices and boot_completed(adb, devices[0]):
            return devices[0]
        time.sleep(5)
    raise TimeoutError(f"No booted device within {timeout_sec}s")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--avd", default="german-c1-api35")
    parser.add_argument("--boot-timeout", type=int, default=300)
    parser.add_argument("--test-timeout", type=int, default=2400)
    parser.add_argument("--shutdown-after", action="store_true")
    parser.add_argument("--skip-tests", action="store_true", help="only verify boot and capture state")
    args = parser.parse_args(argv)

    sdk = sdk_root()
    adb = sdk / "platform-tools" / ("adb.exe" if sys.platform == "win32" else "adb")
    emulator = sdk / "emulator" / ("emulator.exe" if sys.platform == "win32" else "emulator")
    if not adb.exists():
        raise FileNotFoundError(f"adb not found: {adb}")

    started_emulator = False
    proc: subprocess.Popen | None = None
    if not attached_devices(adb):
        if not emulator.exists():
            raise FileNotFoundError(f"emulator not found: {emulator}")
        print(f"Starting AVD {args.avd} ...", flush=True)
        proc = subprocess.Popen(
            [str(emulator), "-avd", args.avd, "-no-snapshot-save"],
            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, cwd=ROOT,
        )
        started_emulator = True

    report: dict[str, object] = {
        "date": dt.datetime.now(dt.timezone.utc).isoformat(timespec="seconds"),
        "commit": run(["git", "rev-parse", "--short", "HEAD"]).stdout.strip(),
        "avd": args.avd,
        "startedEmulator": started_emulator,
        "steps": [],
    }
    try:
        serial = wait_for_boot(adb, args.boot_timeout)
        report["device"] = serial
        report["model"] = run([adb, "-s", serial, "shell", "getprop", "ro.product.model"]).stdout.strip()
        report["android"] = run([adb, "-s", serial, "shell", "getprop", "ro.build.version.release"]).stdout.strip()
        report["steps"].append({"name": "boot", "status": "pass"})

        if args.skip_tests:
            report["steps"].append({"name": "instrumented-tests", "status": "skipped"})
        else:
            gradle = "gradlew.bat" if sys.platform == "win32" else "./gradlew"
            test = run(
                [gradle, ":app:connectedDebugAndroidTest", "-PallAbis=true", "--no-daemon", "--stacktrace"],
                capture=False, timeout=args.test_timeout,
            )
            report["steps"].append({
                "name": "instrumented-tests",
                "status": "pass" if test.returncode == 0 else "fail",
                "exitCode": test.returncode,
            })

        log = run([adb, "-s", serial, "logcat", "-d", "-t", "2000"], timeout=120)
        EVIDENCE_DIR.mkdir(parents=True, exist_ok=True)
        stamp = dt.datetime.now(dt.timezone.utc).strftime("%Y%m%dT%H%M%SZ")
        log_path = EVIDENCE_DIR / f"logcat-{stamp}.txt"
        log_path.write_text(log.stdout or "", encoding="utf-8")
        report["logcat"] = str(log_path.relative_to(ROOT)).replace("\\", "/")
    except (TimeoutError, FileNotFoundError, subprocess.TimeoutExpired) as exc:
        report["steps"].append({"name": "device-pass", "status": "fail", "error": str(exc)})
    finally:
        if args.shutdown_after and proc is not None:
            run([adb, "emulator", "-kill"], timeout=30)

    EVIDENCE_DIR.mkdir(parents=True, exist_ok=True)
    stamp = dt.datetime.now(dt.timezone.utc).strftime("%Y%m%dT%H%M%SZ")
    report_path = EVIDENCE_DIR / f"device-pass-{stamp}.json"
    report_path.write_text(json.dumps(report, indent=2, ensure_ascii=False), encoding="utf-8")
    print(f"Evidence: {report_path.relative_to(ROOT)}", flush=True)
    failed = any(s["status"] == "fail" for s in report["steps"])
    return 1 if failed else 0


if __name__ == "__main__":
    raise SystemExit(main())
