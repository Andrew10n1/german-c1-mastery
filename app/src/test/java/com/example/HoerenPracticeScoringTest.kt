package com.example

import com.example.data.curriculum.HoerenPracticeItem
import com.example.data.curriculum.HoerenPracticeSet
import org.junit.Assert.assertEquals
import org.junit.Test

/** Scoring of a Hören-üben set (7 Dec 2026): picks are keyed by item number, unanswered counts as wrong. */
class HoerenPracticeScoringTest {
    private fun item(n: Int, answer: String) = HoerenPracticeItem(
        n, "Frage $n?", mapOf("a" to "eins", "b" to "zwei", "c" to "drei"), answer, "Beleg", id = "p-q$n"
    )

    private val set = HoerenPracticeSet(
        "p", "Artikel", "https://de.wikipedia.org/wiki/X", "https://commons.wikimedia.org/wiki/File:x.ogg", "pas/p.mp3",
        "CC BY-SA 4.0", "CC BY-SA 3.0", listOf(item(1, "a"), item(2, "b"), item(3, "c"), item(4, "a")), "modellgeschätzt", "Audio echt"
    )

    @Test fun nothingAnsweredScoresZero() = assertEquals(0, set.rightCount(emptyMap()))

    @Test fun onlyMatchingLettersCount() = assertEquals(2, set.rightCount(mapOf(1 to "a", 2 to "c", 3 to "c", 4 to "b")))

    @Test fun allRightScoresAll() = assertEquals(4, set.rightCount(mapOf(1 to "a", 2 to "b", 3 to "c", 4 to "a")))

    @Test fun picksForUnknownItemsAreIgnored() = assertEquals(1, set.rightCount(mapOf(1 to "a", 99 to "a")))

    @Test fun draftedFlagDefaultsToTrue() = assertEquals(true, item(1, "a").modelDrafted)
}
