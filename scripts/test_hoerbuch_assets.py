#!/usr/bin/env python3
"""Integrity test for the built Hörbuch asset (9 Dec 2026): provenance, timing, files, size budget.
Offline, stdlib only:  python3 scripts/test_hoerbuch_assets.py
Mirrored on the JVM side by app/src/test/java/com/example/HoerbuchAssetIntegrityTest.kt."""
from __future__ import annotations

import json
import os
import sys
import unittest

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
DIR = os.path.join(ROOT, "app", "src", "main", "assets", "hoerbuch")
CFG = os.path.join(ROOT, "scripts", "hoerbuch_works.json")
TEXTS = os.path.join(ROOT, "scripts", "hoerbuch_texts")
BUDGET_BYTES = 30 * 1024 * 1024   # whole clips/ directory; the APK size gate is relative (+10%), keep this deliberate


def load():
    return json.load(open(os.path.join(DIR, "hoerbuch_clips.json"), encoding="utf-8"))


class HoerbuchAssets(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.d = load()
        cls.works = {w["id"]: w for w in cls.d["works"]}
        cls.cfg = {w["id"]: w for w in json.load(open(CFG, encoding="utf-8"))["works"]}

    def test_labels_present(self):
        for k in ("audioDe", "textDe", "alignDe", "textNoteDe"):
            self.assertTrue(self.d["labels"].get(k), k)
        self.assertIn("nicht von Menschen angehört", self.d["labels"]["alignDe"])

    def test_every_work_has_provenance(self):
        self.assertGreaterEqual(len(self.works), 12)
        for wid, w in self.works.items():
            for k in ("title", "author", "register", "librivoxUrl", "archiveId", "textSource", "gutenbergId"):
                self.assertTrue(w.get(k), f"{wid}.{k}")
            self.assertTrue(w["librivoxUrl"].startswith("https://librivox.org/"), wid)
            self.assertTrue(w["textSource"].startswith("https://www.gutenberg.org/ebooks/"), wid)
            self.assertTrue(w["textSource"].endswith(str(w["gutenbergId"])), wid)
            self.assertTrue(w["sections"], wid)
            for s in w["sections"]:
                self.assertTrue(s["sourceUrl"].startswith("https://"), wid)
                self.assertIn(w["archiveId"], s["sourceUrl"], wid)
                self.assertTrue(s["reader"].strip(), f"{wid} section {s['no']} has no reader credit")
            self.assertIn(wid, self.cfg, f"{wid} missing from scripts/hoerbuch_works.json")

    def test_new_works_state_licence(self):
        for wid, w in self.works.items():
            if self.cfg[wid].get("licence"):
                self.assertIn("gemeinfrei", w.get("licence", "").lower(), wid)

    def test_pinned_text_exists_for_every_work(self):
        for wid, w in self.works.items():
            self.assertTrue(os.path.isfile(os.path.join(TEXTS, f"pg{w['gutenbergId']}.txt")), wid)

    def test_clips_reference_known_works_and_sections(self):
        ids = set()
        for c in self.d["clips"]:
            self.assertNotIn(c["id"], ids)
            ids.add(c["id"])
            self.assertIn(c["workId"], self.works, c["id"])
            secs = {s["no"] for s in self.works[c["workId"]]["sections"]}
            self.assertIn(c["sectionNo"], secs, c["id"])
        for wid in self.works:
            self.assertTrue(any(c["workId"] == wid for c in self.d["clips"]), f"{wid} has no clips")

    def test_audio_files_exist_and_no_orphans(self):
        referenced = set()
        for c in self.d["clips"]:
            f = c["audioFile"]
            self.assertRegex(f, r"^clips/[A-Za-z0-9_]+\.mp3$")
            p = os.path.join(DIR, f)
            self.assertTrue(os.path.isfile(p), f)
            self.assertGreater(os.path.getsize(p), 20_000, f)
            referenced.add(os.path.basename(f))
        on_disk = set(os.listdir(os.path.join(DIR, "clips")))
        self.assertEqual(set(), on_disk - referenced, "orphan mp3 files not referenced by hoerbuch_clips.json")

    def test_timing_is_monotonic_and_inside_clip(self):
        for c in self.d["clips"]:
            self.assertTrue(30.0 <= c["durationSec"] <= 100.0, c["id"])
            self.assertGreaterEqual(c["matchCoverage"], 0.7, c["id"])
            ss = c["sentences"]
            self.assertTrue(ss, c["id"])
            self.assertAlmostEqual(ss[0]["start"], 0.0, delta=0.05, msg=c["id"])
            prev_end = 0.0
            for s in ss:
                self.assertTrue(s["text"].strip(), c["id"])
                self.assertGreater(s["end"], s["start"], c["id"])
                self.assertGreaterEqual(s["start"], prev_end - 0.5, f"{c['id']}: sentence starts before the previous one ends")
                self.assertGreaterEqual(s["start"], ss[0]["start"], c["id"])
                prev_end = s["end"]
            self.assertLessEqual(ss[-1]["end"], c["durationSec"] + 1.5, c["id"])
            self.assertGreaterEqual(c["endInSection"], c["startInSection"] + 30, c["id"])

    def test_size_budget(self):
        total = sum(os.path.getsize(os.path.join(DIR, "clips", f)) for f in os.listdir(os.path.join(DIR, "clips")))
        self.assertLessEqual(total, BUDGET_BYTES, f"clips/ is {total / 1048576:.1f} MiB")

    def test_build_report_matches_clips(self):
        rep = json.load(open(os.path.join(DIR, "build_report.json"), encoding="utf-8"))
        by = {}
        for r in rep:
            if r["status"] == "ok":
                by[(r["work"], r["section"])] = r["clips"]
        for wid in self.works:
            for s in self.works[wid]["sections"]:
                n = sum(1 for c in self.d["clips"] if c["workId"] == wid and c["sectionNo"] == s["no"])
                self.assertEqual(by.get((wid, s["no"])), n, f"{wid} s{s['no']}")


if __name__ == "__main__":
    unittest.main(verbosity=2)
