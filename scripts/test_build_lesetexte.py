#!/usr/bin/env python3
"""Offline tests for build_lesetexte cleaning and excerpt selection (no network)."""
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(__file__))
import build_lesetexte as b  # noqa: E402

SENT = "Dies ist ein vollständiger deutscher Satz mit genügend Wörtern für einen Absatz des Textes."


class T(unittest.TestCase):
    def test_html_drops_tables_refs_and_pagemarks(self):
        h = ('<table><tr><td>Textdaten Autor</td></tr></table><p>%s<sup class="reference">[1]</sup> '
             '<span class="pagenum">[ 4 ]</span>Weiter geht es hier im Text.</p>' % SENT)
        paras = b.html_to_paragraphs(h)
        joined = " ".join(paras)
        self.assertNotIn("Textdaten", joined)
        self.assertNotIn("[1]", joined)
        self.assertIn("Weiter geht es", joined)

    def test_clean_strips_markers_and_space_before_punct(self):
        self.assertEqual(b.clean_paragraph("Ein Satz [ 12 ] hier , ja ."), "Ein Satz hier, ja.")

    def test_gutenberg_strip_and_markup(self):
        t = "x\n*** START OF THE PROJECT GUTENBERG EBOOK FOO ***\n\n=Titel=\n\n%s +gesperrt+ _kursiv_\n\n*** END OF THE PROJECT GUTENBERG EBOOK FOO ***\nlicense" % SENT
        ps = [p for p in b.gutenberg_paragraphs(t) if p]
        self.assertTrue(any("gesperrt kursiv" in p for p in ps))
        self.assertFalse(any("license" in p for p in ps))

    def test_excerpt_uses_whole_paragraphs_and_respects_bounds(self):
        para = (SENT + " ") * 3
        paras = ["Kurz.", para.strip()] * 20
        chosen, total = b.select_excerpt(paras)
        self.assertGreaterEqual(total, b.MIN_WORDS)
        self.assertLessEqual(total, b.MAX_WORDS)
        self.assertTrue(all(p.endswith(".") for p in chosen))
        self.assertNotIn("Kurz.", chosen)

    def test_too_short_is_refused_not_padded(self):
        chosen, total = b.select_excerpt([SENT, SENT])
        self.assertEqual(chosen, [])
        self.assertLess(total, b.MIN_WORDS)

    def test_skip_words_skips_leading_text(self):
        paras = ["Vorwort " + SENT, ] + [SENT * 3] * 20
        chosen, _ = b.select_excerpt(paras, skip_words=5)
        self.assertFalse(chosen[0].startswith("Vorwort"))

    def test_start_with_begins_at_the_named_paragraph_and_refuses_if_absent(self):
        paras = ["Vorwort " + SENT] + [("Anfang hier. " + SENT) * 1] + [SENT * 3] * 20
        chosen, _ = b.select_excerpt(paras, start_with="Anfang hier")
        self.assertTrue(chosen[0].startswith("Anfang hier"))
        self.assertEqual(b.select_excerpt(paras, start_with="Gibt es nicht"), ([], 0))

    def test_slash_italics_removed_but_urls_kept(self):
        out = b.gutenberg_paragraphs("%s Herren /Andree/ und /Tams/ sowie http://www.pgdp.net/x/y ok." % SENT)[0]
        self.assertIn("Herren Andree und Tams", out)
        self.assertIn("http://www.pgdp.net/x/y", out)

    def test_cut_at_sentence_never_cuts_mid_sentence(self):
        p = "Eins zwei drei vier. Fünf sechs sieben acht. Neun zehn elf zwölf."
        self.assertEqual(b.cut_at_sentence(p, 8), "Eins zwei drei vier. Fünf sechs sieben acht.")


if __name__ == "__main__":
    unittest.main()
