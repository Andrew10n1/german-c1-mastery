import sys
import tempfile
import unittest
from pathlib import Path

# The self-hosted runner's portable (embeddable) Python does not add the
# script's directory to sys.path (30 Nov 2026, Instinct): import the sibling
# module explicitly, like test_ai_repair.py does via importlib.
sys.path.insert(0, str(Path(__file__).resolve().parent))

from PIL import Image

from visual_regression import compare_directories, compare_pair, update_baselines


class VisualRegressionTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        self.baselines = self.root / "baselines"
        self.actual = self.root / "actual"
        self.baselines.mkdir()
        self.actual.mkdir()

    def tearDown(self):
        self.temp.cleanup()

    def image(self, path: Path, color=(20, 30, 40, 255), size=(8, 8)):
        path.parent.mkdir(parents=True, exist_ok=True)
        Image.new("RGBA", size, color).save(path)

    def test_identical_image_passes(self):
        base = self.baselines / "home.png"
        actual = self.actual / "home.png"
        self.image(base)
        self.image(actual)
        result = compare_pair(base, actual)
        self.assertEqual("pass", result["status"])
        self.assertEqual(0, result["changed_pixels"])

    def test_small_pixel_drift_within_tolerance_passes(self):
        base = self.baselines / "home.png"
        actual = self.actual / "home.png"
        self.image(base, color=(20, 30, 40, 255))
        self.image(actual, color=(22, 30, 40, 255))
        self.assertEqual("pass", compare_pair(base, actual)["status"])

    def test_large_pixel_drift_fails(self):
        base = self.baselines / "home.png"
        actual = self.actual / "home.png"
        self.image(base, color=(0, 0, 0, 255))
        self.image(actual, color=(255, 255, 255, 255))
        self.assertEqual("pixel_drift", compare_pair(base, actual)["status"])

    def test_dimension_change_fails(self):
        base = self.baselines / "home.png"
        actual = self.actual / "home.png"
        self.image(base, size=(8, 8))
        self.image(actual, size=(9, 8))
        self.assertEqual("dimension_mismatch", compare_pair(base, actual)["status"])

    def test_directory_gate_rejects_missing_and_unexpected_images(self):
        self.image(self.baselines / "home.png")
        self.image(self.baselines / "coach.png")
        self.image(self.actual / "home.png")
        self.image(self.actual / "new-screen.png")
        report = compare_directories(self.baselines, self.actual)
        self.assertFalse(report["passed"])
        self.assertEqual(["coach.png"], report["missing_actual"])
        self.assertEqual(["new-screen.png"], report["unexpected_actual"])

    def test_directory_gate_requires_a_reviewed_baseline(self):
        self.image(self.actual / "home.png")
        with self.assertRaisesRegex(ValueError, "No reviewed PNG baselines"):
            compare_directories(self.baselines, self.actual)

    def test_explicit_baseline_update_copies_actual_pngs(self):
        self.image(self.actual / "nested" / "home.png")
        count = update_baselines(self.actual, self.baselines)
        self.assertEqual(1, count)
        self.assertTrue((self.baselines / "nested" / "home.png").is_file())


if __name__ == "__main__":
    unittest.main()
