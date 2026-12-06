import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(__file__))
import fetch_real_readings as f  # noqa: E402


def para(n, tag):
    return " ".join(["Wort%s%d" % (tag, i) for i in range(n - 1)]) + " Ende."


class ExcerptTest(unittest.TestCase):
    def test_license_mapping_and_allowlist(self):
        self.assertEqual(f.normalize_license("x", "https://creativecommons.org/licenses/by-sa/4.0/"), "CC BY-SA 4.0")
        self.assertIsNone(f.normalize_license("All rights reserved", ""))
        self.assertFalse(f.license_allowed("CC BY-NC 4.0"))
        self.assertTrue(f.license_allowed("section-5-UrhG"))

    def test_excerpt_whole_paragraphs_and_stops_at_references(self):
        plain = "\n\n".join([para(300, "a"), para(300, "b"), para(300, "c"), "== Literatur ==", para(500, "z")])
        text, n = f.build_excerpt(plain)
        self.assertEqual(n, 900)
        self.assertNotIn("Wortz", text)

    def test_too_short_is_refused(self):
        text, n = f.build_excerpt(para(200, "a"))
        self.assertIsNone(text)

    def test_cap_cuts_on_sentence_boundary(self):
        sents = " ".join("Das ist Satz %d mit genau acht Wörtern." % i for i in range(60))
        plain = para(1000, "a") + "\n\n" + sents
        text, n = f.build_excerpt(plain)
        self.assertLessEqual(n, f.MAX_WORDS)
        self.assertTrue(text.endswith("."))

    def test_unsupported_kind_is_skipped_not_faked(self):
        entries, failures = f.process({"u1": {"kind": "cc_video", "url": "x"}}, "2026-12-06")
        self.assertEqual(entries, [])
        self.assertEqual(len(failures), 1)


if __name__ == "__main__":
    unittest.main()
