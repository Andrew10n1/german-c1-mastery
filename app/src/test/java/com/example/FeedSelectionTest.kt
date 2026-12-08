package com.example

import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceFeed
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedSelectionTest {
    private fun feed(id: String, skills: Set<C1SkillDomain>, topics: Set<String> = emptySet()) = ResourceFeed(
        id = id, name = id, feedUrl = "https://example.org/$id.xml", allowedHosts = setOf("example.org"),
        format = GermanResourceFormat.PODCAST, relatedSkills = skills, accessNoteDe = "", topics = topics
    )

    private val core = listOf(feed("core_a", setOf(C1SkillDomain.LISTENING)), feed("core_b", setOf(C1SkillDomain.READING)))
    private val library = (1..60).map { n ->
        feed("lib_$n", if (n % 3 == 0) setOf(C1SkillDomain.SPEAKING) else setOf(C1SkillDomain.LISTENING), if (n % 5 == 0) setOf("Wirtschaft") else setOf("Kultur"))
    }

    @Test fun alwaysKeepsCoreAndCapsTheLibrary() {
        val picked = GermanLearningResourceDiscovery.selectFeedsToFetch(core + library, null, emptySet(), 1L, limit = 10)
        assertTrue(picked.containsAll(core))
        assertEquals(12, picked.size)
    }

    @Test fun weakSkillAndInterestPullMatchingFeedsIn() {
        val picked = GermanLearningResourceDiscovery.selectFeedsToFetch(core + library, C1SkillDomain.SPEAKING, setOf("wirtschaft"), 4L, limit = 10)
            .filter { it.id.startsWith("lib_") }
        assertEquals(10, picked.size)
        assertTrue("speaking feeds dominate", picked.count { C1SkillDomain.SPEAKING in it.relatedSkills } >= 8)
    }

    @Test fun deterministicPerSeedAndRotatesWithTheDay() {
        val a = GermanLearningResourceDiscovery.selectFeedsToFetch(core + library, null, emptySet(), 10L, limit = 10)
        assertEquals(a, GermanLearningResourceDiscovery.selectFeedsToFetch(core + library, null, emptySet(), 10L, limit = 10))
        val b = GermanLearningResourceDiscovery.selectFeedsToFetch(core + library, null, emptySet(), 11L, limit = 10)
        assertTrue("another day shows other feeds", a != b)
    }

    @Test fun withoutLibraryFeedsNothingChanges() {
        assertEquals(core, GermanLearningResourceDiscovery.selectFeedsToFetch(core, C1SkillDomain.LISTENING, emptySet(), 3L))
    }
}
