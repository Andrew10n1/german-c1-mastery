#!/usr/bin/env python3
"""Offline tests for build_alltag_packs.py (fixtures in the shape of German Wiktionary pages)."""
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_alltag_packs as b  # noqa: E402

SCHLAUCH = """== auf dem [[Schlauch]] [[stehen]] ({{Sprache|Deutsch}}) ==
=== {{Wortart|Redewendung|Deutsch}} ===

{{Bedeutungen}}
:[1] einen Sachverhalt nur langsam erfassen, begriffsstutzig sein

{{Synonyme}}
:[1] [[ein Brett vor dem Kopf haben]], [[verstehen]]

{{Beispiele}}
:[1] Du ''stehst'' wohl etwas ''auf dem Schlauch.''
:[1] Jetzt ''stehe'' ich voll ''auf dem Schlauch!'' Wie meinst du das?
"""

ELFER = """== Elfer ({{Sprache|Deutsch}}) ==
=== {{Wortart|Substantiv|Deutsch}}, {{m}} ===

{{Bedeutungen}}
:[1] {{K|Fußball|ugs.}} [[Elfmeter]]
:[2] {{K|veraltet}} etwas Altes

{{Beispiele}}
:[1] Der Schiri hat einen ''Elfer'' gegeben!
:[2] Ein ''Elfer'' von früher, den keiner mehr kennt.
"""

GSELZ = """== Gsälz ({{Sprache|Deutsch}}) ==
=== {{Wortart|Substantiv|Deutsch}}, {{n}} ===

{{Bedeutungen}}
:[1] {{K|schwäbisch}} [[Marmelade]]

{{Beispiele}}
:[1] Zum Frühstück gibt es ein Brot mit ''Gsälz.''
"""

KIPFERL = """== Kipferl ({{Sprache|Deutsch}}) ==
=== {{Wortart|Substantiv|Deutsch}}, {{n}} ===

{{Bedeutungen}}
:[1] {{K|süddeutsch|österreichisch}} Hörnchen

{{Beispiele}}
:[1] Zum Frühstück esse ich gerne ein ''Kipferl.''
"""


class T(unittest.TestCase):
    def setUp(self):
        self.ranks = {"schlauch": 9000, "stehen": 100, "elfer": 20000, "verstehen": 300, "marmelade": 7000}
        self.items = {e["expression"]: e for e in b.build(
            [("auf dem Schlauch stehen", SCHLAUCH), ("Elfer", ELFER), ("Gsälz", GSELZ), ("Kipferl", KIPFERL)], self.ranks)}

    def test_idiom_keeps_editor_text_and_plain_synonym(self):
        e = self.items["auf dem Schlauch stehen"]
        self.assertEqual("redewendung", e["kind"])
        s = e["senses"][0]
        self.assertEqual("einen Sachverhalt nur langsam erfassen, begriffsstutzig sein", s["meaning"])
        self.assertEqual(["verstehen"], s["plain"])
        self.assertEqual("Jetzt stehe ich voll auf dem Schlauch! Wie meinst du das?", s["examples"][1]["text"])
        self.assertTrue(e["sourceUrl"].startswith("https://de.wiktionary.org/wiki/auf_dem_Schlauch_stehen"))

    def test_football_sense_kept_dated_sense_dropped(self):
        e = self.items["Elfer"]
        self.assertEqual(1, len(e["senses"]))
        self.assertIn("fussball", e["packs"])
        self.assertIn("fussball_spieltag", e["situations"])

    def test_swabian_kept_austrian_dropped(self):
        self.assertIn("alltag_stuttgart", self.items["Gsälz"]["situations"])
        self.assertNotIn("Kipferl", self.items)

    def test_cloze_gaps_the_marked_form(self):
        kept = list(self.items.values())
        for e in kept:
            e["_gaps"] = e.get("_gaps", [])
        extra = [dict(self.items["Elfer"], id="ad-x%d" % i, expression="X%d" % i, _gaps=[("Satz mit Wort%d hier." % i, "Wort%d" % i)])
                 for i in range(4)]
        items = b.cloze_items(kept + extra)
        elfer = [c for c in items if c["source_title"] == "Elfer"]
        self.assertEqual(1, len(elfer))
        self.assertEqual("Der Schiri hat einen ____ gegeben!", elfer[0]["sentence_gap"])
        self.assertIn("Elfer", elfer[0]["options"])
        self.assertIn("no text written", elfer[0]["processing"])


if __name__ == "__main__":
    unittest.main()
