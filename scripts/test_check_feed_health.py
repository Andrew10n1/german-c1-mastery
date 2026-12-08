#!/usr/bin/env python3
"""Offline tests for check_feed_health (canned RSS, no network).
Run: python3 scripts/test_check_feed_health.py"""
import sys
import unittest
from datetime import datetime, timezone
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import check_feed_health as c  # noqa: E402

NOW = datetime(2026, 12, 8, tzinfo=timezone.utc)


def rss(items):
    return ("<?xml version='1.0'?><rss version='2.0'><channel><title>t</title>" + items
            + "</channel></rss>").encode()


def item(date, url):
    return (f"<item><title>x</title><pubDate>{date}</pubDate>"
            f"<enclosure url='{url}' type='audio/mpeg'/></item>")


class T(unittest.TestCase):
    def test_parse_specs(self):
        kt = '''PodcastFeedSpec(id = "a", name = "A", categoryDe = "x", rssUrl = "https://a/f.xml", websiteUrl = "https://w"),
        PodcastFeedSpec(
            id = "b", name = "B",
            rssUrl = "https://b/f.xml",  // comment
            websiteUrl = "https://w2", video = true
        )'''
        self.assertEqual(c.parse_specs(kt), [("a", "https://a/f.xml"), ("b", "https://b/f.xml")])

    def test_fresh_https(self):
        r = c.analyze_rss(rss(item("Wed, 02 Dec 2026 10:00:00 +0000", "https://m/e.mp3")), NOW)
        self.assertTrue(r["valid_rss"])
        self.assertTrue(r["https_enclosure"])
        self.assertEqual(r["newest_age_days"], 5)
        self.assertEqual(c.classify(200, r), [])

    def test_stale(self):
        r = c.analyze_rss(rss(item("Tue, 01 Jul 2025 10:00:00 +0000", "https://m/e.mp3")), NOW)
        self.assertEqual(c.classify(200, r), ["stale"])

    def test_http_only(self):
        r = c.analyze_rss(rss(item("Wed, 02 Dec 2026 10:00:00 +0000", "http://m/e.mp3")), NOW)
        self.assertTrue(r["http_only"])
        self.assertIn("http-only", c.classify(200, r))

    def test_dead_and_invalid(self):
        self.assertEqual(c.classify(404, c.analyze_rss(b"", NOW)), ["dead"])
        self.assertEqual(c.classify(200, c.analyze_rss(b"<html><body/></html>", NOW)), ["dead"])
        self.assertEqual(c.classify(None, c.analyze_rss(b"", NOW)), ["dead"])

    def test_newest_of_many_and_atom(self):
        body = rss(item("Tue, 01 Jul 2025 10:00:00 +0000", "https://m/1.mp3")
                   + item("Sun, 01 Nov 2026 10:00:00 +0000", "https://m/2.mp3"))
        self.assertEqual(c.analyze_rss(body, NOW)["newest_age_days"], 36)
        atom = (b"<feed xmlns='http://www.w3.org/2005/Atom'><entry><updated>2026-12-01T00:00:00Z</updated>"
                b"<link rel='enclosure' href='https://m/a.mp3'/></entry></feed>")
        r = c.analyze_rss(atom, NOW)
        self.assertTrue(r["valid_rss"])
        self.assertEqual(r["newest_age_days"], 7)
        self.assertTrue(r["https_enclosure"])

    def test_future_date_does_not_beat_real(self):
        body = rss(item("Thu, 01 Jan 2099 10:00:00 +0000", "https://m/1.mp3")
                   + item("Sun, 01 Nov 2026 10:00:00 +0000", "https://m/2.mp3"))
        self.assertEqual(c.analyze_rss(body, NOW)["newest_age_days"], 36)

    def test_truncated_feed_is_salvaged(self):
        full = rss(item("Wed, 02 Dec 2026 10:00:00 +0000", "https://m/1.mp3") + item("Wed, 01 Jan 2020 10:00:00 +0000", "https://m/2.mp3"))
        cut = full[:full.rfind(b"<item>") + 20]
        r = c.analyze_rss(cut, NOW)
        self.assertTrue(r["valid_rss"])
        self.assertEqual(r["newest_age_days"], 5)

    def test_real_sources_parse(self):
        root = Path(__file__).resolve().parent.parent
        entries = c.load_entries(root)
        self.assertGreaterEqual(len(entries), 150)
        self.assertTrue(all(u.startswith("http") for _, _, u in entries))

    def test_render(self):
        res = [{"kind": "video", "id": "v", "url": "u", "host": "h", "status": 404, "error": "HTTP 404",
                "flags": ["dead"], "valid_rss": False, "items": 0, "https_enclosure": False,
                "newest": None, "newest_age_days": None, "feed_https": True}]
        self.assertIn("Dead (1)", c.render_md("2026-12-08", res))


if __name__ == "__main__":
    unittest.main()
