#!/usr/bin/env python3
"""Offline tests for build_weakness_cloze.py. Sentences below are SYNTHETIC FIXTURES for the rules; they never reach an asset.
Run: python3 scripts/test_build_weakness_cloze.py
"""
import json
import os
import sys
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import build_weakness_cloze as b  # noqa: E402

ASSETS = os.path.join(HERE, "..", "app", "src", "main", "assets")
STEMS = {"neu", "groß"}


class Rules(unittest.TestCase):
    def test_adjective_ending_masked(self):
        self.assertEqual(b.adjective_item("Wir sehen das neue Auto dort.", STEMS), ("Wir sehen das neu____ Auto dort.", "e"))
        self.assertEqual(b.adjective_item("Mit einem großen Hund gehen wir.", STEMS), ("Mit einem groß____ Hund gehen wir.", "en"))

    def test_verb_or_adverb_is_not_an_adjective(self):
        self.assertIsNone(b.adjective_item("Die machen Fehler.", STEMS))
        self.assertIsNone(b.adjective_item("Das gerne Essen.", STEMS))
        self.assertIsNone(b.adjective_item("Das neue, Auto.", STEMS))

    def test_caps_masks_noun_not_sentence_start(self):
        self.assertEqual(b.caps_item("Er kauft das Haus.", STEMS), ("Er kauft das ____.", "Haus"))
        self.assertEqual(b.caps_item("Er kauft das neue Haus.", STEMS), ("Er kauft das neue ____.", "Haus"))
        self.assertIsNone(b.caps_item("Haus und Hof.", STEMS))

    def test_deterministic_and_assets_sane(self):
        a, c = b.build(ASSETS), b.build(ASSETS)
        self.assertEqual(json.dumps(a, sort_keys=True), json.dumps(c, sort_keys=True))
        for name, items in a.items():
            self.assertGreaterEqual(len(items), 100, name)
            for it in items:
                for k in ("source", "source_url", "author", "licence", "answer"):
                    self.assertTrue(it[k], (name, it["id"], k))
                self.assertIn(it["answer"], it["options"])
                self.assertIn("____", it["sentence_gap"])
        # shipped assets match the script output
        for name, items in a.items():
            with open(os.path.join(ASSETS, name), encoding="utf-8") as f:
                self.assertEqual(json.load(f), items, name)


if __name__ == "__main__":
    unittest.main()
