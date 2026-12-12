#!/usr/bin/env python3
"""Offline unit tests for build_grammar_cloze_ud.py (no network).

The sentences below are SYNTHETIC TEST FIXTURES that exercise the rules. They are never written to any
app asset: the shipped batches contain only sentences copied from UD German-GSD and Tatoeba.
Run: python3 scripts/test_build_grammar_cloze_ud.py
"""
import io
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_grammar_cloze_ud as b  # noqa: E402


def conllu(sent_id, text, rows, mwt=()):
    """rows: (form, lemma, upos, xpos, feats, head, deprel); mwt: (start, end, surface) before token `start`."""
    lines = ["# sent_id = " + sent_id, "# text = " + text]
    for i, (form, lemma, upos, xpos, feats, head, dep) in enumerate(rows, 1):
        for (s, e, surf) in mwt:
            if s == i:
                lines.append("%d-%d\t%s\t_\t_\t_\t_\t_\t_\t_\t_" % (s, e, surf))
        lines.append("\t".join([str(i), form, lemma, upos, xpos, feats or "_", str(head), dep, "_", "_"]))
    return "\n".join(lines) + "\n\n"


def parse(s):
    return list(b.parse_conllu(io.StringIO(s)))


PART = "Aspect=Perf|VerbForm=Part"
FIN = "Mood=Ind|Number=Sing|Person=3|Tense=Pres|VerbForm=Fin"
DAT_M = "Case=Dat|Gender=Masc|Number=Sing"

VORGANG = conllu("t1", "Das alte Haus wurde im letzten Jahr von der Stadt gekauft.", [
    ("Das", "der", "DET", "ART", "Case=Nom|Gender=Neut|Number=Sing", 3, "det"),
    ("alte", "alt", "ADJ", "ADJA", "Case=Nom|Gender=Neut|Number=Sing", 3, "amod"),
    ("Haus", "Haus", "NOUN", "NN", "Case=Nom|Gender=Neut|Number=Sing", 11, "nsubj:pass"),
    ("wurde", "werden", "AUX", "VAFIN", "Mood=Ind|Number=Sing|Person=3|Tense=Past|VerbForm=Fin", 11, "aux:pass"),
    ("im", "in", "ADP", "APPR", "", 7, "case"),
    ("letzten", "letzt", "ADJ", "ADJA", DAT_M, 7, "amod"),
    ("Jahr", "Jahr", "NOUN", "NN", DAT_M, 11, "obl"),
    ("von", "von", "ADP", "APPR", "", 10, "case"),
    ("der", "der", "DET", "ART", "Case=Dat|Gender=Fem|Number=Sing", 10, "det"),
    ("Stadt", "Stadt", "NOUN", "NN", "Case=Dat|Gender=Fem|Number=Sing", 11, "obl:agent"),
    ("gekauft", "kaufen", "VERB", "VVPP", PART, 0, "root"),
    (".", ".", "PUNCT", "$.", "", 11, "punct"),
])


class TextFilter(unittest.TestCase):
    def test_accepts_clean_sentence(self):
        self.assertTrue(b.text_ok("Das alte Haus wurde im letzten Jahr von der Stadt gekauft."))

    def test_rejects_noise(self):
        ok = "Das alte Haus wurde im letzten Jahr von der Stadt gekauft."
        self.assertFalse(b.text_ok(ok[:-1] + " ."))  # spacing before punctuation (HDT style)
        self.assertFalse(b.text_ok(ok.replace("alte", "\"alte\"")))  # quotes
        self.assertFalse(b.text_ok(ok.replace("Haus", "- Haus")))  # leading dash is not allowed
        self.assertFalse(b.text_ok(ok.replace("Das alte", "Das - alte")))
        self.assertFalse(b.text_ok(ok[:-1]))  # no full stop
        self.assertFalse(b.text_ok("Anna Sabina, geb."))  # too short and abbreviation ending
        self.assertFalse(b.text_ok("Das alte Haus wurde im letzten Jahr von der Stadt gekauft und Dr."))
        self.assertFalse(b.text_ok(ok.replace("Das alte Haus", "Das  alte Haus")))  # double space
        self.assertFalse(b.text_ok(ok.lower()))
        self.assertFalse(b.text_ok("Das Telefon ist tot. Das muss erst wieder angemeldet werden."))  # two sentences


