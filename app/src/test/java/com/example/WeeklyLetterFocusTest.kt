package com.example

import com.example.domain.weeklyletter.WeeklyLetterFocus
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Lane H audit fix (Wochen-Brief real inputs), 3 Dec 2026 (Instinct).
 */
class WeeklyLetterFocusTest {

    @Test
    fun `top mistake theme wins when the journal has one`() {
        assertEquals(
            "Fehlerthema: Grammatik",
            WeeklyLetterFocus.choose(listOf("Grammatik", "Wortwahl"), sessionsThisWeek = 3, dueReviews = 12),
        )
    }

    @Test
    fun `no sessions and no themes asks for a re-entry`() {
        assertEquals(
            "Wiedereinstieg: jeden Tag eine kurze Einheit",
            WeeklyLetterFocus.choose(emptyList(), sessionsThisWeek = 0, dueReviews = 5),
        )
    }

    @Test
    fun `due reviews are named with their real count`() {
        assertEquals(
            "Wortschatz festigen: 7 fällige Wiederholungen",
            WeeklyLetterFocus.choose(emptyList(), sessionsThisWeek = 2, dueReviews = 7),
        )
    }

    @Test
    fun `active week with nothing due keeps the generic line`() {
        assertEquals(
            "Weiter an deinen aktiven Mustern arbeiten.",
            WeeklyLetterFocus.choose(emptyList(), sessionsThisWeek = 4, dueReviews = 0),
        )
    }
}
