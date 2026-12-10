package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TranscriptExerciseGeneratorTest {

    private val transcript = """
        Ja also, ich sag mal, das Ganze ist schon ein bisschen tricky, oder? Wir haben gestern mit den Leuten
        vom Amt telefoniert, und die meinten lapidar, das dauert eben. Typisch Bürokratie, denkt man sich dann.
        Aber im Kern geht es um die Wasserqualität in den Seen, und da sind die Messwerte ziemlich eindeutig:
        Der Phosphorgehalt ist seit den Neunzigern deutlich gesunken, sagt die Forscherin. Klingt erstmal gut,
        aber sie warnt gleichzeitig, dass der Klimawandel die Seen von unten aufwühlt, bildlich gesprochen.
        Ich find's krass, wie wenig das in der Öffentlichkeit ankommt. Die Behörde müsste da viel transparenter
        kommunizieren, sonst verlieren die Leute das Vertrauen. Am Ende des Gesprächs wird nochmal betont,
        dass Freiwillige beim Monitoring helfen können, wenn sie sich melden.
    """.trimIndent().repeat(2)

    private fun payload(registerEvidence: String, vocabTarget: String, vocabEvidence: String) = """
        {"register":[{"question":"In welchem Register steht die Wendung „Ich find's krass“?","answerIndex":0,"evidence":"$registerEvidence"}],
         "vocab":[{"question":"Was bedeutet „lapidar“ in diesem Zusammenhang?","target":"$vocabTarget","options":["beiläufig und ohne große Erklärung","sehr ausführlich und feierlich","böswillig und verletzend"],"answerIndex":0,"evidence":"$vocabEvidence"}]}
    """.trimIndent()

    @Test fun acceptsEvidenceVerifiedExercises() {
        val reg = "Ich find's krass, wie wenig das in der Öffentlichkeit ankommt."
        val voc = "die meinten lapidar, das dauert eben. Typisch Bürokratie"
        val out = TranscriptExerciseGenerator.parse(payload(reg, "lapidar", voc), transcript, seed = 7)
        assertEquals(2, out.size)
        val r = out.single { it.kind == TranscriptExerciseKind.REGISTER }
        assertEquals("umgangssprachlich", r.answer)
        val v = out.single { it.kind == TranscriptExerciseKind.VOCAB }
        assertEquals("lapidar", v.target)
        assertTrue(v.answer.contains("beiläufig"))
    }

    @Test fun dropsExerciseWhoseEvidenceIsNotInTheTranscript() {
        val voc = "die meinten lapidar, das dauert eben. Typisch Bürokratie"
        val out = TranscriptExerciseGenerator.parse(
            payload("Dieser Satz steht nirgendwo im Transkript, er ist erfunden.", "lapidar", voc), transcript)
        assertEquals(1, out.size)
        assertEquals(TranscriptExerciseKind.VOCAB, out.single().kind)
    }

    @Test fun dropsVocabWhoseTargetIsNotInTheTranscript() {
        val reg = "Ich find's krass, wie wenig das in der Öffentlichkeit ankommt."
        val voc = "die meinten lapidar, das dauert eben. Typisch Bürokratie"
        val out = TranscriptExerciseGenerator.parse(payload(reg, "epistemologisch", voc), transcript)
        assertEquals(1, out.size)
        assertEquals(TranscriptExerciseKind.REGISTER, out.single().kind)
    }

    @Test fun malformedJsonYieldsEmpty() {
        assertEquals(emptyList<TranscriptExercise>(), TranscriptExerciseGenerator.parse("kein json", transcript))
        assertEquals(emptyList<TranscriptExercise>(), TranscriptExerciseGenerator.parse("""{"register":[]}""", transcript))
    }

    @Test fun promptBoundsTranscriptAndDemandsVerbatimEvidence() {
        val p = TranscriptExerciseGenerator.buildPrompt("x".repeat(20_000))
        assertTrue(p.length < 20_000)
        assertTrue(p.contains("WÖRTLICHES Zitat"))
        assertTrue(p.contains("umgangssprachlich"))
        assertTrue(TranscriptExerciseGenerator.isLongEnough(transcript))
    }
}

class TranscriptExerciseCacheTest {

    @get:Rule val tmp = TemporaryFolder()

    private val transcript = "Ein ausreichend langes Transkript. ".repeat(40)

    private val set = listOf(
        TranscriptExercise(TranscriptExerciseKind.REGISTER, "Register?", listOf("umgangssprachlich", "neutral", "formell"), 0, "eins"),
        TranscriptExercise(TranscriptExerciseKind.VOCAB, "Bedeutung?", listOf("a", "b", "c"), 1, "zwei", "wort"),
        TranscriptExercise(TranscriptExerciseKind.VOCAB, "Bedeutung 2?", listOf("a", "b", "c"), 2, "drei", "wortzwei")
    )

    @Test fun roundTripKeepsSetAndKeyCoversPrompt() {
        val cache = TranscriptExerciseCache(tmp.newFolder())
        cache.save(transcript, set)
        val loaded = cache.load(transcript)
        assertEquals(set.map { it.question }, loaded!!.map { it.question })
        assertEquals("wort", loaded.first { it.kind == TranscriptExerciseKind.VOCAB }.target)
        // A different transcript is a cache miss (surrounding whitespace does not count as different).
        assertEquals(null, cache.load(transcript + "anders"))
    }

    @Test fun undersizedSetIsNeitherSavedNorLoaded() {
        val cache = TranscriptExerciseCache(tmp.newFolder())
        cache.save(transcript, set.take(2))
        assertEquals(null, cache.load(transcript))
    }
}
