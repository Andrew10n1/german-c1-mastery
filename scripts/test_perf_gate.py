#!/usr/bin/env python3
"""Offline tests for perf_gate. Run: python3 scripts/test_perf_gate.py"""
import struct
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import perf_gate as g  # noqa: E402


def fake_apk(path, method_counts, pad=0):
    with zipfile.ZipFile(path, "w") as z:
        for i, n in enumerate(method_counts):
            head = bytearray(0x70)
            head[:4] = b"dex\n"
            struct.pack_into("<I", head, 0x58, n)
            z.writestr("classes.dex" if i == 0 else f"classes{i + 1}.dex", bytes(head))
        if pad:
            z.writestr("pad.bin", b"x" * pad)


class T(unittest.TestCase):
    def test_measure_sums_dex(self):
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / "a.apk"
            fake_apk(p, [100, 50])
            m = g.measure(p)
            self.assertEqual((m["dex_method_count"], m["dex_files"]), (150, 2))

    def test_null_baseline_never_fails(self):
        _, failed = g.compare({"apk_bytes": 10**9, "dex_method_count": 10**6}, {})
        self.assertFalse(failed)

    def test_growth_over_10pct_fails(self):
        _, failed = g.compare({"apk_bytes": 111, "dex_method_count": 1}, {"apk_bytes": 100})
        self.assertTrue(failed)

    def test_within_10pct_ok_and_methods_report_only(self):
        _, failed = g.compare({"apk_bytes": 110, "dex_method_count": 10**6},
                              {"apk_bytes": 100, "dex_method_count": 1})
        self.assertFalse(failed)

    def test_main_exit_codes(self):
        with tempfile.TemporaryDirectory() as d:
            p, b = Path(d) / "a.apk", Path(d) / "b.json"
            fake_apk(p, [10], pad=1000)
            b.write_text('{"baselines": {"apk_bytes": null}}')
            self.assertEqual(g.main([str(p), "--baselines", str(b)]), 0)
            b.write_text('{"baselines": {"apk_bytes": 10}}')
            self.assertEqual(g.main([str(p), "--baselines", str(b)]), 1)

    def test_committed_baselines_schema(self):
        import json
        p = Path(__file__).resolve().parent.parent / "docs/qa/perf-baselines.json"
        d = json.loads(p.read_text())
        self.assertEqual(set(d["baselines"]), {"apk_bytes", "dex_method_count", "startup_ms", "memory_mb"})


if __name__ == "__main__":
    unittest.main()
