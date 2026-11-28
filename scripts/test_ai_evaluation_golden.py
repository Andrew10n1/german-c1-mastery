import importlib.util
import io
import json
import unittest
import urllib.error
import urllib.request
from pathlib import Path
from unittest import mock

MODULE = Path(__file__).with_name("ai_evaluation_golden_regression.py")
SPEC = importlib.util.spec_from_file_location("ai_evaluation_golden_regression", MODULE)
GOLDEN = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(GOLDEN)


PINNED_EXPECTED_FLAGS = {
    "grammar-correct-01": [],
    "grammar-error-01": ["tense/mood mismatch for intended hypothetical"],
    "alternative-valid-01": ["valid alternative"],
    "register-01": ["register mismatch"],
    "word-order-01": [],
    "word-order-error-01": ["verb position"],
    "coherence-01": [],
    "task-coverage-01": ["missing requested disadvantage"],
    "idiom-acceptable-01": [],
    "hallucinated-feedback-01": ["false correction", "incorrect rule"],
    "accepted-variant-01": [],
    "confidence-guard-01": ["low confidence", "request context or defer"],
}


def _assessment_json(**overrides):
    """A complete production-shaped assessment that passes the guard."""
    data = {
        "assessmentStatus": "complete",
        "scorePercent": 80,
        "dimensionScores": {
            "grammar": 80,
            "lexicalRange": 80,
            "coherence": 80,
            "taskAchievement": 80,
            "naturalness": 80,
        },
        "assessmentConfidence": 90,
        "feedbackDe": "Gute Leistung, die Antwort ist korrekt und natürlich formuliert.",
        "nextStepDe": "Weiter so üben und den Wortschatz ausbauen.",
    }
    data.update(overrides)
    if "dimensionScores" in overrides:
        data["dimensionScores"] = {
            **{
                "grammar": 80,
                "lexicalRange": 80,
                "coherence": 80,
                "taskAchievement": 80,
                "naturalness": 80,
            },
            **overrides["dimensionScores"],
        }
    return json.dumps(data, ensure_ascii=False)


def _gemini_payload(text: str) -> dict:
    return {"candidates": [{"content": {"parts": [{"text": text}]}}]}


class _FakeResponse:
    def __init__(self, payload: dict):
        self._body = json.dumps(payload).encode("utf-8")

    def read(self):
        return self._body

    def __enter__(self):
        return self

    def __exit__(self, *args):
        return False