class AlignAndGap(unittest.TestCase):
    def test_gap_replaces_exactly_the_token(self):
        s = parse(VORGANG)[0]
        spans = b.align(s)
        self.assertIsNotNone(spans)
        gap = b.make_gap(s, 4, spans)
        self.assertEqual(gap, "Das alte Haus ____ im letzten Jahr von der Stadt gekauft.")
        self.assertEqual(gap.replace("____", "wurde"), s["text"])

    def test_contraction_parts_are_not_gappable(self):
        s = parse(conllu("t2", "Er ging zum Bahnhof.", [
            ("Er", "er", "PRON", "PPER", "Case=Nom", 2, "nsubj"),
            ("ging", "gehen", "VERB", "VVFIN", FIN, 0, "root"),
            ("zu", "zu", "ADP", "APPR", "", 5, "case"),
            ("dem", "der", "DET", "ART", "Case=Dat|Gender=Masc|Number=Sing", 5, "det"),
            ("Bahnhof", "Bahnhof", "NOUN", "NN", DAT_M, 2, "obl"),
            (".", ".", "PUNCT", "$.", "", 2, "punct"),
        ], mwt=[(3, 4, "zum")]))[0]
        spans = b.align(s)
        self.assertIsNone(spans[3])
        self.assertIsNone(spans[4])
        self.assertEqual(b.ud_dativ(s, spans), [])

    def test_misalignment_returns_none(self):
        s = parse(VORGANG)[0]
        s["text"] = "Ganz anderer Text."
        self.assertIsNone(b.align(s))


class UdPassiv(unittest.TestCase):
    def test_vorgangspassiv_selected(self):
        s = parse(VORGANG)[0]
        self.assertEqual(b.ud_passiv(s), [("passiv_vorgang", 4, "wurde", ["wird", "wurde", "werden", "wurden"])])

    def test_konjunktiv_and_zustandspassiv_rejected(self):
        konj = VORGANG.replace("Mood=Ind|Number=Sing|Person=3|Tense=Past|VerbForm=Fin", "Mood=Sub|Number=Sing|Person=3|Tense=Past|VerbForm=Fin")
        self.assertEqual(b.ud_passiv(parse(konj)[0]), [])
        zustand = VORGANG.replace("wurde\twerden", "war\tsein")
        self.assertEqual(b.ud_passiv(parse(zustand)[0]), [])
        not_passive = VORGANG.replace("aux:pass", "cop")
        self.assertEqual(b.ud_passiv(parse(not_passive)[0]), [])

    def _modal(self, mood):
        return conllu("t3", "Das Problem kann schnell gelöst werden.", [
            ("Das", "der", "DET", "ART", "Case=Nom|Gender=Neut|Number=Sing", 2, "det"),
            ("Problem", "Problem", "NOUN", "NN", "Case=Nom|Gender=Neut|Number=Sing", 5, "nsubj:pass"),
            ("kann", "können", "AUX", "VMFIN", "Mood=%s|Number=Sing|Person=3|Tense=Pres|VerbForm=Fin" % mood, 0, "root"),
            ("schnell", "schnell", "ADV", "ADJD", "", 5, "advmod"),
            ("gelöst", "lösen", "VERB", "VVPP", PART, 3, "xcomp"),
            ("werden", "werden", "AUX", "VAINF", "VerbForm=Inf", 5, "aux:pass"),
            (".", ".", "PUNCT", "$.", "", 3, "punct"),
        ])

    def test_modal_passive_needs_indicative_modal(self):
        got = b.ud_passiv(parse(self._modal("Ind"))[0])
        self.assertEqual(got, [("passiv_modal", 6, "werden", ["werden", "worden", "sein", "geworden"])])
        self.assertEqual(b.ud_passiv(parse(self._modal("Sub"))[0]), [])

    def test_second_werden_form_rejects_sentence(self):
        two = self._modal("Ind").replace("schnell\tschnell", "wird\twerden")
        self.assertEqual(b.ud_passiv(parse(two)[0]), [])


