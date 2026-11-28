import importlib.util
import json
import unittest
from pathlib import Path

MODULE = Path(__file__).with_name("ai_evaluation_golden_regression.py")
SPEC = importlib.util.spec_from_file_location("ai_evaluation_golden_regression", MODULE)
GOLDEN = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(GOLDEN)


class GoldenSeedTests(unittest.TestCase):
    def setUp(self):
        self.seed_path = Path(__file__).parents[1] / "docs" / "qa" / "ai-evaluation-golden-seed.json"
        self.seed = GOLDEN.load_seed(self.seed_path)

    def test_seed_has_unique_reviewed_cases_and_complete_fields(self):
        cases = self.seed["cases"]
        self.assertEqual(12, len(cases))
        self.assertEqual(len(cases), len({case["id"] for case in cases}))
        for case in cases:
            self.assertTrue(case["task"].strip())
            self.assertTrue(case["response"].strip())
            self.assertIn(case.get("reviewStatus"), {"ai-reviewed", "teacher-reviewed", "contested"})

    def test_prompt_does_not_leak_current_case_expected_flags(self):
        case = next(item for item in self.seed["cases"] if item["id"] == "word-order-error-01")
        allowed = sorted({flag for item in self.seed["cases"] for flag in item["expectedFlags"]})
        prompt = GOLDEN.build_prompt(case, allowed)
        self.assertIn(case["task"], prompt)
        self.assertIn(case["response"], prompt)
        self.assertNotIn(json.dumps(case["expectedFlags"], ensure_ascii=False), prompt)

    def test_response_parser_requires_exact_json_contract(self):
        good = {"candidates": [{"content": {"parts": [{"text": '{"flags":["verb position"]}'}]}}]}
        self.assertEqual(["verb position"], GOLDEN.extract_flags(good))
        duplicate = {"candidates": [{"content": {"parts": [{"text": '{"flags":["verb position","verb position"]}'}]}}]}
        with self.assertRaisesRegex(ValueError, "duplicate"):
            GOLDEN.extract_flags(duplicate)

    def test_seed_declares_no_duplicate_expected_flags_per_case(self):
        for case in self.seed["cases"]:
            self.assertEqual(len(case["expectedFlags"]), len(set(case["expectedFlags"])))


if __name__ == "__main__":
    unittest.main()
