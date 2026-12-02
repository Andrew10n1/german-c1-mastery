#!/usr/bin/env python3
"""Regression tests for the Android CI changed-path full-gate selector."""

import re
import unittest
from pathlib import Path


ROOT = Path(__file__).resolve().parent.parent
WORKFLOW = ROOT / ".github" / "workflows" / "ci.yml"


class ChangedModuleRoutingTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        workflow = WORKFLOW.read_text(encoding="utf-8")
        match = re.search(r"grep -qE '([^']+)'", workflow)
        if match is None:
            raise AssertionError("Could not find the full-gate path selector in ci.yml")
        cls.full_gate_pattern = re.compile(match.group(1))

    def test_workflow_edits_do_not_force_the_full_module_gate(self):
        self.assertIsNone(self.full_gate_pattern.search(".github/workflows/ci.yml"))

    def test_build_logic_edits_still_force_the_full_module_gate(self):
        build_logic_paths = (
            "build.gradle.kts",
            "settings.gradle.kts",
            "app/build.gradle.kts",
            "gradle.properties",
            "gradle/libs.versions.toml",
            "buildSrc/src/main/kotlin/Build.kt",
            "build-logic/convention/build.gradle.kts",
            "gradlew",
        )
        for path in build_logic_paths:
            with self.subTest(path=path):
                self.assertIsNotNone(self.full_gate_pattern.search(path))

    def test_gradle_retry_and_benchmark_changes_still_force_the_full_gate(self):
        for path in (
            "scripts/ci-gradle-retry.sh",
            "tools/release/check.py",
            "macrobenchmark/build.gradle.kts",
        ):
            with self.subTest(path=path):
                self.assertIsNotNone(self.full_gate_pattern.search(path))

    def test_non_build_ci_script_changes_do_not_force_the_full_gate(self):
        for path in ("scripts/ci_diagnose.py", "scripts/test_ci_changed_module_routing.py"):
            with self.subTest(path=path):
                self.assertIsNone(self.full_gate_pattern.search(path))

    def test_ui_module_changes_keep_app_integration_tasks(self):
        workflow = WORKFLOW.read_text(encoding="utf-8")
        self.assertIn(
            "ui-components|ui-visual-learning) tasks=\"$tasks :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin\"",
            workflow,
        )

    def test_ui_media_changes_run_media_unit_tests_and_app_integration(self):
        workflow = WORKFLOW.read_text(encoding="utf-8")
        self.assertIn(
            "ui-media) tasks=\"$tasks :ui-media:testDebugUnitTest :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin\"",
            workflow,
        )

    def test_pull_request_routing_uses_the_full_event_time_base_diff(self):
        workflow = WORKFLOW.read_text(encoding="utf-8")
        self.assertIn('if [ "${{ github.event_name }}" = "pull_request" ]; then', workflow)
        self.assertIn('base="${{ github.event.pull_request.base.sha }}"', workflow)
        self.assertIn('base="${{ github.event.before }}"', workflow)
        self.assertIn('git diff --name-only "$base" HEAD', workflow)
        self.assertIn('git diff --name-only HEAD~1 HEAD', workflow)


if __name__ == "__main__":
    unittest.main()
