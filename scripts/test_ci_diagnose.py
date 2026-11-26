import importlib.util
import tempfile
import unittest
from pathlib import Path

MODULE_PATH = Path(__file__).with_name("ci_diagnose.py")
spec = importlib.util.spec_from_file_location("ci_diagnose", MODULE_PATH)
diag = importlib.util.module_from_spec(spec)
spec.loader.exec_module(diag)

class DiagnoseTests(unittest.TestCase):
    def test_classifies_dependency_failure(self):
        self.assertIn("dependency_or_network", diag.classify("UnknownHostException: maven host"))

    def test_unclassified_when_no_evidence(self):
        self.assertEqual(["unclassified"], diag.classify("Gradle task started"))

    def test_reads_junit_failures_and_counts(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "results.xml"
            path.write_text('<testsuite tests="2" failures="1" errors="0" skipped="0"><testcase classname="X" name="broken"><failure message="expected true">stack</failure></testcase><testcase name="ok"/></testsuite>')
            result = diag.parse_junit([path])
            self.assertEqual(2, result["totals"]["tests"])
            self.assertEqual("broken", result["failures"][0]["test"])
            self.assertEqual("expected true", result["failures"][0]["message"])

    def test_extracts_gradle_attempt_timing(self):
        report = diag.build_report("Gradle attempt 2 completed in 83s (exit 1)", {"totals": {}, "failures": []}, "sha", "CI")
        self.assertEqual([{"attempt": 2, "seconds": 83, "exit_code": 1}], report["gradle_attempt_durations"])

    def test_report_and_markdown_are_explicit_about_limits(self):
        junit = {"totals": {"tests": 1, "failures": 1, "errors": 0, "skipped": 0},
                  "failures": [{"class_name": "Example", "test": "fails", "message": "bad", "details": "trace"}]}
        report = diag.build_report("Assertion failed", junit, "sha", "CI")
        md = diag.render(report)
        self.assertIn("test_report_failures", report["categories"])
        self.assertIn("Example.fails", md)
        self.assertIn("not verified root-cause analysis", md)
        self.assertIn("Never delete", md)

if __name__ == "__main__":
    unittest.main()
