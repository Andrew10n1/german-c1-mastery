package com.example

import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceFilters
import com.example.data.resource.ResourceVerificationState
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
}
