package com.example

import com.example.data.curriculum.ExamTaskBankLoader
import com.example.data.curriculum.ExamTaskSkill
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Attribution fields (licence, sourceUrl) on the Lesen/Hören bank tasks (4 Dec 2026, Instinct):
 * human free-licence replacements will carry them per task; machine-written banks stay unreplaced
 * and the fields stay null. Inline hand-written fixture, not exam content.
 */
class ExamTaskBankAttributionTest {

    private fun root(task: String) = JSONObject("""{"tasks":[$task]}""")

    private fun task(id: String, attribution: String) =
        """{"id":"$id","skill":"LESEN","teil":2,"format":"MC","domain":"D","titleDe":"t",""" +
            """"instructionDe":"i","passageDe":"Text",$attribution""" +
            """"questions":[{"id":"${id}1","stemDe":"s","correctIndex":0,"explanationDe":"e","options":["a","b","c"]}]}"""

    @Test
    fun attributionParses() {
        val t = ExamTaskBankLoader.parse(
            root(task("a", """"licence":"CC BY-SA 4.0","sourceUrl":"https://example.org/a",""")),
            ExamTaskSkill.LESEN
        )
        assertEquals(1, t.size)
        assertEquals("CC BY-SA 4.0", t[0].licence)
        assertEquals("https://example.org/a", t[0].sourceUrl)
    }

    @Test
    fun missingAttributionStaysNull() {
        val t = ExamTaskBankLoader.parse(root(task("b", "")), ExamTaskSkill.LESEN)
        assertEquals(1, t.size)
        assertNull(t[0].licence)
        assertNull(t[0].sourceUrl)
    }
}
