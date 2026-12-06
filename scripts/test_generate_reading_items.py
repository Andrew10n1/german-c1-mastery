import json
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(__file__))
import generate_reading_items as g  # noqa: E402

ROOT = os.path.join(os.path.dirname(__file__), "..")
READINGS = os.path.join(ROOT, "app/src/main/assets/c1_real_readings.json")
TEXT = ("Die Statistik wurde im Jahr 1850 an der Universität von Berlin eingeführt. Dr. Müller, z. B. ein bekannter "
        "Forscher, arbeitete dort am 5. Mai mit mehreren Kollegen an der neuen Methode der Datenerhebung.\n\n"
        "Daher wurde die Methode bald von vielen Instituten übernommen und weiter entwickelt.")


class SplitTest(unittest.TestCase):
    def test_spans_are_verbatim_and_abbreviations_do_not_split(self):
        sents = g.split_sentences(TEXT)
        self.assertEqual(len(sents), 3)
        for s, e, sent in sents:
            self.assertEqual(TEXT[s:e], sent)
        self.assertIn("z. B.", sents[1][2])
        self.assertIn("5. Mai", sents[1][2])


class QaTest(unittest.TestCase):
    def good(self):
        key = "Die Statistik wurde im Jahr 1850 an der Universität von Berlin eingeführt."
        return {
            "type": "DETAIL", "keySentence": key,
            "question": "Welche Angabe passt laut Text in die Lücke? \u00abDie Statistik wurde im Jahr ____ an der Universität von Berlin eingeführt.\u00bb",
            "options": ["1850", "1870", "1830", "1900"], "correctIndex": 0,
            "explanation": "Im Text heißt es: \u201e%s\u201c Passend ist \u201e1850\u201c." % key,
            "provenance": {"authorship": "machine-draft-from-real-text", "review": "pending"},
        }

    def test_good_item_passes(self):
        self.assertEqual(g.qa_item(self.good(), TEXT), [])

    def test_invented_key_sentence_fails(self):
        it = self.good()
        it["keySentence"] = "Die Statistik wurde 1850 in Wien eingeführt."
        self.assertTrue(any("verbatim" in f for f in g.qa_item(it, TEXT)))

    def test_duplicate_options_and_all_of_the_above_fail(self):
        it = self.good()
        it["options"] = ["1850", "1850", "1830", "1900"]
        self.assertTrue(any("distinct" in f for f in g.qa_item(it, TEXT)))
        it["options"] = ["1850", "1870", "1830", "keine der genannten"]
        self.assertTrue(any("all/none" in f for f in g.qa_item(it, TEXT)))

    def test_missing_labels_and_unrelated_question_fail(self):
        it = self.good()
        it["provenance"] = {}
        self.assertTrue(any("provenance" in f for f in g.qa_item(it, TEXT)))
        it = self.good()
        it["question"] = "Was ist die Hauptstadt? \u00ab____\u00bb"
        self.assertTrue(any("content words" in f for f in g.qa_item(it, TEXT)))

    def test_distractor_forming_a_text_sentence_fails(self):
        it = self.good()
        it["options"] = ["1900", "1850", "1830", "1870"]
        it["correctIndex"] = 0  # wrong on purpose: 1850 also forms a sentence of the text
        self.assertTrue(any("distractor also forms" in f for f in g.qa_item(it, TEXT)))


class GeneratedFileTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        with open(READINGS, encoding="utf-8") as fh:
            cls.readings = {e["unitId"]: e for e in json.load(fh)}
        cls.units = [g.build_unit(e) for e in sorted(cls.readings.values(), key=lambda e: e["unitId"])]

    def test_every_item_passes_qa_or_is_reported(self):
        total = failed = 0
        for u in self.units:
            for it in u["items"]:
                total += 1
                if g.qa_item(it, self.readings[u["unitId"]]["text"]):
                    failed += 1
        self.assertGreater(total, 150)
        self.assertLess(failed, total * 0.05)

    def test_deterministic(self):
        e = self.readings[sorted(self.readings)[0]]
        self.assertEqual(g.build_unit(e), g.build_unit(e))

    def test_labels_and_shape(self):
        for u in self.units:
            self.assertLessEqual(len(u["items"]), 5)
            for it in u["items"]:
                self.assertEqual(len(it["options"]), 4)
                self.assertEqual(it["provenance"]["authorship"], "machine-draft-from-real-text")
                self.assertEqual(it["provenance"]["review"], "pending")
                self.assertIn(it["keySentence"], self.readings[u["unitId"]]["text"])

    def test_committed_output_matches_generator(self):
        path = os.path.join(ROOT, "app/src/main/assets/c1_real_reading_items.json")
        if not os.path.exists(path):
            self.skipTest("output not generated yet")
        with open(path, encoding="utf-8") as fh:
            committed = json.load(fh)
        by = {u["unitId"]: u for u in committed}
        for u in self.units:
            kept, _ = g.qa_unit(u, self.readings[u["unitId"]]["text"])
            self.assertEqual(by[u["unitId"]], kept)


if __name__ == "__main__":
    unittest.main()
