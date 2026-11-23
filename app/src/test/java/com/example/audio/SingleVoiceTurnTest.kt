package com.example.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SingleVoiceTurnTest {

    @Test
    fun `phrase is the only spoken text, instruction lives in style metadata`() {
        val turn = buildSingleVoiceTurn("Die Umsetzung erfordert einen klaren Plan.")
        assertEquals("Die Umsetzung erfordert einen klaren Plan.", turn.text)
        assertFalse(turn.text.contains("Lies"))
        assertEquals("single", turn.speaker)
        assertEquals(
            "Lies diesen deutschen Satz klar, idiomatisch und mit natürlicher Betonung vor",
            turn.style
        )
    }
}
