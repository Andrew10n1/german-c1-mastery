import json
import unittest
from pathlib import Path
from unittest.mock import patch

import editorial_check


class EditorialCheckTest(unittest.TestCase):
    def test_lexical_check_detects_short_text(self):
        result = editorial_check.lexical_check("Kurz.", {"kurz": 500})
        self.assertEqual(result["wordCount"], 1)
        self.assertLess(result["c1GateScore"], 45)

    def test_lexical_check_scores_c1_text(self):
        text = ("Angesichts der Entwicklung ist jedoch eine differenzierte Betrachtung geboten. " * 20)
        result = editorial_check.lexical_check(text, {})
        self.assertGreater(result["wordCount"], 100)
        self.assertGreater(result["c1Markers"], 0)
        self.assertGreaterEqual(result["c1GateScore"], 30)

    def test_collect_texts_covers_all_units_and_passages(self):
        items = editorial_check.collect_texts()
        ids = {item["id"] for item in items}
        self.assertIn("s0-diagnose:reading", ids)
        self.assertIn("s0-diagnose:grammar", ids)
        self.assertIn("rp_medien_01", ids)
        self.assertGreaterEqual(len(items), 100)

    def test_main_offline_writes_report(self):
        import tempfile
        with tempfile.TemporaryDirectory() as tmp:
            report_path = Path(tmp) / "report.json"
            with patch.object(editorial_check, "collect_texts", return_value=[
                {"id": "unit:reading", "text": "Angesichts der Lage ist jedoch eine Prüfung nötig. " * 30}
            ]), patch.object(editorial_check, "FREQ", report_path), \
                    patch.object(editorial_check, "REPORT", report_path):
                # FREQ must contain a JSON dict; write one.
                report_path.write_text('{"ranks": {}}', encoding="utf-8")
                code = editorial_check.main(["--max-items", "1"])
            self.assertEqual(code, 0)
            self.assertTrue(report_path.exists())


if __name__ == "__main__":
    unittest.main()
