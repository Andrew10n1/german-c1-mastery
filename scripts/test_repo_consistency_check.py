"""Tests for scripts/repo_consistency_check.py (worker F, 28 Nov 2026).

Follows the scripts/test_editorial_check.py pattern: plain unittest, a
temporary repo tree per test, the module imported directly. The script
reports pre-existing conditions as warnings and still exits 0 — the tests
pin that contract, not just the happy path.
"""

import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

import repo_consistency_check


def make_tree(tmp: str, files: dict[str, str]) -> Path:
    root = Path(tmp)
    for rel, text in files.items():
        path = root / rel
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8")
    return root


class RepoConsistencyCheckTest(unittest.TestCase):
    def test_license_citation_present_is_ok(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "LICENSE": "See `app/src/main/res/raw/CREDITS.md`.\n",
                "app/src/main/res/raw/CREDITS.md": "# Credits\n",
            })
            warnings: list = []
            cited = repo_consistency_check.check_license(root, warnings)
            self.assertEqual(cited, ["app/src/main/res/raw/CREDITS.md"])
            self.assertEqual(warnings, [])

    def test_license_bare_path_citation_is_caught(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                # No backticks around the path, as in the real LICENSE line:
                # "Fonts and image sources — see app/src/main/res/raw/CREDITS.md …"
                "LICENSE": "Fonts and image sources — see app/src/main/res/raw/CREDITS.md (Pixabay photos).\n",
                "app/src/main/res/raw/CREDITS.md": "# Credits\n",
            })
            warnings: list = []
            cited = repo_consistency_check.check_license(root, warnings)
            self.assertEqual(cited, ["app/src/main/res/raw/CREDITS.md"])
            self.assertEqual(warnings, [])

    def test_license_citation_missing_is_a_warning_naming_the_path(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "LICENSE": (
                    "whisper.cpp (app/src/main/cpp/whisper.cpp) — MIT License, "
                    "see its LICENSE file.\n"
                ),
            })
            warnings: list = []
            cited = repo_consistency_check.check_license(root, warnings)
            self.assertIn("app/src/main/cpp/whisper.cpp", cited)
            self.assertIn("app/src/main/cpp/LICENSE", cited)
            self.assertEqual(len(warnings), 2)
            self.assertTrue(all(w.section == "license" for w in warnings))
            self.assertIn("app/src/main/cpp/whisper.cpp", warnings[0].files)
            self.assertIn("app/src/main/cpp/LICENSE", warnings[1].files)

    def test_raw_file_referenced_by_r_raw_is_ok(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "LICENSE": "MIT\n",
                "app/src/main/res/raw/sfx_confirm.ogg": "",
                "app/src/main/java/com/example/Sound.kt": "val id = R.raw.sfx_confirm\n",
            })
            warnings: list = []
            checked, warned = repo_consistency_check.check_raw(
                root, repo_consistency_check.scan_text_files(root), warnings
            )
            self.assertEqual((checked, warned), (1, 0))
            self.assertEqual(warnings, [])

    def test_raw_file_named_in_credits_is_ok(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "LICENSE": "MIT\n",
                "app/src/main/res/raw/CREDITS.md": "# Credits\n\nsfx_confirm.ogg is used.\n",
                "app/src/main/res/raw/sfx_confirm.ogg": "",
            })
            warnings: list = []
            _, warned = repo_consistency_check.check_raw(
                root, repo_consistency_check.scan_text_files(root), warnings
            )
            # The ogg file itself draws no warning; the one warning is
            # CREDITS.md itself, which cannot vouch for itself (see the
            # test below).
            self.assertEqual(warned, 1)
            self.assertTrue(all(
                "sfx_confirm" not in name
                for warning in warnings for name in warning.files
            ))
            self.assertIn("CREDITS.md", warnings[0].files[0])

    def test_raw_file_unreferenced_is_a_warning(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "LICENSE": "MIT\n",
                "app/src/main/res/raw/orphan.ogg": "",
            })
            warnings: list = []
            _, warned = repo_consistency_check.check_raw(
                root, repo_consistency_check.scan_text_files(root), warnings
            )
            self.assertEqual(warned, 1)
            self.assertEqual(warnings[0].section, "raw")
            self.assertIn("app/src/main/res/raw/orphan.ogg", warnings[0].files)

    def test_credits_file_cannot_vouch_for_itself(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "LICENSE": "MIT\n",
                "app/src/main/res/raw/CREDITS.md": "# Credits\n\nSee app/src/main/res/raw/CREDITS.md.\n",
            })
            warnings: list = []
            _, warned = repo_consistency_check.check_raw(
                root, repo_consistency_check.scan_text_files(root), warnings
            )
            self.assertEqual(warned, 1)
            self.assertIn("CREDITS.md", warnings[0].files[0])

    def test_keep_xml_is_a_known_build_file(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "LICENSE": "MIT\n",
                "app/src/main/res/raw/keep.xml": "<resources/>\n",
            })
            warnings: list = []
            _, warned = repo_consistency_check.check_raw(
                root, repo_consistency_check.scan_text_files(root), warnings
            )
            self.assertEqual(warned, 0)

    def test_drawable_referenced_by_r_drawable_is_ok(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "LICENSE": "MIT\n",
                "app/src/main/res/drawable/hero.jpg": "",
                "app/src/main/java/com/example/Hero.kt": "val id = R.drawable.hero\n",
            })
            warnings: list = []
            checked, warned, _ = repo_consistency_check.check_drawables(
                root, repo_consistency_check.scan_text_files(root), warnings
            )
            self.assertEqual((checked, warned), (1, 0))

    def test_drawable_referenced_by_at_drawable_in_xml_is_ok(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "LICENSE": "MIT\n",
                "app/src/main/res/drawable/icon.xml": "",
                "app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml":
                    '<adaptive-icon><foreground android:drawable="@drawable/icon" /></adaptive-icon>\n',
            })
            warnings: list = []
            _, warned, _ = repo_consistency_check.check_drawables(
                root, repo_consistency_check.scan_text_files(root), warnings
            )
            self.assertEqual(warned, 0)

    def test_drawable_referenced_by_quoted_basename_is_ok(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "LICENSE": "MIT\n",
                "app/src/main/res/drawable-nodpi/unit_s0_profile.webp": "",
                "app/src/main/java/com/example/MainActivity.kt":
                    'fun artUri(name: String) = "android.resource://pkg/drawable/$name"\n'
                    '"s0-profile" to artUri("unit_s0_profile"),\n',
            })
            warnings: list = []
            _, warned, _ = repo_consistency_check.check_drawables(
                root, repo_consistency_check.scan_text_files(root), warnings
            )
            self.assertEqual(warned, 0)

    def test_drawable_covered_by_keep_glob_is_ok(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "LICENSE": "MIT\n",
                "app/src/main/res/drawable-nodpi/chapter_stage3.webp": "",
                "app/src/main/res/raw/keep.xml":
                    '<resources tools:keep="@drawable/chapter_stage*,@drawable/unit_*" />\n',
            })
            warnings: list = []
            _, warned, _ = repo_consistency_check.check_drawables(
                root, repo_consistency_check.scan_text_files(root), warnings
            )
            self.assertEqual(warned, 0)

    def test_drawable_unreferenced_is_a_warning_naming_the_file(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "LICENSE": "MIT\n",
                "app/src/main/res/drawable/orphan.jpg": "",
            })
            warnings: list = []
            _, warned, _ = repo_consistency_check.check_drawables(
                root, repo_consistency_check.scan_text_files(root), warnings
            )
            self.assertEqual(warned, 1)
            self.assertEqual(warnings[0].section, "drawable")
            self.assertIn("app/src/main/res/drawable/orphan.jpg", warnings[0].files)

    def test_allowlisted_drawable_is_known_unused_not_a_warning(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "LICENSE": "MIT\n",
                "app/src/main/res/drawable/legacy.jpg": "",
            })
            with patch.object(
                repo_consistency_check,
                "KNOWN_UNUSED_DRAWABLES",
                {"legacy": "Kept for the old widget; remove with it."},
            ):
                warnings: list = []
                _, warned, known = repo_consistency_check.check_drawables(
                    root, repo_consistency_check.scan_text_files(root), warnings
                )
            self.assertEqual((warned, known), (0, 1))
            self.assertEqual(warnings, [])

    def test_uppercase_resource_name_is_a_warning(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "LICENSE": "MIT\n",
                "app/src/main/res/raw/CREDITS.md": "# Credits\n",
            })
            warnings: list = []
            _, warned = repo_consistency_check.check_resource_names(root, warnings)
            self.assertEqual(warned, 1)
            self.assertEqual(warnings[0].section, "names")
            self.assertIn("app/src/main/res/raw/CREDITS.md", warnings[0].files)

    def test_lowercase_resource_name_is_ok(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "LICENSE": "MIT\n",
                "app/src/main/res/raw/credits.md": "# Credits\n",
                "app/src/main/res/drawable/chapter_stage0.webp": "",
            })
            warnings: list = []
            checked, warned = repo_consistency_check.check_resource_names(root, warnings)
            self.assertEqual((checked, warned), (2, 0))

    def test_main_exits_zero_with_warnings_present(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "LICENSE": "whisper.cpp (app/src/main/cpp/whisper.cpp) — MIT, see its LICENSE file.\n",
                "app/src/main/res/raw/orphan.ogg": "",
                "app/src/main/res/drawable/orphan.jpg": "",
            })
            self.assertEqual(repo_consistency_check.main(["--root", str(root)]), 0)

    def test_main_exits_two_without_a_repo_root(self):
        self.assertEqual(repo_consistency_check.main(["--root", "/definitely/not/a/repo"]), 2)

    def test_quiz_option_contract_accepts_one_exact_count(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                str(repo_consistency_check.QUIZ_SERVICE): (
                    "private const val QUIZ_OPTION_COUNT = 4\n"
                    "if (options.size != QUIZ_OPTION_COUNT || options.any { it.isBlank() }) {\n"
                    "    throw IllegalStateException(\"needs $QUIZ_OPTION_COUNT options\")\n"
                    "}\n"
                ),
                str(repo_consistency_check.QUIZ_ENTITY): (
                    "val option0: String,\nval option1: String,\n"
                    "val option2: String,\nval option3: String,\n"
                ),
            })
            warnings: list = []
            checked, warned = repo_consistency_check.check_quiz_option_contract(root, warnings)
            self.assertEqual((checked, warned), (1, 0))
            self.assertEqual(warnings, [])

    def test_quiz_option_contract_flags_a_range_guard(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                str(repo_consistency_check.QUIZ_SERVICE): (
                    "private const val QUIZ_OPTION_COUNT = 4\n"
                    "if (options.size != QUIZ_OPTION_COUNT || options.any { it.isBlank() }) {}\n"
                    "if (options.size >= QUIZ_OPTION_COUNT) {}\n"
                ),
                str(repo_consistency_check.QUIZ_ENTITY): (
                    "val option0: String,\nval option1: String,\n"
                    "val option2: String,\nval option3: String,\n"
                ),
            })
            warnings: list = []
            checked, warned = repo_consistency_check.check_quiz_option_contract(root, warnings)
            self.assertEqual((checked, warned), (1, 1))
            self.assertIn("range", warnings[0].message)

    def test_quiz_option_contract_flags_a_storage_column_mismatch(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                str(repo_consistency_check.QUIZ_SERVICE): (
                    "private const val QUIZ_OPTION_COUNT = 4\n"
                    "if (options.size != QUIZ_OPTION_COUNT) {}\n"
                ),
                str(repo_consistency_check.QUIZ_ENTITY): (
                    "val option0: String,\nval option1: String,\nval option2: String,\n"
                ),
            })
            warnings: list = []
            checked, warned = repo_consistency_check.check_quiz_option_contract(root, warnings)
            self.assertEqual((checked, warned), (1, 1))
            self.assertIn("3 option column", warnings[0].message)

    def test_real_repo_quiz_option_contract_has_no_drift(self):
        warnings: list = []
        checked, warned = repo_consistency_check.check_quiz_option_contract(
            repo_consistency_check.ROOT, warnings
        )
        self.assertEqual((checked, warned), (1, 0), [w.message for w in warnings])

    def test_source_internal_route_accepts_catalogued_formats(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                str(repo_consistency_check.SOURCES_CATALOG): (
                    '[{"id":"quarks","format":"VISUAL_MAGAZINE","feedUrl":"https://x/feed"},'
                    '{"id":"dw","format":"ARTICLE","feedUrl":"https://x/rss"}]'
                ),
                str(repo_consistency_check.EXPLORE_SCREEN): (
                    "resource.format == GermanResourceFormat.ARTICLE -> onOpenArticle(resource)\n"
                    "resource.format == GermanResourceFormat.VISUAL_MAGAZINE -> onOpenArticle(resource)\n"
                    "resource.format == GermanResourceFormat.PODCAST -> {}\n"
                    "resource.format == GermanResourceFormat.VIDEO -> {}\n"
                    "resource.format == GermanResourceFormat.NEWS_BRIEF -> {}\n"
                    "resource.format == GermanResourceFormat.NEWS_ANALYSIS -> {}\n"
                    "resource.format == GermanResourceFormat.SCIENCE_TALK -> {}\n"
                    "resource.format == GermanResourceFormat.LEARNING_REFERENCE -> {}\n"
                ),
            })
            warnings: list = []
            checked, warned = repo_consistency_check.check_source_internal_route(root, warnings)
            self.assertEqual((checked, warned), (2, 0))
            self.assertEqual(warnings, [])

    def test_source_internal_route_flags_an_unrouted_format(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                str(repo_consistency_check.SOURCES_CATALOG): (
                    '[{"id":"future","format":"AUDIO_DRAMA","feedUrl":"https://x/feed"}]'
                ),
                str(repo_consistency_check.EXPLORE_SCREEN): (
                    "resource.format == GermanResourceFormat.ARTICLE -> onOpenArticle(resource)\n"
                    "resource.format == GermanResourceFormat.VISUAL_MAGAZINE -> onOpenArticle(resource)\n"
                    "resource.format == GermanResourceFormat.PODCAST -> {}\n"
                    "resource.format == GermanResourceFormat.VIDEO -> {}\n"
                    "resource.format == GermanResourceFormat.NEWS_BRIEF -> {}\n"
                    "resource.format == GermanResourceFormat.NEWS_ANALYSIS -> {}\n"
                    "resource.format == GermanResourceFormat.SCIENCE_TALK -> {}\n"
                    "resource.format == GermanResourceFormat.LEARNING_REFERENCE -> {}\n"
                ),
            })
            warnings: list = []
            checked, warned = repo_consistency_check.check_source_internal_route(root, warnings)
            self.assertEqual((checked, warned), (1, 1))
            self.assertIn("AUDIO_DRAMA", warnings[0].message)
            self.assertIn("external browser", warnings[0].message)

    def test_real_repo_source_routing_has_no_gaps(self):
        warnings: list = []
        checked, warned = repo_consistency_check.check_source_internal_route(
            repo_consistency_check.ROOT, warnings
        )
        self.assertGreater(checked, 0)
        self.assertEqual((checked, warned), (checked, 0), [w.message for w in warnings])

    def test_prefer_original_route_kept_is_ok(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                str(repo_consistency_check.NATIVE_ARTICLE_REPOSITORY):
                    'require(!resource.preferOriginal) { "keine textreduzierte Kopie" }\n',
                str(repo_consistency_check.EXPLORE_SCREEN): (
                    "GermanResourceFormat.ARTICLE, GermanResourceFormat.VISUAL_MAGAZINE ->\n"
                    "    if (resource.preferOriginal) ExploreOpenRoute.STUDY_CARD else ExploreOpenRoute.READER\n"
                ),
            })
            warnings: list = []
            checked, warned = repo_consistency_check.check_prefer_original_route(root, warnings)
            self.assertEqual((checked, warned), (1, 0))
            self.assertEqual(warnings, [])

    def test_article_route_without_prefer_original_branch_is_a_warning(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                str(repo_consistency_check.NATIVE_ARTICLE_REPOSITORY):
                    'require(!resource.preferOriginal) { "keine textreduzierte Kopie" }\n',
                # The routing before the fix: every article-like source went to
                # the reader, including the ones the repository refuses.
                str(repo_consistency_check.EXPLORE_SCREEN): (
                    "GermanResourceFormat.ARTICLE, GermanResourceFormat.VISUAL_MAGAZINE ->\n"
                    "    onOpenArticle(resource)\n"
                ),
            })
            warnings: list = []
            checked, warned = repo_consistency_check.check_prefer_original_route(root, warnings)
            self.assertEqual((checked, warned), (1, 1))
            self.assertIn("study card", warnings[0].message)
            self.assertIn("failure state", warnings[0].message)

    def test_missing_prefer_original_guard_is_a_warning(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                str(repo_consistency_check.NATIVE_ARTICLE_REPOSITORY):
                    "suspend fun load(resource: GermanLearningResource) = Unit\n",
                str(repo_consistency_check.EXPLORE_SCREEN): (
                    "if (resource.preferOriginal) ExploreOpenRoute.STUDY_CARD else ExploreOpenRoute.READER\n"
                ),
            })
            warnings: list = []
            checked, warned = repo_consistency_check.check_prefer_original_route(root, warnings)
            self.assertEqual((checked, warned), (1, 1))
            self.assertIn("text-reduced copy", warnings[0].message)

    def test_real_repo_prefer_original_route_is_intact(self):
        warnings: list = []
        checked, warned = repo_consistency_check.check_prefer_original_route(
            repo_consistency_check.ROOT, warnings
        )
        self.assertEqual((checked, warned), (1, 0), [w.message for w in warnings])


if __name__ == "__main__":
    unittest.main()
