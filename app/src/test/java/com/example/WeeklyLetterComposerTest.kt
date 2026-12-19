package com.example

import com.example.domain.weeklyletter.WeeklyLetterComposer
import com.example.domain.weeklyletter.WeeklyLetterContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lane H (new features), 2 Dec 2026 (Instinct): Wochen-Brief composer tests.
 */
class WeeklyLetterComposerTest {

    private val active = WeeklyLetterContext(
        learnerName = "Andrew",
        weekLabel = "KW 49",
        sessionsCompleted = 5,
        minutesLearned = 140,
        wordsSaved = 23,
        mistakesNew = 4,
        mistakesMastered = 2,
        topMistakeThemes = listOf("Genus", "Wortstellung"),
        nextWeekFocus = "Hörverstehen: Nachrichten",
    )

    @Test
    fun `letter carries the real numbers, nothing invented`() {
        val letter = WeeklyLetterComposer.compose(active)
        assertEquals("Dein Wochenbrief (KW 49)", letter.subject)
        assertTrue(letter.body.contains("5 Einheiten"))
        assertTrue(letter.body.contains("140 Minuten"))
        assertTrue(letter.body.contains("23 neue Wörter"))
        assertTrue(letter.body.contains("Journalstand: 2 Einträge sind als erledigt markiert"))
        assertTrue(letter.body.contains("Genus, Wortstellung"))
        assertTrue(letter.body.contains("Hörverstehen: Nachrichten"))
        assertTrue(letter.offlineFallback)
    }

    @Test
    fun `singular forms are grammatically correct`() {
        val letter = WeeklyLetterComposer.compose(
            active.copy(sessionsCompleted = 1, wordsSaved = 1, mistakesMastered = 1),
        )
        assertTrue(letter.body.contains("1 Einheit "))
        assertTrue(letter.body.contains("1 neues Wort ist"))
        assertTrue(letter.body.contains("1 Eintrag ist als erledigt markiert"))
    }

    @Test
    fun `quiet week gets an honest re-entry line without fake numbers`() {
        val letter = WeeklyLetterComposer.compose(
            active.copy(sessionsCompleted = 0, minutesLearned = 0, wordsSaved = 0, mistakesNew = 0, mistakesMastered = 0, topMistakeThemes = emptyList()),
        )
        assertTrue(letter.body.contains("Wiedereinstieg"))
        assertFalse(letter.body.contains("0 Einheiten"))
        assertFalse(letter.body.contains("0 Minuten"))
    }

    @Test
    fun `greeting and closing address the learner directly`() {
        val letter = WeeklyLetterComposer.compose(active)
        assertTrue(letter.body.startsWith("Hallo Andrew,"))
        assertTrue(letter.body.trimEnd().endsWith("dein Coach"))
    }

    @Test
    fun `ai prompt is self-contained and forbids invention`() {
        val prompt = WeeklyLetterComposer.aiPrompt(active)
        assertTrue(prompt.contains("nichts erfinden"))
        assertTrue(prompt.contains("Andrew"))
        assertTrue(prompt.contains("Einheiten: 5"))
        assertTrue(prompt.contains("Häufigste Fehlerthemen: Genus, Wortstellung"))
    }

    @Test
    fun `ai prompt omits themes line when there are none`() {
        val prompt = WeeklyLetterComposer.aiPrompt(active.copy(topMistakeThemes = emptyList()))
        assertFalse(prompt.contains("Fehlerthemen"))
    }
}
