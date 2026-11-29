package com.example

import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceFilters
import com.example.data.resource.ResourceVerificationState
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResourceFiltersTest {
    private val resource = GermanLearningResource(
        id = "1", title = "KI im Arbeitsplatz", sourceName = "ZEIT", url = "https://example.com/a",
        format = GermanResourceFormat.ARTICLE, summaryDe = "Ein Artikel über Technik",
        publishedAt = null, relatedSkills = emptySet(), accessNoteDe = "",
        verificationState = ResourceVerificationState.AVAILABLE
    )

    @Test
    fun `format and saved filters compose`() {
        assertTrue(ResourceFilters(format = GermanResourceFormat.ARTICLE).matches(resource, saved = false))
        assertFalse(ResourceFilters(format = GermanResourceFormat.PODCAST).matches(resource, saved = false))
        assertFalse(ResourceFilters(savedOnly = true).matches(resource, saved = false))
        assertTrue(ResourceFilters(savedOnly = true).matches(resource, saved = true))
    }

    @Test
    fun `verification state filter works`() {
        assertTrue(ResourceFilters(verification = ResourceVerificationState.AVAILABLE).matches(resource, saved = false))
        assertFalse(ResourceFilters(verification = ResourceVerificationState.EXPIRED).matches(resource, saved = false))
    }

    @Test
    fun `topic and source filters work`() {
        assertTrue(ResourceFilters(topic = "Arbeitsplatz").matches(resource, saved = false))
        assertFalse(ResourceFilters(topic = "Sport").matches(resource, saved = false))
        assertTrue(ResourceFilters(source = "zeit").matches(resource, saved = false))
        assertFalse(ResourceFilters(source = "SWR").matches(resource, saved = false))
    }

    // D7 (29 Nov 2026): matches() ignored difficulty, freshness, seenOnly
    // and recommendedOnly. Each now has a test below.

    @Test
    fun `difficulty matches practiceTier, the only difficulty-adjacent signal`() {
        val hard = resource.copy(practiceTier = "HARD_MODE")
        assertTrue(ResourceFilters(difficulty = "hard").matches(hard, saved = false))
        assertTrue(ResourceFilters(difficulty = "HARD_MODE").matches(hard, saved = false))
        assertFalse(ResourceFilters(difficulty = "core").matches(hard, saved = false))
        // No practiceTier means no difficulty signal: a difficulty filter
        // must not match, and no filter must match everything.
        assertFalse(ResourceFilters(difficulty = "hard").matches(resource, saved = false))
        assertTrue(ResourceFilters().matches(resource, saved = false))
    }

    @Test
    fun `freshness NEW uses publishedAt recency, unparseable is not new`() {
        val today = resource.copy(publishedAt = LocalDate.now().toString())
        val rfc1123 = resource.copy(
            publishedAt = ZonedDateTime.now().format(DateTimeFormatter.RFC_1123_DATE_TIME)
        )
        val old = resource.copy(publishedAt = LocalDate.now().minusDays(60).toString())
        val garbage = resource.copy(publishedAt = "gestern irgendwann")
        val newFilter = ResourceFilters(freshness = ResourceFilters.Freshness.NEW)
        assertTrue(newFilter.matches(today, saved = false))
        assertTrue(newFilter.matches(rfc1123, saved = false))
        assertFalse(newFilter.matches(old, saved = false))
        assertFalse(newFilter.matches(garbage, saved = false))
        assertFalse(newFilter.matches(resource, saved = false)) // publishedAt null
        assertTrue(ResourceFilters.isNew(LocalDate.now().minusDays(30).toString()))
        assertFalse(ResourceFilters.isNew(LocalDate.now().minusDays(31).toString()))
    }

    @Test
    fun `seen and recommended filters use the caller-supplied id sets`() {
        val seen = setOf("1")
        assertTrue(ResourceFilters(seenOnly = true).matches(resource, saved = false, seenIds = seen))
        assertFalse(ResourceFilters(seenOnly = true).matches(resource, saved = false, seenIds = setOf("2")))
        assertTrue(ResourceFilters(freshness = ResourceFilters.Freshness.SEEN).matches(resource, saved = false, seenIds = seen))
        assertFalse(ResourceFilters(freshness = ResourceFilters.Freshness.SEEN).matches(resource, saved = false))
        assertTrue(ResourceFilters(recommendedOnly = true).matches(resource, saved = false, recommendedIds = seen))
        assertFalse(ResourceFilters(recommendedOnly = true).matches(resource, saved = false))
        assertTrue(ResourceFilters(freshness = ResourceFilters.Freshness.RECOMMENDED).matches(resource, saved = false, recommendedIds = seen))
        assertFalse(ResourceFilters(freshness = ResourceFilters.Freshness.RECOMMENDED).matches(resource, saved = false))
    }

    @Test
    fun `activeCount counts every field`() {
        assertEquals(0, ResourceFilters().activeCount())
        assertEquals(
            5,
            ResourceFilters(
                difficulty = "hard", freshness = ResourceFilters.Freshness.NEW,
                seenOnly = true, recommendedOnly = true, savedOnly = true
            ).activeCount()
        )
    }
}
