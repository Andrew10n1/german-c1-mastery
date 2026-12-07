package com.example.ui.screens

import com.example.data.curriculum.HoerbuchClip
import com.example.data.curriculum.HoerbuchLabels
import com.example.data.curriculum.HoerbuchLibrary
import com.example.data.curriculum.HoerbuchSentence
import com.example.data.curriculum.HoerbuchWork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which real sentences become shadowing items (7 Dec 2026): 6-22 words and at most 12 s, fixed order. */
class HoerbuchShadowItemsTest {
    private fun sent(words: Int, ms: Long) = HoerbuchSentence((1..words).joinToString(" ") { "wort$it" } + ".", 0, ms, 0)
    private val work = HoerbuchWork("w1", "T", "A", 1911, "r", "https://librivox.org/x/", "https://www.gutenberg.org/ebooks/1", "")
    private val clip = HoerbuchClip(
        "c1", "w1", "K", "R", 60.0, "clips/x.mp3", 0.9, 80, 20.0, 0.1,
        listOf(sent(3, 2000), sent(6, 4000), sent(22, 11000), sent(23, 9000), sent(10, 13000))
    )
    private val lib = HoerbuchLibrary(listOf(work), listOf(clip), HoerbuchLabels("", "", "", ""))

    @Test fun keepsOnlySentencesInTheWordAndTimeWindow() {
        val items = hoerbuchShadowItems(lib)
        assertEquals(2, items.size) // 6 and 22 words fit; 3 too short, 23 too long, 10 words but 13 s
        assertTrue(items.all { it.sentence.text.split(" ").size in 6..22 })
    }

    @Test fun orderIsStableBetweenCalls() {
        assertEquals(hoerbuchShadowItems(lib).map { it.sentence.text }, hoerbuchShadowItems(lib).map { it.sentence.text })
    }

    @Test fun emptyLibraryGivesNoItems() {
        assertTrue(hoerbuchShadowItems(HoerbuchLibrary.EMPTY).isEmpty())
    }
}
