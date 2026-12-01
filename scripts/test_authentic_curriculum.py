"""Quality gate for the 46-unit authentic curriculum asset.

`app/src/main/assets/c1_authentic_readings.json` is what the app shows as the
unit's authentic anchor: source, summary, vocabulary taken from the text,
grammar patterns found in the text, comprehension items, and the speaking and
writing prompts derived from it. A field that no longer carries real content is
silently invisible to the learner, so the shape is enforced here rather than
trusted.

The checks are deliberately about *content quality*, not just presence:
objectives must name the unit's own publisher and quote the unit's own
vocabulary, every comprehension item must have an in-range answer, and no two
units may point at the same source.
"""

import json
import unittest
from pathlib import Path
from urllib.parse import urlparse

ASSETS = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "assets"
READINGS = ASSETS / "c1_authentic_readings.json"
CURRICULUM_MAP = ASSETS / "c1_curriculum_map.json"

MIN_VOCABULARY = 4
MIN_GRAMMAR_PATTERNS = 2
MIN_COMPREHENSION = 2
MIN_OBJECTIVES = 3


class AuthenticCurriculumTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.data = json.loads(READINGS.read_text(encoding="utf-8"))
        cls.units = cls.data["units"]
        cls.by_id = {unit["unitId"]: unit for unit in cls.units}

    def test_covers_every_curriculum_unit_exactly_once(self):
        self.assertEqual(self.data["version"], 2)
        curriculum = json.loads(CURRICULUM_MAP.read_text(encoding="utf-8"))["units"]
        self.assertEqual(len(self.units), 46)
        self.assertEqual(sorted(self.by_id), sorted(curriculum))
        self.assertEqual(len(self.by_id), len(self.units), "duplicate unitId")

    def test_every_source_is_complete_and_https(self):
        for unit in self.units:
            for role in ("primary", "fallback"):
                source = unit[role]
                with self.subTest(unit=unit["unitId"], role=role):
                    self.assertEqual(urlparse(source["url"]).scheme, "https")
                    self.assertTrue(source["title"].strip())
                    self.assertTrue(source["publisher"].strip())
                    self.assertTrue(source["publishedAt"].strip())

    def test_no_two_units_share_a_primary_source(self):
        urls = [unit["primary"]["url"] for unit in self.units]
        duplicates = {url for url in urls if urls.count(url) > 1}
        self.assertEqual(duplicates, set())

    def test_every_unit_is_a_verified_anchor_with_attribution(self):
        for unit in self.units:
            with self.subTest(unit=unit["unitId"]):
                self.assertEqual(unit["availability"], "verified")
                self.assertTrue(unit["verifiedAt"].strip())
                self.assertTrue(unit["summaryDe"].strip())

    def test_objectives_are_source_specific(self):
        for unit in self.units:
            objectives = unit["objectives"]
            with self.subTest(unit=unit["unitId"]):
                self.assertGreaterEqual(len(objectives), MIN_OBJECTIVES)
                self.assertTrue(all(o.strip() for o in objectives))
                self.assertTrue(
                    any(unit["primary"]["publisher"] in o for o in objectives),
                    "no objective names the unit's own publisher",
                )
                for item in unit["vocabulary"][:2]:
                    self.assertTrue(
                        any(item["expression"] in o for o in objectives),
                        f"no objective quotes {item['expression']!r}",
                    )

    def test_vocabulary_is_contextualised_in_the_source(self):
        for unit in self.units:
            vocabulary = unit["vocabulary"]
            with self.subTest(unit=unit["unitId"]):
                self.assertGreaterEqual(len(vocabulary), MIN_VOCABULARY)
                for item in vocabulary:
                    self.assertTrue(item["expression"].strip())
                    self.assertTrue(item["contextSentenceDe"].strip())
                    self.assertTrue(item["meaningDe"].strip())

    def test_grammar_patterns_carry_an_example(self):
        for unit in self.units:
            patterns = unit["grammarPatterns"]
            with self.subTest(unit=unit["unitId"]):
                self.assertGreaterEqual(len(patterns), MIN_GRAMMAR_PATTERNS)
                for pattern in patterns:
                    self.assertTrue(pattern["pattern"].strip())
                    self.assertTrue(pattern["exampleDe"].strip())

    def test_comprehension_has_answerable_items(self):
        for unit in self.units:
            items = unit["comprehension"]
            with self.subTest(unit=unit["unitId"]):
                self.assertGreaterEqual(len(items), MIN_COMPREHENSION)
                for item in items:
                    self.assertTrue(item["question"].strip())
                    self.assertGreaterEqual(len(item["options"]), 2)
                    self.assertTrue(0 <= item["correctIndex"] < len(item["options"]))
                    self.assertTrue(item["explanationDe"].strip())

    def test_production_prompts_exist(self):
        for unit in self.units:
            with self.subTest(unit=unit["unitId"]):
                self.assertTrue(unit["speakingPromptDe"].strip())
                self.assertTrue(unit["writingPromptDe"].strip())


if __name__ == "__main__":
    unittest.main()
