package com.example.audio

import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PodcastFeedPickerTest {
    private val feeds get() = PodcastFeedCatalog.feeds

    @Test fun libraryIsLargeUniqueAndHttps() {
        assertTrue("many feeds", feeds.size >= 100)
        assertEquals(feeds.size, feeds.map { it.id.lowercase() }.toSet().size)
        assertEquals(feeds.size, feeds.map { it.rssUrl }.toSet().size)
        feeds.forEach { assertTrue("${it.id} https", it.rssUrl.startsWith("https://")) }
    }

    @Test fun baseOrderIsKept() {
        assertEquals("dlfnova_history", feeds.first().id)
        assertEquals("br_radiowissen", feeds.last().id)
    }

    @Test fun speakingGapPrefersInterviewAndSocietyFeeds() {
        val picks = PodcastFeedPicker.pick(feeds, listOf(C1SkillDomain.SPEAKING), count = 8, seed = 1)
        assertEquals(8, picks.size)
        assertTrue(picks.all { f -> f.tags.any { it == "INTERVIEW" || it == "GESELLSCHAFT" } })
    }

    @Test fun sameSeedSameListAndUsedFeedsSinkAndInterestsPull() {
        val a = PodcastFeedPicker.pick(feeds, listOf(C1SkillDomain.LISTENING), count = 6, seed = 7)
        assertEquals(a, PodcastFeedPicker.pick(feeds, listOf(C1SkillDomain.LISTENING), count = 6, seed = 7))
        val b = PodcastFeedPicker.pick(feeds, listOf(C1SkillDomain.LISTENING), usedFeedIds = a.map { it.id }.toSet(), count = 6, seed = 7)
        assertTrue("used feeds are replaced", b.none { it in a })
        val geschichte = PodcastFeedPicker.pick(feeds, emptyList(), interestTags = setOf("geschichte"), count = 5, seed = 3)
        assertTrue(geschichte.all { "GESCHICHTE" in it.tags })
    }
}
