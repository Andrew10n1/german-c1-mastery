package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class GrammarTagLabelTest {

    @Test
    fun `machine tokens become learner-facing labels`() {
        assertEquals("Substantiv · Engineering", grammarTagDisplayLabel("NOUN_ENGINEERING"))
        assertEquals("Substantiv · Amt", grammarTagDisplayLabel("NOUN_AMT"))
        assertEquals("Redemittel · Uni-Verwaltung", grammarTagDisplayLabel("PHRASE_UNI_ADMIN"))
        assertEquals("Verb · Uni-Verwaltung", grammarTagDisplayLabel("VERB_UNI_ADMIN"))
        assertEquals("Adjektiv · Coaching", grammarTagDisplayLabel("ADJ_COACHING"))
    }

    @Test
    fun `human readable tags pass through unchanged`() {
        assertEquals("Funktionsverbgefüge (+ Akk.)", grammarTagDisplayLabel("Funktionsverbgefüge (+ Akk.)"))
        assertEquals("Eigenes Wort", grammarTagDisplayLabel("Eigenes Wort"))
        assertEquals("Fußball U15 · Offensiv", grammarTagDisplayLabel("Fußball U15 · Offensiv"))
    }

    @Test
    fun `no label ever shows a raw snake case token`() {
        val rawTokens = listOf(
            "NOUN_ENGINEERING", "NOUN_COACHING", "NOUN_AMT", "ADJ_COACHING",
            "VERB_UNI_ADMIN", "PHRASE_AMT", "PHRASE_DEADLINE", "PHRASE_FEEDBACK",
            "PHRASE_FORMAL", "PHRASE_HOUSING", "PHRASE_MEETING", "PHRASE_TEAM",
            "PHRASE_UNI", "PHRASE_UNI_ADMIN", "COACHING", "ENGINEERING",
            "UNIVERSITY", "WORKPLACE"
        )
        for (token in rawTokens) {
            val label = grammarTagDisplayLabel(token)
            assertFalse("label for $token must not contain underscores", label.contains('_'))
            assertFalse("label for $token must not be the raw token", label == token)
        }
    }

    @Test
    fun `unknown future machine token still never shows underscores`() {
        val label = grammarTagDisplayLabel("NOUN_SOME_NEW_TRACK")
        assertEquals("Substantiv · Some New Track", label)
    }
}
