package com.example

import com.example.data.curriculum.PlacementBankLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PlacementOptionShuffleTest {
    private val options = listOf("richtig", "falsch eins", "falsch zwei", "falsch drei")

    @Test fun correctAnswerFollowsItsOption() {
        for (id in listOf("p1", "p2", "p3", "placement_konjunktiv_04")) {
            val (shuffled, idx) = PlacementBankLoader.shuffleOptions(id, options, 0)
            assertEquals("richtig", shuffled[idx])
            assertEquals(options.toSet(), shuffled.toSet())
        }
    }

    @Test fun orderIsStableForTheSameItem() {
        assertEquals(PlacementBankLoader.shuffleOptions("p1", options, 2), PlacementBankLoader.shuffleOptions("p1", options, 2))
    }

    @Test fun differentItemsDoNotAllKeepTheKeyAtA() {
        val positions = (1..19).map { PlacementBankLoader.shuffleOptions("placement_$it", options, 0).second }.toSet()
        assertNotEquals(setOf(0), positions)
    }
}