class UdDativ(unittest.TestCase):
    def sent(self, prep, det, det_feats, noun_feats, det_head=5):
        return parse(conllu("t4", "Sie fährt jeden Tag %s %s Zug." % (prep, det), [
            ("Sie", "sie", "PRON", "PPER", "Case=Nom", 2, "nsubj"),
            ("fährt", "fahren", "VERB", "VVFIN", FIN, 0, "root"),
            ("jeden", "jeder", "DET", "PIAT", "Case=Acc", 4, "det"),
            ("Tag", "Tag", "NOUN", "NN", "Case=Acc|Gender=Masc|Number=Sing", 2, "obl"),
            (prep, prep, "ADP", "APPR", "", 7, "case"),
            (det, "der", "DET", "ART", det_feats, det_head + 2, "det"),
            ("Zug", "Zug", "NOUN", "NN", noun_feats, 2, "obl"),
            (".", ".", "PUNCT", "$.", "", 2, "punct"),
        ]))[0]

    def test_dative_article_after_dative_preposition(self):
        s = self.sent("mit", "dem", "Case=Dat|Gender=Masc|Number=Sing", DAT_M)
        got = b.ud_dativ(s, b.align(s))
        self.assertEqual(got, [("praep_dativ", 6, "dem", ["dem", "der", "den", "des"])])

    def test_wechselpraeposition_and_disagreement_rejected(self):
        s = self.sent("in", "dem", "Case=Dat|Gender=Masc|Number=Sing", DAT_M)
        self.assertEqual(b.ud_dativ(s, b.align(s)), [])  # Wechselpraeposition: unsafe, skipped
        s = self.sent("mit", "den", "Case=Dat|Number=Plur", DAT_M)
        self.assertEqual(b.ud_dativ(s, b.align(s)), [])  # article does not agree with the noun
        s = self.sent("mit", "dem", "Case=Acc|Gender=Masc|Number=Sing", DAT_M)
        self.assertEqual(b.ud_dativ(s, b.align(s)), [])

    def test_indefinite_paradigm(self):
        self.assertEqual(b.article_options("einer"), ["einem", "einer", "einen", "eines"])


class Tatoeba(unittest.TestCase):
    lex = {"part": {"gekauft", "gelöst", "gebaut"}, "inf": {"kommen", "lösen"},
           "dat_nouns": {"Zug": {("Masc", "Sing")}, "Schule": {("Fem", "Sing")}, "Kindern": {(None, "Plur")}}}

    def test_vorgangspassiv_main_and_subordinate(self):
        r = b.tatoeba_matches("Das Haus wurde im Herbst gekauft.", self.lex)
        self.assertEqual([(p, a, g) for p, a, g, _ in r], [("passiv_vorgang", "wurde", "Das Haus ____ im Herbst gekauft.")])
        r = b.tatoeba_matches("Er sagt, dass das Haus gekauft wird.", self.lex)
        self.assertEqual(r[0][1], "wird")

    def test_future_active_and_perfect_are_not_vorgangspassiv(self):
        self.assertEqual(b.tatoeba_matches("Er wird morgen kommen.", self.lex), [])
        self.assertEqual(b.tatoeba_matches("Das Haus ist gekauft worden.", self.lex), [])

    def test_modal_passive_indicative_only(self):
        r = b.tatoeba_matches("Das Problem kann schnell gelöst werden.", self.lex)
        self.assertEqual([(p, a) for p, a, _, _ in r], [("passiv_modal", "werden")])
        self.assertEqual(b.tatoeba_matches("Das Problem müsste schnell gelöst werden.", self.lex), [])
        self.assertEqual(b.tatoeba_matches("Das Problem hätte schnell gelöst werden können.", self.lex), [])  # Konjunktiv
        self.assertEqual(b.tatoeba_matches("Das Problem sollte schnell gelöst werden.", self.lex), [])  # Ind/Konj ambiguous

    def test_dative_needs_lexicon_agreement(self):
        r = b.tatoeba_matches("Sie fährt jeden Tag mit dem Zug zur Arbeit.", self.lex)
        self.assertEqual([(p, a) for p, a, _, _ in r], [("praep_dativ", "dem")])
        self.assertEqual(b.tatoeba_matches("Sie fährt jeden Tag mit der Zug zur Arbeit.", self.lex), [])
        self.assertEqual(b.tatoeba_matches("Sie fährt jeden Tag mit dem Quark zur Arbeit.", self.lex), [])
        self.assertEqual(b.tatoeba_matches("Sie spielt mit den Kindern vor dem Haus.", self.lex)[0][1], "den")