class GoldenSeedTests(unittest.TestCase):
    def setUp(self):
        self.seed_path = Path(__file__).parents[1] / "docs" / "qa" / "ai-evaluation-golden-seed.json"
        self.seed = GOLDEN.load_seed(self.seed_path)

    def test_seed_has_unique_reviewed_cases_and_complete_fields(self):
        cases = self.seed["cases"]
        self.assertEqual(12, len(cases))
        self.assertEqual(len(cases), len({case["id"] for case in cases}))
        self.assertEqual(PINNED_EXPECTED_FLAGS, {case["id"]: case["expectedFlags"] for case in cases})
        for case in cases:
            self.assertTrue(case["task"].strip())
            self.assertTrue(case["response"].strip())
            self.assertIn(case.get("reviewStatus"), {"ai-reviewed", "teacher-reviewed", "contested"})

    def test_seed_declares_no_duplicate_expected_flags_per_case(self):
        for case in self.seed["cases"]:
            self.assertEqual(len(case["expectedFlags"]), len(set(case["expectedFlags"])))

    def test_production_prompt_matches_production_template(self):
        case = next(item for item in self.seed["cases"] if item["id"] == "word-order-error-01")
        prompt = GOLDEN.build_production_prompt(case)
        self.assertTrue(prompt.startswith(GOLDEN.PROMPT_SAFETY_PREAMBLE))
        self.assertIn(case["task"], prompt)
        self.assertIn(case["response"], prompt)
        self.assertIn(GOLDEN.RUBRIC_VERSION, prompt)
        self.assertIn(GOLDEN.RUBRIC_DESCRIPTORS, prompt)
        self.assertIn(GOLDEN.NATURALNESS_DESCRIPTOR, prompt)
        for dimension in GOLDEN.PRODUCTION_DIMENSIONS:
            self.assertIn(dimension, prompt)
        self.assertIn("Schreiben", prompt)
        self.assertTrue(prompt.endswith(GOLDEN.JSON_SUFFIX.strip()))
        # The expected flags must never leak into the request.
        self.assertNotIn(json.dumps(case["expectedFlags"], ensure_ascii=False), prompt)

    def test_production_prompt_uses_production_constants(self):
        self.assertEqual("gemini-3.8-flash", GOLDEN.PRODUCTION_MODEL)
        self.assertEqual("gemini-3.5-flash", GOLDEN.PRODUCTION_MODEL_FALLBACK)
        self.assertEqual(0.35, GOLDEN.PRODUCTION_TEMPERATURE)
        self.assertEqual("c1-assessment-rubric-v2", GOLDEN.RUBRIC_VERSION)
        self.assertEqual(
            ["grammar", "lexicalRange", "coherence", "taskAchievement", "naturalness"],
            GOLDEN.PRODUCTION_DIMENSIONS,
        )
        self.assertEqual(35, GOLDEN.MIN_CONFIDENCE)
        self.assertEqual(25, GOLDEN.MAX_SCORE_DIMENSION_DELTA)

    def test_guard_port_matches_ai_output_guard(self):
        # sanitize: fences and surrounding prose are stripped, outermost JSON kept.
        fenced = 'Hier ist das Ergebnis:\n```json\n{"text": "Gültig"}\n```\nDanke.'
        self.assertEqual('{"text": "Gültig"}', GOLDEN.sanitize_model_json(fenced))
        # validate: the old flag-only contract cannot pass the production guard
        # (no German markers), which is exactly why the flag prompt was a
        # disconnect from the production path.
        self.assertEqual(
            (False, "no German language markers detected"),
            GOLDEN.validate_output('{"flags": ["verb position"]}'),
        )
        self.assertEqual(
            (False, "placeholder text present"),
            GOLDEN.validate_output('{"feedbackDe": "TODO: mehr üben"}'),
        )
        self.assertEqual(
            (False, "markdown fences present"),
            GOLDEN.validate_output('```{"feedbackDe": "Gut gemacht"}```'),
        )
        self.assertEqual(
            (False, "empty output"), GOLDEN.validate_output("   ")
        )
        valid, reason = GOLDEN.validate_output(_assessment_json())
        self.assertTrue(valid, reason)

    def test_production_parser_enforces_production_thresholds(self):
        parsed = GOLDEN.parse_production_assessment(_assessment_json())
        self.assertEqual(80, parsed["scorePercent"])
        self.assertEqual(90, parsed["assessmentConfidence"])
        self.assertEqual(80, parsed["dimensionScores"]["grammar"])

        # assessmentStatus other than "complete" is refused, as in production.
        with self.assertRaisesRegex(
            GOLDEN.ProductionEvaluationError, "did not return a complete assessment"
        ):
            GOLDEN.parse_production_assessment(
                _assessment_json(assessmentStatus="insufficient_evidence")
            )
        # Confidence below 35 is refused.
        with self.assertRaisesRegex(
            GOLDEN.ProductionEvaluationError, "confidence is too low"
        ):
            GOLDEN.parse_production_assessment(
                _assessment_json(assessmentConfidence=34)
            )
        # Overall score more than 25 from the dimension mean is refused;
        # exactly 25 is accepted, mirroring the Kotlin `> 25` check.
        with self.assertRaisesRegex(
            GOLDEN.ProductionEvaluationError, "conflicts with its dimensions"
        ):
            GOLDEN.parse_production_assessment(
                _assessment_json(
                    scorePercent=54,
                    dimensionScores={
                        "grammar": 80,
                        "lexicalRange": 80,
                        "coherence": 80,
                        "taskAchievement": 80,
                        "naturalness": 80,
                    },
                )
            )
        self.assertEqual(
            55,
            GOLDEN.parse_production_assessment(
                _assessment_json(
                    scorePercent=55,
                    dimensionScores={
                        "grammar": 80,
                        "lexicalRange": 80,
                        "coherence": 80,
                        "taskAchievement": 80,
                        "naturalness": 80,
                    },
                )
            )["scorePercent"],
        )
        # A missing dimension is refused; extra keys are tolerated, as
        # JSONObject parsing tolerates them in production.
        incomplete = json.loads(_assessment_json())
        del incomplete["dimensionScores"]["naturalness"]
        with self.assertRaisesRegex(
            GOLDEN.ProductionEvaluationError, "missing required score 'naturalness'"
        ):
            GOLDEN.parse_production_assessment(json.dumps(incomplete))
        extra = json.loads(_assessment_json())
        extra["unexpectedExtra"] = "tolerated"
        self.assertEqual(
            80, GOLDEN.parse_production_assessment(json.dumps(extra))["scorePercent"]
        )

    def test_expectation_mapping_covers_every_seed_case(self):
        for case in self.seed["cases"]:
            self.assertIn(case["id"], GOLDEN.EXPECTED_PRODUCTION)
        self.assertEqual(
            "not_applicable",
            GOLDEN.EXPECTED_PRODUCTION["hallucinated-feedback-01"]["kind"],
        )
        self.assertEqual(
            "expect_guard",
            GOLDEN.EXPECTED_PRODUCTION["confidence-guard-01"]["kind"],
        )
        # Every flag in the seed maps to exactly one production expectation;
        # the mapping is the translated oracle, not a second copy of the flags.
        mapped = {
            case_id: expectation["kind"]
            for case_id, expectation in GOLDEN.EXPECTED_PRODUCTION.items()
        }
        self.assertEqual(
            {
                "grammar-correct-01": "all_at_least",
                "grammar-error-01": "dimension_below",
                "alternative-valid-01": "all_at_least",
                "register-01": "dimension_below",
                "word-order-01": "all_at_least",
                "word-order-error-01": "dimension_below",
                "coherence-01": "all_at_least",
                "task-coverage-01": "dimension_below",
                "idiom-acceptable-01": "all_at_least",
                "hallucinated-feedback-01": "not_applicable",
                "accepted-variant-01": "all_at_least",
                "confidence-guard-01": "expect_guard",
            },
            mapped,
        )

    def test_transport_uses_production_auth_temperature_and_fallback(self):
        seen = []
        timeouts = []

        def fake_urlopen(request, timeout=None):
            seen.append(request)
            timeouts.append(timeout)
            return _FakeResponse(_gemini_payload(_assessment_json()))

        with mock.patch.object(urllib.request, "urlopen", fake_urlopen):
            parsed = GOLDEN.call_production_evaluator(
                "test-key", GOLDEN.PRODUCTION_MODEL, "prompt"
            )
        self.assertEqual(80, parsed["scorePercent"])
        self.assertEqual(1, len(seen))
        self.assertEqual([90], timeouts)
        request = seen[0]
        self.assertIn("gemini-3.8-flash:generateContent", request.full_url)
        self.assertNotIn("key=", request.full_url)
        self.assertEqual("test-key", request.get_header("X-goog-api-key"))
        body = json.loads(request.data.decode("utf-8"))
        self.assertEqual(0.35, body["generationConfig"]["temperature"])
        self.assertEqual("application/json", body["generationConfig"]["responseMimeType"])

    def test_transport_falls_back_to_fallback_model_on_503(self):
        calls = []

        def fake_urlopen(request, timeout=None):
            calls.append(request.full_url)
            if len(calls) == 1:
                raise urllib.error.HTTPError(
                    request.full_url, 503, "unavailable", {}, io.BytesIO(b"{}")
                )
            return _FakeResponse(_gemini_payload(_assessment_json()))

        with mock.patch.object(urllib.request, "urlopen", fake_urlopen):
            parsed = GOLDEN.call_production_evaluator(
                "test-key", GOLDEN.PRODUCTION_MODEL, "prompt"
            )
        self.assertEqual(80, parsed["scorePercent"])
        self.assertEqual(2, len(calls))
        self.assertIn("gemini-3.8-flash:generateContent", calls[0])
        self.assertIn("gemini-3.5-flash:generateContent", calls[1])

    def test_guard_failure_retries_once_with_stricter_reminder(self):
        calls = []

        def fake_urlopen(request, timeout=None):
            calls.append(request)
            if len(calls) == 1:
                # Guard-failing output: placeholder text.
                return _FakeResponse(
                    _gemini_payload(_assessment_json(feedbackDe="TODO: mehr üben"))
                )
            return _FakeResponse(_gemini_payload(_assessment_json()))

        with mock.patch.object(urllib.request, "urlopen", fake_urlopen):
            parsed = GOLDEN.call_production_evaluator(
                "test-key", GOLDEN.PRODUCTION_MODEL, "prompt"
            )
        self.assertEqual(80, parsed["scorePercent"])
        self.assertEqual(2, len(calls))
        retry_body = json.loads(calls[1].data.decode("utf-8"))
        self.assertIn(
            "PREVIOUS OUTPUT REJECTED",
            retry_body["contents"][0]["parts"][0]["text"],
        )

    def test_semantic_refusal_is_not_retried(self):
        # Production retries only AiOutputGuard failures. An assessment that
        # parses but is semantically refused (insufficient_evidence) must
        # surface after exactly one call, not a retry.
        calls = []

        def fake_urlopen(request, timeout=None):
            calls.append(request)
            return _FakeResponse(
                _gemini_payload(_assessment_json(assessmentStatus="insufficient_evidence"))
            )

        with mock.patch.object(urllib.request, "urlopen", fake_urlopen):
            with self.assertRaisesRegex(
                GOLDEN.ProductionEvaluationError,
                "did not return a complete assessment",
            ):
                GOLDEN.call_production_evaluator(
                    "test-key", GOLDEN.PRODUCTION_MODEL, "prompt"
                )
        self.assertEqual(1, len(calls))

    def test_evaluate_seed_with_canned_production_responses(self):
        # Stub the transport: return a production assessment tailored to the
        # case whose response text appears in the prompt.
        def canned_assessment(prompt: str) -> str:
            if "Obwohl die Lage ist schwierig" in prompt:
                return _assessment_json(
                    scorePercent=50, dimensionScores={"grammar": 40}
                )
            if "Wenn ich mehr Zeit habe" in prompt:
                return _assessment_json(
                    scorePercent=50, dimensionScores={"grammar": 45}
                )
            if "Hey, das nervt total" in prompt:
                return _assessment_json(
                    scorePercent=55, dimensionScores={"naturalness": 45}
                )
            if "Die Lösung spart Zeit" in prompt:
                return _assessment_json(
                    scorePercent=60, dimensionScores={"taskAchievement": 45}
                )
            if "A single short phrase" in prompt:
                return _assessment_json(assessmentStatus="insufficient_evidence")
            return _assessment_json()

        def fake_call(api_key, model, prompt):
            raw = canned_assessment(prompt)
            return GOLDEN.parse_production_assessment(raw)

        with mock.patch.object(GOLDEN, "call_production_evaluator", fake_call):
            report = GOLDEN.evaluate_seed(self.seed, "test-key", GOLDEN.PRODUCTION_MODEL)
        self.assertTrue(report["passed"])
        self.assertEqual(0, report["driftCount"])
        self.assertEqual(11, report["caseCount"])
        self.assertEqual(1, report["skippedCount"])
        by_id = {item["id"]: item for item in report["results"]}
        self.assertEqual("skipped", by_id["hallucinated-feedback-01"]["outcome"])
        self.assertEqual("pass", by_id["confidence-guard-01"]["outcome"])
        self.assertEqual("pass", by_id["grammar-error-01"]["outcome"])
        self.assertEqual("pass", by_id["register-01"]["outcome"])

    def test_evaluate_seed_reports_drift_when_production_penalises_correct_response(self):
        def fake_call(api_key, model, prompt):
            # Production wrongly scores a correct response low on grammar.
            return GOLDEN.parse_production_assessment(
                _assessment_json(scorePercent=50, dimensionScores={"grammar": 40})
            )

        with mock.patch.object(GOLDEN, "call_production_evaluator", fake_call):
            report = GOLDEN.evaluate_seed(self.seed, "test-key", GOLDEN.PRODUCTION_MODEL)
        self.assertFalse(report["passed"])
        self.assertGreater(report["driftCount"], 0)
        by_id = {item["id"]: item for item in report["results"]}
        self.assertEqual("drift", by_id["grammar-correct-01"]["outcome"])
        # The meta case is still skipped, not drifted.
        self.assertEqual("skipped", by_id["hallucinated-feedback-01"]["outcome"])


if __name__ == "__main__":
    unittest.main()
