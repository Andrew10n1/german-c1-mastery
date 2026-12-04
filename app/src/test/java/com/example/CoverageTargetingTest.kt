package com.example

import com.example.domain.coverage.CoverageCandidate
import com.example.domain.coverage.CoverageLexicon
import com.example.domain.coverage.CoverageScorer
import com.example.domain.coverage.CoverageTargetSelector
import com.example.domain.coverage.CoverageVerdict
import com.example.domain.coverage.InputMode
import com.example.domain.coverage.KnownVocabulary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CoverageTargetingTest {
    private val tiny = CoverageLexicon.parse(
        sequenceOf(
            "ich\tich\t1", "gehe\tgehen\t5", "ging\tgehen\t5", "gehen\tgehen\t5",
            "haus\thaus\t10", "häuser\thaus\t10", "gut\tgut\t8",
            "entscheidung\tentscheidung\t900", "bad line", "x\ty\tnotanumber"
        )
    )

    @Test fun parseSkipsMalformedLinesAndMapsForms() {
        assertEquals(5, tiny.lemmaCount)
        assertEquals("gehen", tiny.lemmaOf("Ging"))
        assertEquals(10, tiny.rankOf("Häuser"))
        assertEquals(CoverageLexicon.UNKNOWN_RANK, tiny.rankOf("Zeitgeist"))
    }

    @Test fun suffixFallbackFindsInflectedUnknownForm() {
        assertEquals("entscheidung", tiny.lemmaOf("Entscheidungen"))
    }

    private fun text(unknown: Int, total: Int): String =
        (List(total - unknown) { "gut" } + List(unknown) { "Zeitgeistpolitik" }).joinToString(" ")

    @Test fun coverageIsKnownShareOfRunningTokens() {
        val r = CoverageScorer.score(text(unknown = 5, total = 100), tiny, KnownVocabulary(rankCeiling = 100), InputMode.READING)
        assertEquals(100, r.tokenCount)
        assertEquals(5, r.unknownCount)
        assertEquals(0.95, r.coverage, 1e-9)
        assertEquals(CoverageVerdict.IN_BAND, r.verdict)
        assertEquals(0.0, r.bandDistance, 1e-9)
    }

    @Test fun readingAndListeningBandsDiffer() {
        val t = text(unknown = 8, total = 100) // 92%
        val k = KnownVocabulary(rankCeiling = 100)
        assertEquals(CoverageVerdict.TOO_HARD, CoverageScorer.score(t, tiny, k, InputMode.READING).verdict)
        assertEquals(CoverageVerdict.IN_BAND, CoverageScorer.score(t, tiny, k, InputMode.LISTENING).verdict)
        assertEquals(CoverageVerdict.TOO_EASY, CoverageScorer.score(text(0, 100), tiny, k, InputMode.READING).verdict)
    }

    @Test fun extraKnownLemmasAndIgnoredTokensCount() {
        val t = text(unknown = 10, total = 100)
        val plain = CoverageScorer.score(t, tiny, KnownVocabulary(100), InputMode.READING)
        val extra = CoverageScorer.score(t, tiny, KnownVocabulary(100, setOf("zeitgeistpolitik")), InputMode.READING)
        val ignored = CoverageScorer.score(t, tiny, KnownVocabulary(100), InputMode.READING, setOf("zeitgeistpolitik"))
        assertEquals(CoverageVerdict.TOO_HARD, plain.verdict)
        assertEquals(1.0, extra.coverage, 1e-9)
        assertEquals(90, ignored.tokenCount)
    }

    @Test fun shortTextIsFlaggedAndEmptyTextHasNoCoverage() {
        val r = CoverageScorer.score("gut gut gut", tiny, KnownVocabulary(100), InputMode.READING)
        assertEquals(CoverageVerdict.TOO_SHORT, r.verdict)
        assertEquals(CoverageVerdict.TOO_SHORT, CoverageScorer.score("  ", tiny, KnownVocabulary(100), InputMode.READING).verdict)
    }

    @Test fun selectorPrefersInBandThenClosestAndIsDeterministic() {
        val k = KnownVocabulary(100)
        val c = listOf(
            CoverageCandidate("hard", text(30, 100)),
            CoverageCandidate("easy", text(0, 100)),
            CoverageCandidate("mid", text(3, 100)),
            CoverageCandidate("short", "gut gut"),
            CoverageCandidate("edge", text(5, 100))
        )
        val order = CoverageTargetSelector.rank(c, tiny, k, InputMode.READING).map { it.candidate.id }
        assertEquals(listOf("mid", "edge", "easy", "hard", "short"), order)
        assertEquals("mid", CoverageTargetSelector.pick(c, tiny, k, InputMode.READING)?.candidate?.id)
        assertNull(CoverageTargetSelector.pick(emptyList(), tiny, k, InputMode.READING))
    }

    @Test fun unknownLemmasListedMostFrequentFirst() {
        val lex = CoverageLexicon.parse(sequenceOf("gut\tgut\t5", "alpha\talpha\t500", "beta\tbeta\t300"))
        val r = CoverageScorer.score("gut ".repeat(60) + "alpha beta gamma", lex, KnownVocabulary(10), InputMode.READING)
        assertEquals(listOf("beta", "alpha", "gamma"), r.unknownLemmas)
    }

    @Test fun shippedAssetParsesAndCoversEverydayGerman() {
        val f = listOf("src/main/assets/de_coverage_lexicon.tsv", "app/src/main/assets/de_coverage_lexicon.tsv").map(::File).firstOrNull { it.exists() } ?: File("src/main/assets/de_coverage_lexicon.tsv")
        assertTrue("asset missing at ${f.absolutePath}", f.exists())
        val lex = f.inputStream().use { CoverageLexicon.parse(it) }
        assertTrue(lex.lemmaCount > 20_000)
        assertEquals(lex.lemmaOf("ging"), lex.lemmaOf("gehen"))
        assertTrue(lex.rankOf("Haus") < lex.rankOf("Entscheidung"))
        val easy = "Ich gehe heute nach Hause und das Haus ist gut. Wir haben es nicht gesehen, aber er sagt, dass sie kommt. ".repeat(4)
        val r = CoverageScorer.score(easy, lex, KnownVocabulary(3_000), InputMode.READING)
        assertTrue("coverage ${r.coverage}", r.coverage > 0.9)
    }
}
