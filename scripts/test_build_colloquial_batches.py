#!/usr/bin/env python3
"""Offline tests for build_colloquial_batches.py (fixtures are fragments in the shape of the Wiktionary dump)."""
import json
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_colloquial_batches as b  # noqa: E402

PAGE = """== {t} ({{{{Sprache|Deutsch}}}}) ==
=== {{{{Wortart|{pos}|Deutsch}}}} ===

{{{{Bedeutungen}}}}
:[1] {gloss}

{{{{Beispiele}}}}
{ex}

==== {{{{Übersetzungen}}}} ====
"""


def entry(t, pos, gloss, ex):
    return b.collect_entries([(t, PAGE.format(t=t, pos=pos, gloss=gloss, ex=ex))])


class T(unittest.TestCase):
    def test_label_detection(self):
        self.assertIn(1, b.colloquial_sense_numbers(":[1] {{ugs.|:}} [[ist]] [[es]]"))
        self.assertIn(1, b.colloquial_sense_numbers(":[1] {{K|trans.|ugs.}} etwas"))
        self.assertIn(1, b.colloquial_sense_numbers(":[1] ''umgangssprachlich:'' nicht wahr?"))
        self.assertEqual({}, b.colloquial_sense_numbers(":[1] {{K|ugs.|derb}} etwas"))
        self.assertEqual({}, b.colloquial_sense_numbers(":[1] {{ugs.|abwertend}} etwas"))
        self.assertEqual({}, b.colloquial_sense_numbers(":[1] ein Haus"))

    def test_sense_numbers(self):
        self.assertEqual([1, 2], b.sense_numbers("1, 2"))
        self.assertEqual([1, 2, 3], b.sense_numbers("1–3"))
        self.assertEqual([], b.sense_numbers("*"))

    def test_example_cleaning_rejects_refs_and_fragments(self):
        self.assertIsNone(b.clean_example("''Wort'' steht hier.<ref>Buch</ref>"))
        self.assertIsNone(b.clean_example("„Dangling quote ''Wort'' hier"))
        self.assertIsNone(b.clean_example("''Wort'' (in Klammern offen"))
        self.assertEqual(("Das ist Wort hier.", ["Wort"]), b.clean_example("Das ist ''Wort'' hier."))

    def test_gap_requires_single_occurrence(self):
        self.assertEqual("Es ____ mir.", b.gap_sentence("Es gehts mir.".replace("gehts", "gehts"), "gehts"))
        self.assertIsNone(b.gap_sentence("halt halt so", "halt"))
        self.assertIsNone(b.gap_sentence("kein Treffer", "halt"))

    def test_blocklist(self):
        self.assertTrue(b.is_blocked("So ein Scheißtag"))
        self.assertFalse(b.is_blocked("Wir gehen heute spazieren"))

    def test_kontraktion_rules(self):
        self.assertFalse(b.kontraktion_usable("durchs"))
        self.assertFalse(b.kontraktion_usable("vorn"))
        self.assertTrue(b.kontraktion_usable("aufm"))
        self.assertEqual("enklitikon_du_sie", b.kontraktion_group("biste"))

    def build_entries(self):
        es = []
        es += entry("gehts", "Kontraktion", "{{ugs.|:}} geht es", ":[1] ''Gehts'' dir gut oder nicht mehr?")
        for t, g in [("wenns", "wenn es"), ("habs", "habe es"), ("stimmts", "stimmt es"), ("machste", "machst du"),
                     ("biste", "bist du")]:
            es += entry(t, "Kontraktion", "{{ugs.|:}} " + g, ":[1] Heute sagt man ''%s'' einfach so oft, Nummer %d." % (t, len(es)))
        es += entry("tja", "Partikel", "{{ugs.}} Gedankenpause", ":[1] ''Tja,'' das habe ich nicht gewusst.")
        return es

    def test_wiktionary_items_have_provenance_and_valid_options(self):
        items, pools, syn = b.wiktionary_items(self.build_entries())
        allitems = [i for v in items.values() for i in v]
        self.assertGreaterEqual(len(allitems), 5)
        for i in allitems:
            self.assertIn("____", i["sentence_gap"])
            self.assertIn(i["answer"], i["options"])
            self.assertEqual(4, len(set(i["options"])))
            for k in ("source", "source_url", "author", "licence", "licence_url"):
                self.assertTrue(i[k], k)
            self.assertTrue(i["source_url"].startswith("https://"))
            self.assertEqual("MODALPARTIKELN", i["pillar"])
        self.assertEqual(len(allitems), len({i["id"] for i in allitems}))

    def test_deterministic(self):
        a = b.wiktionary_items(self.build_entries(), seed=1)[0]
        c = b.wiktionary_items(self.build_entries(), seed=1)[0]
        self.assertEqual(json.dumps(a, sort_keys=True), json.dumps(c, sort_keys=True))

    def test_pairs_only_from_source_gloss(self):
        es = self.build_entries() + entry("sowas", "Kontraktion", "{{ugs.}} eine solche Sache, so etwas", ":[1] ''Sowas'' kann passieren.")
        pairs = b.pair_items(es)
        by = {p["umgangssprachlich"]: p["standard"] for p in pairs}
        self.assertEqual("geht es", by["gehts"])
        self.assertNotIn("sowas", by)

    def test_tatoeba_items(self):
        pool = ["gehts", "wenns", "habs", "stimmts", "mach’s", "wird’s", "tut’s", "wo’s", "ich’s"]
        rows = [("1", "Wie gehts dir heute eigentlich so?", "alice"),
                ("2", "Das ist halt so im Leben nun mal.", "bob"),
                ("3", "Halt die Klappe und hör zu bitte.", "carol"),
                ("4", "Wie gehts dir und gehts allen gut?", "dave"),
                ("5", "Wie gehts dir heute eigentlich so?", "erin")]
        res = b.tatoeba_items(rows, pool, {}, b.MODALPARTIKEL_MAIN)
        ids = [i["id"] for v in res.values() for i in v]
        self.assertEqual(["ugs-tat-1", "ugs-tat-2"], sorted(ids))  # 3 initial 'Halt', 4 two hits, 5 duplicate
        for v in res.values():
            for i in v:
                self.assertEqual("CC BY 2.0 FR", i["licence"])
                self.assertTrue(i["author"])
                self.assertIn(i["answer"], i["options"])

    def test_size_budget_constant(self):
        self.assertLessEqual(b.MAX_TOTAL_BYTES, 1_500_000)


if __name__ == "__main__":
    unittest.main()