class Assembly(unittest.TestCase):
    def items(self, n, answers):
        return [b.make_item("passiv_vorgang", "gsd", "s%d" % i, "Satz-ID s%d" % i, "Wort %d ____ Ende." % i,
                            answers[i % len(answers)], list(b.PASSIV_FORMS)) for i in range(n)]

    def test_item_shape_and_provenance(self):
        it = self.items(1, ["wurde"])[0]
        for key in ("id", "pillar", "topic", "type", "prompt", "sentence_gap", "answer", "options", "source",
                    "source_url", "author", "licence", "licence_url", "processing"):
            self.assertTrue(it[key], key)
        self.assertEqual(it["type"], "cloze_mc")
        self.assertEqual(it["licence"], "CC BY-SA 4.0")
        self.assertTrue(it["source_url"].startswith("https://"))
        self.assertIn(it["answer"], it["options"])
        self.assertEqual(len(set(it["options"])), 4)
        t = b.make_item("praep_dativ", "tatoeba", "123", None, "Mit ____ Zug.", "dem", b.article_options("dem"), author="Alice")
        self.assertEqual((t["author"], t["licence"], t["source_url"]), ("Alice", "CC BY 2.0 FR", "https://tatoeba.org/en/sentences/show/123"))
        self.assertNotIn("source_title", t)

    def test_select_is_capped_deduplicated_deterministic_and_balanced(self):
        pools = {"gsd": self.items(80, ["wird", "wurde", "werden", "wurden"]),
                 "tatoeba": [dict(i, id="tat-%d" % k) for k, i in enumerate(self.items(80, ["wird", "wurde"]))]}
        a = b.select(pools, 40, {"gsd": 30, "tatoeba": 10})
        c = b.select(pools, 40, {"gsd": 30, "tatoeba": 10})
        self.assertEqual([i["id"] for i in a], [i["id"] for i in c])
        self.assertEqual(len(a), 40)
        self.assertEqual(len({i["sentence_gap"] for i in a}), 40)  # tatoeba copies had identical gaps: deduplicated
        counts = {w: sum(1 for i in a if i["answer"] == w) for w in b.PASSIV_FORMS}
        self.assertTrue(max(counts.values()) - min(counts.values()) <= 10, counts)


