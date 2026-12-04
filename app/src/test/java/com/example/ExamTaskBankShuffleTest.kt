package com.example

import com.example.data.curriculum.ExamTaskBankLoader
import com.example.data.curriculum.ExamTaskFormat
import com.example.data.curriculum.ExamTaskSkill
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Shuffle on load keeps every answer pointing at the same text; Zuordnung parses (4 Dec 2026, Instinct). */
class ExamTaskBankShuffleTest {
    private val zuordnung = JSONObject("""{"tasks":[{"id":"z","skill":"LESEN","teil":4,"format":"ZUORDNUNG","domain":"D",
        "titleDe":"t","instructionDe":"i","passageDe":"Texte A bis D","pool":["A","B","C","D","E"],
        "questions":[
          {"id":"z1","stemDe":"Aussage 1","correctIndex":3,"explanationDe":"Weil D es sagt, und nicht A."},
          {"id":"z2","stemDe":"Aussage 2","correctIndex":0,"explanationDe":"Weil A es sagt, und nicht B."}]}]}""")

    @Test fun zuordnungParsesAndRejectsReusedEntries() {
        val ok = ExamTaskBankLoader.parse(zuordnung, ExamTaskSkill.LESEN)
        assertEquals(ExamTaskFormat.ZUORDNUNG, ok[0].format)
        val reused = JSONObject(zuordnung.toString().replace("\"correctIndex\":0", "\"correctIndex\":3"))
        assertTrue(ExamTaskBankLoader.parse(reused, ExamTaskSkill.LESEN).isEmpty())
    }

    @Test fun shuffledPoolKeepsAnswersAndSharedOrder() {
        val plain = ExamTaskBankLoader.parse(zuordnung, ExamTaskSkill.LESEN)[0]
        var moved = false
        for (seed in 1..20) {
            val t = ExamTaskBankLoader.parse(zuordnung, ExamTaskSkill.LESEN, Random(seed))[0]
            assertEquals(t.questions[0].options, t.questions[1].options)
            assertEquals(plain.questions.map { it.options[it.correctIndex] }, t.questions.map { it.options[it.correctIndex] })
            if (t.questions[0].options != plain.questions[0].options) moved = true
        }
        assertTrue("some seed must change the order", moved)
    }

    @Test fun shuffledMcKeepsCorrectTextAndRichtigFalschKeepsOrder() {
        for (skill in listOf(ExamTaskBankLoader.loadLesen(null, null), ExamTaskBankLoader.loadHoeren(null, null))) {
            val shuffledOnes = if (skill.firstOrNull()?.skill == ExamTaskSkill.LESEN) ExamTaskBankLoader.loadLesen(null, Random(7))
            else ExamTaskBankLoader.loadHoeren(null, Random(7))
            assertEquals(skill.size, shuffledOnes.size)
            skill.zip(shuffledOnes).forEach { (a, b) ->
                assertEquals(a.id, b.id)
                a.questions.zip(b.questions).forEach { (qa, qb) ->
                    assertEquals(qa.options[qa.correctIndex], qb.options[qb.correctIndex])
                    assertEquals(qa.options.toSet(), qb.options.toSet())
                    if (a.format == ExamTaskFormat.RICHTIG_FALSCH) assertEquals(qa.options, qb.options)
                }
            }
        }
    }

    @Test fun differentSeedsGiveDifferentMcOrders() {
        val a = ExamTaskBankLoader.loadHoeren(null, Random(1)).filter { it.format == ExamTaskFormat.MC }
        val b = ExamTaskBankLoader.loadHoeren(null, Random(2)).filter { it.format == ExamTaskFormat.MC }
        assertNotEquals(a.flatMap { t -> t.questions.map { it.options } }, b.flatMap { t -> t.questions.map { it.options } })
    }
}
