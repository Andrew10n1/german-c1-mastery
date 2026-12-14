package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** 14 Dec 2026: strict validation of model-drafted clip questions. org.json needs Robolectric. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class ClipQuestionGeneratorTest {
    private val clip = "Die Bundesregierung hat gestern beschlossen, den Ausbau der Windenergie deutlich zu beschleunigen. " +
        "Nach Angaben des Ministeriums sollen die Genehmigungsverfahren künftig nur noch ein Jahr dauern. " +
        "Kritiker bezweifeln, dass die Behörden dafür genug Personal haben und fordern mehr Stellen."

    private fun q(
        evidence: String,
        question: String = "Wie lange sollen Genehmigungsverfahren künftig dauern?",
        answer: Int = 0,
        options: String = "\"ein Jahr\",\"zwei Jahre\",\"sechs Monate\"",
    ) = """{"question":"$question","options":[$options],"answerIndex":$answer,"evidence":"$evidence"}"""

    private fun wrap(vararg items: String) = """{"questions":[${items.joinToString(",")}]}"""
    private fun parse(raw: String) = ClipQuestionGenerator.parse(raw, clip, 1_000L, 61_000L, seed = 3)

    @Test fun acceptsSupportedQuestionAndStoresSpanAndClipBounds() {
        val r = parse(wrap(q("nur noch ein Jahr dauern")))
        assertEquals(1, r.size)
        assertEquals("ein Jahr", r[0].answer)
        assertEquals("nur noch ein Jahr dauern", r[0].evidence)
        assertEquals(1_000L, r[0].clipStartMs)
        assertEquals(61_000L, r[0].clipEndMs)
    }

    @Test fun rejectsEvidenceThatIsNotInTheClip() {
        assertTrue(parse(wrap(q("die Verfahren sollen in drei Wochen abgeschlossen sein"))).isEmpty())
    }

    @Test fun rejectsAnswerNotSupportedByTheSpan() {
        // Evidence is real, but the "correct" option talks about something the span never says.
        val r = parse(wrap(q("Kritiker bezweifeln, dass die Behörden dafür genug Personal haben", answer = 1,
            options = "\"ein Jahr\",\"mehr Kameras\",\"sechs Monate\"")))
        assertTrue(r.isEmpty())
    }

    @Test fun acceptsInflectedAnswerThroughStemMatch() {
        val r = parse(wrap(q("Kritiker bezweifeln, dass die Behörden dafür genug Personal haben",
            question = "Woran zweifeln die Kritiker laut dem Clip?", answer = 2,
            options = "\"am Zeitplan\",\"an den Kosten\",\"am Personal der Behörde\"")))
        assertEquals(1, r.size)
        assertEquals("am Personal der Behörde", r[0].answer)
    }

    @Test fun rejectsShortEvidenceMalformedAndDuplicateOptions() {
        assertTrue(parse(wrap(q("ein Jahr dauern"))).isEmpty())
        assertTrue(parse(wrap(q("nur noch ein Jahr dauern", options = "\"ein Jahr\",\"ein Jahr\",\"sechs Monate\""))).isEmpty())
        assertTrue(parse(wrap(q("nur noch ein Jahr dauern", answer = 3))).isEmpty())
        assertTrue(parse("kein json").isEmpty())
    }

    @Test fun answerWithoutContentWordsCannotBeChecked() {
        assertFalse(ClipQuestionGenerator.answerSupported("Ja", "nur noch ein Jahr dauern"))
        assertTrue(ClipQuestionGenerator.answerSupported("ein Jahr", "nur noch ein Jahr dauern"))
    }

    @Test fun capsAtWantedAndDropsDuplicateQuestions() {
        val a = q("nur noch ein Jahr dauern")
        val b = q("Kritiker bezweifeln, dass die Behörden dafür genug Personal haben", question = "Was bezweifeln die Kritiker?", answer = 0,
            options = "\"das Personal der Behörden\",\"die Kosten\",\"den Zeitplan\"")
        val c = q("Die Bundesregierung hat gestern beschlossen", question = "Was hat die Bundesregierung gestern getan?", answer = 0,
            options = "\"etwas beschlossen\",\"etwas verboten\",\"etwas verschoben\"")
        assertEquals(ClipQuestionGenerator.WANTED, parse(wrap(a, a, b, c)).size)
    }

    @Test fun usabilityNeedsEnoughClipText() {
        assertFalse(ClipQuestionGenerator.isUsable("Kurz."))
        assertFalse(ClipQuestionGenerator.isUsable(" ".repeat(400)))
        assertTrue(ClipQuestionGenerator.isUsable(clip))
    }

    @Test fun promptMarksModelOutputAsMaterialAndAsksForVerbatimEvidence() {
        val p = ClipQuestionGenerator.buildPrompt(clip)
        assertTrue(p.contains("WÖRTLICHES Zitat"))
        assertTrue(p.contains(clip))
    }

    @Test fun jsonRoundTripAndKeyDependOnClipAndText() {
        val saved = parse(wrap(q("nur noch ein Jahr dauern")))
        val back = ClipQuestionGenerator.fromJson(ClipQuestionGenerator.toJson(saved))
        assertEquals(saved, back)
        assertNull(ClipQuestionGenerator.fromJson("{\"promptId\":\"old\",\"questions\":[]}"))
        assertNotNull(ClipQuestionGenerator.cacheKey("u", 1, 2, "t"))
        assertFalse(ClipQuestionGenerator.cacheKey("u", 1, 2, "t") == ClipQuestionGenerator.cacheKey("u", 1, 3, "t"))
    }
}
