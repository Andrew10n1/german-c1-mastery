import os
import random
import sys
import unittest

sys.path.insert(0, os.path.dirname(__file__))
import hoerbuch_align as h  # noqa: E402

PG = """The Project Gutenberg eBook of X

*** START OF THE PROJECT GUTENBERG EBOOK X ***

Der erste Satz endet hier. Dr. Meier sagte: „Es ist spät!“ Dann ging er
nach Hause, weil die Nacht kalt war.

Ein neuer Absatz beginnt mit _Kursivem_ Text. Wie geht es dir? Gut.

*** END OF THE PROJECT GUTENBERG EBOOK X ***
license text that must disappear
"""


class TextTest(unittest.TestCase):
    def test_strip_and_paragraphs(self):
        body = h.strip_gutenberg(PG)
        self.assertNotIn("license text", body)
        self.assertNotIn("Project Gutenberg eBook", body)
        pars = h.paragraphs(body)
        self.assertEqual(len(pars), 2)
        self.assertIn("nach Hause", pars[0])      # hard line break joined
        self.assertNotIn("_", pars[1])             # italics marker removed

    def test_sentence_split_keeps_abbreviation_and_quote(self):
        pars = h.paragraphs(h.strip_gutenberg(PG))
        s = h.split_sentences(pars[0])
        self.assertEqual(len(s), 3, s)
        self.assertTrue(s[1].startswith("Dr. Meier"))
        self.assertTrue(s[1].endswith("spät!“"))

    def test_norm_token(self):
        self.assertEqual(h.norm_token("Größe,"), "grösse")  # ß folded so old and new spelling match ASR
        self.assertEqual(h.norm_token("„Ja!“"), "ja")


def make_book(n_sent=120, seed=3):
    rnd = random.Random(seed)
    vocab = ("Haus Garten Fenster Tisch Abend Morgen Stimme Gedanke Freund Straße Licht Schatten "
             "Zeit Weg Nacht Himmel Wasser Feuer Stein Blume Brief Tür Wand Hand Auge Herz Wort").split()
    verbs = "sieht hört fühlt weiß glaubt wartet schweigt öffnet verlässt erkennt".split()
    sents = []
    for i in range(n_sent):
        k = rnd.randint(9, 17)
        w = [rnd.choice(vocab) for _ in range(k)]
        w[1] = rnd.choice(verbs)
        w[3] = "und" if i % 2 else "weil"
        w[5] = f"{rnd.choice(vocab)}{i}x"     # unique anchor per sentence
        sents.append(" ".join(w).capitalize() + ".")
    return "\n\n".join(" ".join(sents[i:i + 4]) for i in range(0, n_sent, 4))


def fake_asr(sentences, per_word=0.4, gap=0.5, drop=0.06, typo=0.05, seed=1, skip=None):
    rnd = random.Random(seed)
    words, t = [], 3.0
    for si, s in enumerate(sentences):
        for tok in s.tokens:
            r = rnd.random()
            dur = per_word
            if skip and si in skip:
                t += dur
                continue
            if r < drop:
                t += dur
                continue
            w = tok
            if r > 1 - typo and len(w) > 4:
                w = w[:-1] + "x"
            words.append(h.AsrWord(w, t, t + dur * 0.9))
            t += dur
        t += gap
    return words


class AlignTest(unittest.TestCase):
    def setUp(self):
        self.text = make_book()
        self.sents, self.flat = h.book_sentences(self.text)

    def run_pipeline(self, asr_words, sub_lo, sub_hi):
        asr = [h.norm_token(w.word) for w in asr_words]
        win = h.locate_window(asr, self.flat)
        self.assertIsNotNone(win)
        lo, hi = win
        mapping = h.align_tokens(asr, self.flat[lo:hi], lo)
        return h.time_sentences(self.sents, mapping, asr_words, lo, hi)

    def test_window_and_timing_on_a_section_in_the_middle(self):
        sub = self.sents[40:80]
        words = fake_asr(sub)
        timed = self.run_pipeline(words, 40, 80)
        good = [t for t in timed if t.good]
        self.assertGreater(len(good), 30)
        # every good sentence's text belongs to the section that was "spoken"
        spoken = {s.text for s in sub}
        self.assertTrue(all(t.text in spoken for t in good))
        # timings are monotone
        for a, b in zip(good, good[1:]):
            self.assertLess(a.start, b.start)

    def test_sentence_times_are_close_to_truth(self):
        sub = self.sents[10:40]
        words = fake_asr(sub, drop=0.0, typo=0.0)
        timed = self.run_pipeline(words, 10, 40)
        # truth: sentence k starts at 3.0 + sum of previous (len*0.4 + 0.5)
        t = 3.0
        truth = {}
        for s in sub:
            truth[s.text] = (t, t + len(s.tokens) * 0.4)
            t += len(s.tokens) * 0.4 + 0.5
        checked = 0
        for ts in timed:
            if ts.good and ts.text in truth:
                a, b = truth[ts.text]
                self.assertLess(abs(ts.start - a), 0.6, ts.text)
                self.assertLess(abs(ts.end - b), 0.8, ts.text)
                checked += 1
        self.assertGreater(checked, 25)

    def test_unspoken_sentences_are_not_good(self):
        sub = self.sents[0:30]
        words = fake_asr(sub, skip={10, 11, 12})
        timed = self.run_pipeline(words, 0, 30)
        by = {t.text: t for t in timed}
        for k in (10, 11, 12):
            t = by.get(sub[k].text)
            if t is not None:
                self.assertFalse(t.good, sub[k].text)

    def test_pick_clips_respects_length_and_contiguity(self):
        sub = self.sents[0:60]
        words = fake_asr(sub, skip={20, 21})
        timed = self.run_pipeline(words, 0, 60)
        clips = h.pick_clips(timed, min_len=40, max_len=85)
        self.assertGreaterEqual(len(clips), 2)
        for c in clips:
            self.assertGreaterEqual(c.duration, 40)
            self.assertLessEqual(c.duration, 85.5)
            self.assertTrue(all(s.good for s in c.sentences))
        texts = {s.text for c in clips for s in c.sentences}
        self.assertNotIn(sub[20].text, texts)
        self.assertNotIn(sub[21].text, texts)
        rel = h.sentence_times_rel(clips[0])
        self.assertEqual(rel[0]["start"], 0.0)
        self.assertLessEqual(rel[-1]["end"], clips[0].duration + 0.01)

    def test_locate_window_rejects_foreign_audio(self):
        foreign = ["kein", "treffer", "im", "buch", "weil", "alles", "anders", "ist", "als", "gedacht"] * 5
        self.assertIsNone(h.locate_window(foreign, self.flat))


if __name__ == "__main__":
    unittest.main()
