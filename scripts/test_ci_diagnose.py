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

    def test_classifies_r8_missing_classes(self):
        log = "Missing classes detected while running R8: androidx.arch.core.executor.ArchTaskExecutor"
        self.assertIn("r8_or_minify", diag.classify(log))

    def test_classifies_minify_benchmark_task_failure(self):
        log = "Task :macrobenchmark:minifyBenchmarkWithR8 FAILED"
        self.assertIn("r8_or_minify", diag.classify(log))

    def test_reads_junit_failures_skips_and_counts(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "results.xml"
            path.write_text(
                '<testsuite tests="3" failures="1" errors="0" skipped="1">'
                '<testcase classname="X" name="broken"><failure message="expected true">stack</failure></testcase>'
                '<testcase classname="Y" name="environmentOnly"><skipped message="screenshot workflow only"/></testcase>'
                '<testcase name="ok"/>'
                '</testsuite>'
            )
            result = diag.parse_junit([path])
            self.assertEqual(3, result["totals"]["tests"])
            self.assertEqual(1, result["totals"]["skipped"])
            self.assertEqual("broken", result["failures"][0]["test"])
            self.assertEqual("expected true", result["failures"][0]["message"])
            self.assertEqual("environmentOnly", result["skipped_cases"][0]["test"])
            self.assertEqual("screenshot workflow only", result["skipped_cases"][0]["reason"])

    def test_report_lists_skipped_tests_as_not_passed(self):
        report = diag.build_report(
            "",
            {
                "totals": {"tests": 1, "failures": 0, "errors": 0, "skipped": 1},
                "failures": [],
                "skipped_cases": [{
                    "file": "TEST-X.xml",
                    "class_name": "X",
                    "test": "environmentOnly",
                    "reason": "requires BEAT_SCREENSHOTS"
                }]
            },
            "sha",
            "CI"
        )
        md = diag.render(report)
        self.assertIn("Skipped test cases (not counted as passed)", md)
        self.assertIn("X.environmentOnly", md)
        self.assertIn("requires BEAT_SCREENSHOTS", md)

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
