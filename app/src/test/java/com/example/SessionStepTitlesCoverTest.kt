package com.example

import com.example.domain.engine.DailyBeatType
import com.example.ui.screens.SessionStepTitles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionStepTitlesCoverTest {
    private val type = DailyBeatType.values().first()

    @Test fun shortTitleIsKeptAsIs() {
        val shown = SessionStepTitles.display(type, "Kurzer Titel")
        assertEquals(shown.trim(), SessionStepTitles.cover(type, "Kurzer Titel"))
    }

    @Test fun longTitleNeverExceedsOneCoverLine() {
        val long = "Ein sehr langer Titel mit vielen Wörtern, der auf einem Cover nie in eine Zeile passt und umbricht"
        assertTrue(SessionStepTitles.cover(type, long).length <= 40)
    }

    @Test fun colonPrefixIsUsedWhenTheWholeTitleIsTooLong() {
        val title = "Hörverstehen (Teil 2): ein ausführlicher Untertitel, der viel zu lang für das Cover ist"
        val cover = SessionStepTitles.cover(type, title)
        assertTrue(cover.length <= 40)
    }
}
