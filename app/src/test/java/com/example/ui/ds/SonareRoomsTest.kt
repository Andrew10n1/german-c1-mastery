package com.example.ui.ds

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Room colour worlds (owner decision 12 Dec 2026): distinct worlds, signature ink readable on canvas. */
class SonareRoomsTest {
    private fun lum(c: androidx.compose.ui.graphics.Color): Double {
        fun ch(v: Float): Double = if (v <= 0.03928f) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
        return 0.2126 * ch(c.red) + 0.7152 * ch(c.green) + 0.0722 * ch(c.blue)
    }

    @Test fun everyRoomHasItsOwnWorld() {
        assertEquals(4, SonareRooms.all.map { it.glow }.toSet().size)
        assertEquals(4, SonareRooms.all.map { it.ink }.toSet().size)
    }

    @Test fun signatureInkReadsOnCanvas() {
        val canvas = lum(SonareColor.Canvas)
        for (room in SonareRooms.all) {
            val ratio = (lum(room.ink) + 0.05) / (canvas + 0.05)
            assertTrue("${room.name} ink on canvas is $ratio:1", ratio >= 4.5)
        }
    }
}
