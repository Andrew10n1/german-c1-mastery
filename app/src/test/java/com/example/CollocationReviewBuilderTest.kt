package com.example

import com.example.domain.vocabulary.CollocationEntry
import com.example.domain.vocabulary.CollocationReviewBuilder
import com.example.domain.vocabulary.VocabularyFrequencyRanker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CollocationReviewBuilderTest {

    private fun ranker(vararg ranks: Pair<String, Int>) =
        VocabularyFrequencyRanker(ranks.toMap())

    private fun entry(expression: String) = CollocationEntry(
        expression = expression,
        typeDe = "Nomen-Verb-Verbindung",
        domainDe = "Beruf",
        naturalExampleDe = null,
        clunkyEquivalentDe = null,
        sourceId = "test:$expression",
        typed = true
    )

    @Test
    fun `day window starts at the most frequent expression`() {
        val entries = listOf(entry("zur Debatte stehen"), entry("in Kauf nehmen"), entry("Verständnis zeigen"))
        val ranker = ranker("debatte" to 100, "kauf" to 10, "verständnis" to 5)
        val review = CollocationReviewBuilder.dailyReview(entries, ranker, epochDay = 0L, count = 2)
        assertEquals(listOf("Verständnis zeigen", "in Kauf nehmen"), review.map { it.expression })
    }

    @Test
    fun `later days rotate so expressions return instead of disappearing`() {
        val entries = (1..7).map { entry("Ausdruck $it") }
        val ranker = ranker()
        val day0 = CollocationReviewBuilder.dailyReview(entries, ranker, 0L, count = 3).map { it.expression }
        val day1 = CollocationReviewBuilder.dailyReview(entries, ranker, 1L, count = 3).map { it.expression }
        assertTrue(day0 != day1)
        assertTrue(day0.intersect(day1).isEmpty())
        val day7 = CollocationReviewBuilder.dailyReview(entries, ranker, 7L, count = 3).map { it.expression }
        assertEquals(day0, day7)
    }

    @Test
    fun `windows cover all entries over one rotation`() {
        val entries = (1..5).map { entry("Ausdruck $it") }
        val ranker = ranker()
        val seen = (0L..4L).flatMap { day ->
            CollocationReviewBuilder.dailyReview(entries, ranker, day, count = 2).map { it.expression }
        }.toSet()
        assertEquals(entries.map { it.expression }.toSet(), seen)
    }

    @Test
    fun `fewer entries than requested returns all and empty input stays empty`() {
        val ranker = ranker()
        val two = CollocationReviewBuilder.dailyReview(listOf(entry("a"), entry("b")), ranker, 0L, count = 5)
        assertEquals(2, two.size)
        assertTrue(CollocationReviewBuilder.dailyReview(emptyList(), ranker, 0L, count = 3).isEmpty())
    }

    @Test
    fun `transfer task reuses one review entry in an authored unfamiliar situation`() {
        val review = listOf(entry("zur Debatte stehen"), entry("in Kauf nehmen"))
        val task = CollocationReviewBuilder.transferTask(review, epochDay = 3L)
        assertTrue(review.map { it.expression }.contains(task!!.expression))
        assertTrue(task.situationDe.isNotBlank())
        assertTrue(task.promptDe.contains(task.expression))
        assertTrue(task.promptDe.contains(task.situationDe))
    }

    @Test
    fun `transfer task names the clunky equivalent when one is authored`() {
        val withClunky = entry("Verständnis zeigen").copy(clunkyEquivalentDe = "ich verstehe dich")
        val task = CollocationReviewBuilder.transferTask(listOf(withClunky), epochDay = 0L)
        assertTrue(task!!.promptDe.contains("ich verstehe dich"))
    }

    @Test
    fun `empty review set has no transfer task`() {
        assertEquals(null, CollocationReviewBuilder.transferTask(emptyList(), 0L))
    }
}
