package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** 8 Dec 2026: strict validation of model-drafted transcript questions. org.json needs Robolectric. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class TranscriptQuestionGeneratorTest {
    private val transcript = "Die Bundesregierung hat gestern beschlossen, den Ausbau der Windenergie deutlich zu beschleunigen. " +
        "Nach Angaben des Ministeriums sollen die Genehmigungsverfahren künftig nur noch ein Jahr dauern.\nKritiker bezweifeln, dass die Behörden dafür genug Personal haben."

    private fun q(
        evidence: String,
        question: String = "Wie lange sollen Genehmigungsverfahren künftig dauern?",
        answer: Int = 0,
        options: String = "\"ein Jahr\",\"zwei Jahre\",\"sechs Monate\"",
    ) = """{"question":"$question","options":[$options],"answerIndex":$answer,"evidence":"$evidence"}"""

    private fun wrap(vararg items: String) = """{"questions":[${items.joinToString(",")}]}"""

    @Test fun acceptsQuestionWithVerbatimEvidenceAndKeepsAnswerAfterShuffle() {
        val r = TranscriptQuestionGenerator.parse(wrap(q("nur noch ein Jahr dauern")), transcript, seed = 7)
        assertEquals(1, r.size)
        assertEquals("ein Jahr", r[0].answer)
        assertEquals(setOf("ein Jahr", "zwei Jahre", "sechs Monate"), r[0].options.toSet())
    }

    @Test fun evidenceMatchIgnoresCaseLineBreaksAndWhitespace() {
        val r = TranscriptQuestionGenerator.parse(wrap(q("DASS DIE Behörden  dafür\\ngenug Personal haben")), transcript)
        assertEquals(1, r.size)
    }

    @Test fun rejectsEvidenceThatIsNotInTheTranscript() {
        val r = TranscriptQuestionGenerator.parse(wrap(q("Die Regierung will bis 2030 zehn Gigawatt zubauen")), transcript)
        assertTrue(r.isEmpty())
    }

    @Test fun rejectsTooShortEvidence() {
        assertTrue(TranscriptQuestionGenerator.parse(wrap(q("ein Jahr")), transcript).isEmpty())
    }

    @Test fun rejectsBadShapes() {
        val ev = "nur noch ein Jahr dauern"
        assertTrue(TranscriptQuestionGenerator.parse(wrap(q(ev, answer = 3)), transcript).isEmpty())
        assertTrue(TranscriptQuestionGenerator.parse(wrap(q(ev, options = "\"a\",\"b\"")), transcript).isEmpty())
        assertTrue(TranscriptQuestionGenerator.parse(wrap(q(ev, options = "\"ein Jahr\",\"Ein Jahr\",\"zwei\"")), transcript).isEmpty())
        assertTrue(TranscriptQuestionGenerator.parse(wrap(q(ev, options = "\"ein Jahr\",\"\",\"zwei\"")), transcript).isEmpty())
        assertTrue(TranscriptQuestionGenerator.parse("kein json", transcript).isEmpty())
        assertTrue(TranscriptQuestionGenerator.parse("{\"questions\":\"x\"}", transcript).isEmpty())
        val stringIndex = "{\"questions\":[{\"question\":\"Wie lange dauert das?\",\"options\":[\"a\",\"b\",\"c\"],\"answerIndex\":\"0\",\"evidence\":\"nur noch ein Jahr dauern\"}]}"
        assertTrue(TranscriptQuestionGenerator.parse(stringIndex, transcript).isEmpty())
    }

    @Test fun dropsDuplicateQuestionsAndStopsAtThree() {
        val a = q("nur noch ein Jahr dauern")
        assertEquals(1, TranscriptQuestionGenerator.parse(wrap(a, a), transcript).size)
        val b = q("Ausbau der Windenergie deutlich zu beschleunigen", "Was will die Regierung beschleunigen?")
        val c = q("dass die Behörden dafür genug Personal haben", "Woran zweifeln Kritiker?")
        val d = q("Die Bundesregierung hat gestern beschlossen", "Wer hat gestern etwas beschlossen?")
        assertEquals(3, TranscriptQuestionGenerator.parse(wrap(a, b, c, d), transcript).size)
    }

    @Test fun toleratesCodeFences() {
        val raw = "```json\n" + wrap(q("nur noch ein Jahr dauern")) + "\n```"
        assertEquals(1, TranscriptQuestionGenerator.parse(raw, transcript).size)
    }

    @Test fun promptBoundsTranscriptAndDemandsVerbatimEvidence() {
        val p = TranscriptQuestionGenerator.buildPrompt("x".repeat(30_000))
        assertTrue(p.contains("---TRANSKRIPT---"))
        assertTrue(p.length < TranscriptQuestionGenerator.MAX_PROMPT_CHARS + 2_000)
        assertTrue(p.contains("WÖRTLICHES Zitat"))
        assertTrue(!TranscriptQuestionGenerator.isLongEnough("kurz"))
    }
}
