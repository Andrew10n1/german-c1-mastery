import os, sys, unittest
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import clip_logic as L


class ClipLogicTest(unittest.TestCase):
    def test_windows_skip_intro_and_outro(self):
        w = L.windows(3600, 240, 2)
        self.assertEqual(len(w), 2)
        self.assertGreaterEqual(w[0], 3600 * 0.12 - 1)
        self.assertLessEqual(w[1] + 240, 3600 * 0.92 + 1)

    def test_windows_short_episode(self):
        self.assertEqual(L.windows(200, 240, 2), [])
        self.assertEqual(L.windows(None, 240, 2), [30])

    def test_duration(self):
        self.assertEqual(L.parse_duration("01:02:03"), 3723)
        self.assertEqual(L.parse_duration("95"), 95)
        self.assertIsNone(L.parse_duration("x"))

    def test_cues_group_and_offset(self):
        words = [{"w": " Ja", "s": 0.0, "e": 0.3, "p": 0.9}, {"w": " also", "s": 0.3, "e": 0.6, "p": 0.8},
                 {"w": " halt.", "s": 0.6, "e": 0.9, "p": 0.7}, {"w": " Und", "s": 2.5, "e": 2.7, "p": 0.95}]
        cues = L.build_cues(words, 60_000)
        self.assertEqual(len(cues), 2)
        self.assertEqual(cues[0]["t"], "Ja also halt.")
        self.assertEqual(cues[0]["s"], 60_000)
        self.assertEqual(cues[1]["s"], 62_500)
        self.assertAlmostEqual(cues[0]["m"], 0.7)

    def test_stats(self):
        cues = [{"t": "Ja das ist halt so", "s": 0, "e": 1500, "c": 0.9}]
        s = L.speech_stats(cues)
        self.assertEqual(s["words"], 5)
        self.assertEqual(s["wpm"], 200)
        self.assertGreater(s["informalPerMin"], 0)

    def test_accept(self):
        cues = [{"t": "x " * 10, "s": 0, "e": 200_000, "c": 0.9}]
        self.assertEqual(L.accept({"words": 500, "confidence": 0.9}, 240_000, cues, 0.5), "language")
        self.assertIsNone(L.accept({"words": 500, "confidence": 0.9}, 240_000, cues, 0.99))
        self.assertEqual(L.accept({"words": 50, "confidence": 0.9}, 240_000, cues, 0.99), "few-words")


if __name__ == "__main__":
    unittest.main()
