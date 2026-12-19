package com.example

import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeRecord
import com.example.domain.weeklyletter.WeeklyBriefFacts
import com.example.domain.weeklyletter.WeeklyBriefWindow
import com.example.domain.weeklyletter.WeeklyLetterComposer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyBriefFactsTest {
    private val window = WeeklyBriefWindow(1_000_000, 2_000_000, 51, 10_000_000, 0)
    private fun mistake(id: String, first: Long, last: Long, mastered: Boolean = false) = MistakeRecord(
        id, MistakeCategory.WORD_CHOICE, "falsch", "richtig", "Beispiel", 3, emptySet(), first, last, mastered = mastered,
    )

    @Test fun countsOnlyObservedCurrentWeekFactsAndDoesNotCallABitOfEvidenceACompletedSession() {
        val c = WeeklyBriefFacts.assemble(window,
            listOf(WeeklyBriefFacts.SessionResult("one", 1_002_000, true),
                WeeklyBriefFacts.SessionResult("one", 1_003_000, true), WeeklyBriefFacts.SessionResult("bad", 1_004_000, false),
                WeeklyBriefFacts.SessionResult("previous", 999_999, true), WeeklyBriefFacts.SessionResult("future", 2_000_001, true)),
            listOf(WeeklyBriefFacts.Stage(1_000_000, 8), WeeklyBriefFacts.Stage(null, 20), WeeklyBriefFacts.Stage(2_000_001, 50)),
            listOf(WeeklyBriefFacts.SavedWord(1_001_000, 2_000_001), WeeklyBriefFacts.SavedWord(999_999, 1_999_999)),
            listOf(mistake("new", 1000, 1002), mistake("another", 1003, 1500), mistake("old", 998, 998, true),
                mistake("inactive", 601, 998), mistake("future", 2001, 2001)),
            { it.category.name },
        )
        assertEquals(1, c.sessionsCompleted)
        assertEquals(8, c.minutesLearned)
        assertEquals(1, c.wordsSaved)
        assertEquals(2, c.mistakesNew)
        assertEquals(1, c.mistakesMastered)
        assertEquals(listOf("WORD_CHOICE"), c.topMistakeThemes)
        val body = WeeklyLetterComposer.compose(c).body
        assertTrue(body.contains("1 Einheit ein bewertetes Ergebnis"))
        assertTrue(body.contains("geschätzt 8 Minuten"))
        assertTrue(body.contains("Journalstand: 1 Eintrag ist als erledigt markiert"))
        assertFalse(body.contains("jetzt als gemeistert"))
    }

    @Test fun futureOrBrokenDueTimestampsNeverBecomeDueReviews() {
        val c = WeeklyBriefFacts.assemble(window, listOf(WeeklyBriefFacts.SessionResult("one", 1_002_000, true)),
            emptyList(), listOf(WeeklyBriefFacts.SavedWord(1_001_000, 2_000_001),
                WeeklyBriefFacts.SavedWord(1_001_000, 0), WeeklyBriefFacts.SavedWord(1_001_000, null)), emptyList()) { "" }
        assertFalse(c.nextWeekFocus.contains("fällige Wiederholungen"))
    }
}
