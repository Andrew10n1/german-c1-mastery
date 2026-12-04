package com.example

import com.example.data.curriculum.ExamTaskBankLoader
import com.example.data.curriculum.ExamTaskFormat
import com.example.data.curriculum.ExamTaskSkill
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Parser edge cases for the Lesen Teile 2-4 and Hören clip banks (4 Dec 2026, Instinct). */
class ExamTaskBankLoaderTest {
    private fun q(id: String, correct: Int, options: String? = """["a","b","c"]""") =
        """{"id":"$id","stemDe":"s","correctIndex":$correct,"explanationDe":"e"${if (options != null) ""","options":$options""" else ""}}"""

    private fun task(
        id: String, format: String, skill: String = "LESEN", extra: String = "", questions: String
    ) = """{"id":"$id","skill":"$skill","teil":2,"format":"$format","domain":"D","titleDe":"t",""" +
        """"instructionDe":"i",$extra"questions":[$questions]}"""

    private fun root(vararg tasks: String) = JSONObject("""{"tasks":[${tasks.joinToString(",")}]}""")

    @Test fun validMcTaskParses() {
        val t = ExamTaskBankLoader.parse(
            root(task("a", "MC", extra = """"passageDe":"Text",""", questions = q("a1", 1))), ExamTaskSkill.LESEN
        )
        assertEquals(1, t.size)
        assertEquals(ExamTaskFormat.MC, t[0].format)
        assertEquals(3, t[0].questions[0].options.size)
    }

    @Test fun badTaskIsDroppedAndOthersSurvive() {
        val t = ExamTaskBankLoader.parse(
            root(
                task("bad", "MC", extra = """"passageDe":"Text",""", questions = q("b1", 9)),
                task("good", "MC", extra = """"passageDe":"Text",""", questions = q("g1", 0))
            ), ExamTaskSkill.LESEN
        )
        assertEquals(listOf("good"), t.map { it.id })
    }

    @Test fun duplicateTaskIdKeepsFirst() {
        val a = task("dup", "MC", extra = """"passageDe":"Eins",""", questions = q("x", 0))
        val b = task("dup", "MC", extra = """"passageDe":"Zwei",""", questions = q("y", 0))
        val t = ExamTaskBankLoader.parse(root(a, b), ExamTaskSkill.LESEN)
        assertEquals(1, t.size)
        assertEquals("Eins", t[0].passageDe)
    }

    @Test fun wrongSkillAndMissingTextAreRejected() {
        assertTrue(ExamTaskBankLoader.parse(
            root(task("h", "MC", skill = "HOEREN", extra = """"transcriptDe":"x",""", questions = q("h1", 0))),
            ExamTaskSkill.LESEN
        ).isEmpty())
        assertTrue(ExamTaskBankLoader.parse(
            root(task("l", "MC", questions = q("l1", 0))), ExamTaskSkill.LESEN
        ).isEmpty())
        assertTrue(ExamTaskBankLoader.parse(
            root(task("h2", "MC", skill = "HOEREN", questions = q("h21", 0))), ExamTaskSkill.HOEREN
        ).isEmpty())
    }

    @Test fun richtigFalschNeedsExactlyTwoOptions() {
        val ok = task("rf", "RICHTIG_FALSCH", "HOEREN", """"transcriptDe":"x",""", q("r1", 0, """["richtig","falsch"]"""))
        val bad = task("rf2", "RICHTIG_FALSCH", "HOEREN", """"transcriptDe":"x",""", q("r2", 0, """["a","b","c"]"""))
        assertEquals(listOf("rf"), ExamTaskBankLoader.parse(root(ok, bad), ExamTaskSkill.HOEREN).map { it.id })
    }

    @Test fun duplicateOptionsAreRejected() {
        val t = task("d", "MC", extra = """"passageDe":"x",""", questions = q("d1", 0, """["a","a","b"]"""))
        assertTrue(ExamTaskBankLoader.parse(root(t), ExamTaskSkill.LESEN).isEmpty())
    }

    @Test fun satzergaenzungNeedsMarkersPoolSurplusAndDistinctAnswers() {
        val pool = """"pool":["p0","p1","p2"],"""
        val ok = task("s", "SATZERGAENZUNG", extra = """"passageDe":"A [1] B [2] C",$pool""",
            questions = q("s1", 0, null) + "," + q("s2", 2, null))
        val missingMarker = task("s2", "SATZERGAENZUNG", extra = """"passageDe":"A [1] B",$pool""",
            questions = q("m1", 0, null) + "," + q("m2", 1, null))
        val reused = task("s3", "SATZERGAENZUNG", extra = """"passageDe":"A [1] B [2]",$pool""",
            questions = q("u1", 1, null) + "," + q("u2", 1, null))
        val noSurplus = task("s4", "SATZERGAENZUNG", extra = """"passageDe":"A [1] B [2]","pool":["p0","p1"],""",
            questions = q("n1", 0, null) + "," + q("n2", 1, null))
        val ids = ExamTaskBankLoader.parse(root(ok, missingMarker, reused, noSurplus), ExamTaskSkill.LESEN).map { it.id }
        assertEquals(listOf("s"), ids)
        val parsed = ExamTaskBankLoader.parse(root(ok), ExamTaskSkill.LESEN)[0]
        assertEquals(listOf("p0", "p1", "p2"), parsed.questions[1].options)
    }

    @Test fun missingTasksArrayServesEmpty() {
        assertTrue(ExamTaskBankLoader.parse(JSONObject("{}"), ExamTaskSkill.LESEN).isEmpty())
    }
}