# 12 Dec 2026: Verb + Adverb and Rhetorik rules (synthetic fixtures, never shipped).
ADVERB = conllu("t20", "Die Ministerin hat den Plan gestern deutlich kritisiert.", [
    ("Die", "der", "DET", "ART", "", 2, "det"),
    ("Ministerin", "Ministerin", "NOUN", "NN", "", 8, "nsubj"),
    ("hat", "haben", "AUX", "VAFIN", FIN, 8, "aux"),
    ("den", "der", "DET", "ART", "", 5, "det"),
    ("Plan", "Plan", "NOUN", "NN", "", 8, "obj"),
    ("gestern", "gestern", "ADV", "ADV", "", 8, "advmod"),
    ("deutlich", "deutlich", "ADJ", "ADJD", "Degree=Pos", 8, "advmod"),
    ("kritisiert", "kritisieren", "VERB", "VVPP", PART, 0, "root"),
    (".", ".", "PUNCT", "$.", "", 8, "punct"),
])
ADVERB_BEFORE_NOUN = conllu("t21", "Die Forscher haben deutlich Ergebnisse vorgelegt und diskutiert.", [
    ("Die", "der", "DET", "ART", "", 2, "det"),
    ("Forscher", "Forscher", "NOUN", "NN", "", 7, "nsubj"),
    ("haben", "haben", "AUX", "VAFIN", FIN, 7, "aux"),
    ("deutlich", "deutlich", "ADJ", "ADJD", "Degree=Pos", 7, "advmod"),
    ("Ergebnisse", "Ergebnis", "NOUN", "NN", "", 7, "obj"),
    ("vorgelegt", "vorlegen", "VERB", "VVPP", PART, 0, "root"),
    ("und", "und", "CCONJ", "KON", "", 8, "cc"),
    ("diskutiert", "diskutieren", "VERB", "VVPP", PART, 6, "conj"),
    (".", ".", "PUNCT", "$.", "", 6, "punct"),
])
KONNEKTOR = conllu("t22", "Das Spiel wurde abgesagt, weil der Platz unter Wasser stand.", [
    ("Das", "der", "DET", "ART", "", 2, "det"),
    ("Spiel", "Spiel", "NOUN", "NN", "", 4, "nsubj:pass"),
    ("wurde", "werden", "AUX", "VAFIN", FIN, 4, "aux:pass"),
    ("abgesagt", "absagen", "VERB", "VVPP", PART, 0, "root"),
    (",", ",", "PUNCT", "$,", "", 11, "punct"),
    ("weil", "weil", "SCONJ", "KOUS", "", 11, "mark"),
    ("der", "der", "DET", "ART", "", 8, "det"),
    ("Platz", "Platz", "NOUN", "NN", "", 11, "nsubj"),
    ("unter", "unter", "ADP", "APPR", "", 10, "case"),
    ("Wasser", "Wasser", "NOUN", "NN", "", 11, "obl"),
    ("stand", "stehen", "VERB", "VVFIN", FIN, 4, "advcl"),
    (".", ".", "PUNCT", "$.", "", 4, "punct"),
])


class VerbAdverbAndRhetorik(unittest.TestCase):
    def test_adverbial_adjective_gap_has_ending_distractors(self):
        s = parse(ADVERB)[0]
        got = b.ud_adverbial(s, b.align(s))
        self.assertEqual(len(got), 1)
        pat, tid, ans, opts = got[0]
        self.assertEqual((pat, ans), ("adverbial_endungslos", "deutlich"))
        self.assertEqual(sorted(opts), ["deutlich", "deutliche", "deutlichem", "deutlichen"])
        self.assertNotIn("deutlicher", opts)  # comparative adverb would be correct too

    def test_adverbial_before_noun_and_rare_lemma_rejected(self):
        s = parse(ADVERB_BEFORE_NOUN)[0]
        self.assertEqual(b.ud_adverbial(s, b.align(s)), [])
        s = parse(ADVERB)[0]
        self.assertEqual(b.ud_adverbial(s, b.align(s), known={"schnell"}), [])

    def test_konnektor_options_exclude_confusable_relations(self):
        s = parse(KONNEKTOR)[0]
        got = b.ud_konnektor(s, b.align(s))
        self.assertEqual(len(got), 1)
        pat, tid, ans, opts = got[0]
        self.assertEqual((pat, ans), ("konnektor_subjunktion", "weil"))
        self.assertEqual(sorted(opts), ["obwohl", "sodass", "weil", "wohingegen"])
        self.assertNotIn("indem", opts)
        gap = b.make_gap(s, tid, b.align(s))
        self.assertEqual(gap, "Das Spiel wurde abgesagt, ____ der Platz unter Wasser stand.")

    def test_konnektor_outside_adverbial_clause_rejected(self):
        s = parse(KONNEKTOR.replace("4\tadvcl", "2\tacl"))[0]
        self.assertEqual(b.ud_konnektor(s, b.align(s)), [])

    def test_new_pattern_ids_do_not_collide_with_older_batches(self):
        a = b.make_item("passiv_vorgang", "gsd", "train-s1", "Satz-ID train-s1", "A ____ b.", "wird", list(b.PASSIV_FORMS))
        c = b.make_item("konnektor_subjunktion", "gsd", "train-s1", "Satz-ID train-s1", "A ____ b.", "weil",
                        ["weil", "obwohl", "sodass", "wohingegen"])
        self.assertEqual(a["id"], "ud-gsd-train-s1")
        self.assertNotEqual(a["id"], c["id"])


if __name__ == "__main__":
    unittest.main(verbosity=1)
