import importlib.util, pathlib, unittest
spec=importlib.util.spec_from_file_location("ai_repair",pathlib.Path(__file__).with_name("ai_repair.py"))
agent=importlib.util.module_from_spec(spec);spec.loader.exec_module(agent)

class RepairPatchSafetyTests(unittest.TestCase):
    def patch(self,path,body="+# harmless"):
        return f"diff --git a/{path} b/{path}\n--- a/{path}\n+++ b/{path}\n@@ -1 +1 @@\n-old\n{body}\n"

    def test_allows_app_source_and_tests(self):
        combined=self.patch("app/src/main/X.kt")+self.patch("app/src/test/XTest.kt")
        self.assertEqual(["app/src/main/X.kt","app/src/test/XTest.kt"],agent.validate_patch(combined))
        self.assertEqual(["app/src/test/XTest.kt"],agent.validate_patch(self.patch("app/src/test/XTest.kt")))


    def test_rejects_production_without_regression_test(self):
        with self.assertRaises(ValueError):agent.validate_patch(self.patch("app/src/main/X.kt"))

    def test_rejects_workflow_paths(self):
        with self.assertRaises(ValueError):agent.validate_patch(self.patch(".github/workflows/ci.yml"))

    def test_rejects_path_traversal(self):
        with self.assertRaises(ValueError):agent.validate_patch(self.patch("app/src/../../secret"))


    def test_rejects_self_modification(self):
        with self.assertRaises(ValueError):agent.validate_patch(self.patch("scripts/ai_repair.py"))


    def test_rejects_ci_and_build_config_changes(self):
        for p in ("scripts/ci-gradle-retry.sh","app/build.gradle.kts",".github/workflows/ci.yml"):
            with self.assertRaises(ValueError):agent.validate_patch(self.patch(p))

    def test_rejects_test_assertion_removal(self):
        p="diff --git a/app/src/test/XTest.kt b/app/src/test/XTest.kt\n--- a/app/src/test/XTest.kt\n+++ b/app/src/test/XTest.kt\n@@ -1 +1 @@\n-assertEquals(1, actual)\n+# removed\n"
        with self.assertRaises(ValueError):agent.validate_patch(p)

    def test_rejects_deletion_and_symlink(self):
        p=self.patch("app/src/main/X.kt").replace("diff --git","deleted file mode 100644\ndiff --git",1)
        with self.assertRaises(ValueError):agent.validate_patch(p)
        p=self.patch("app/src/main/X.kt").replace("diff --git","new file mode 120000\ndiff --git",1)
        with self.assertRaises(ValueError):agent.validate_patch(p)

if __name__=="__main__":
    unittest.main()
