package com.example

import com.example.data.resource.Fachgebiet
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.InterestTopics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Interest and Fachgebiet tagging (3 Dec 2026, Instinct).
class InterestFieldTaggingTest {
    private fun res(title: String, summary: String = "", topics: Set<String> = emptySet()) = GermanLearningResource(
        id = title, title = title, sourceName = "Test", url = "https://example.org/$title",
        format = GermanResourceFormat.ARTICLE, summaryDe = summary, publishedAt = null,
        relatedSkills = emptySet(), accessNoteDe = "", topics = topics
    )

    @Test fun feedTopicsCountEvenWithoutKeywords() {
        assertTrue(InterestTopics.matches(res("Nachrichten", topics = setOf("Sport")), setOf("Sport")))
    }

    @Test fun keywordsTagTitleAndSummary() {
        val r = res("Trainer vor dem Spieltag in der Bundesliga")
        assertTrue(InterestTopics.matches(r, setOf("Sport")))
        assertFalse(InterestTopics.matches(r, setOf("Kultur")))
    }

    @Test fun noInterestsMatchesNothing() {
        assertEquals(0, InterestTopics.matchCount(res("Fußball"), emptySet()))
    }

    @Test fun twoMatchedTopicsOutrankOne() {
        val both = res("Klimaforschung", "Neue Studie zu Energie", setOf("Umwelt"))
        val one = res("Klimaforschung", "", setOf("Umwelt"))
        val sel = setOf("Umwelt", "Wissenschaft")
        assertTrue(InterestTopics.matchCount(both, sel) > InterestTopics.matchCount(one, sel))
    }

    @Test fun fieldsAddTheirTopicsToInterests() {
        val eff = Fachgebiet.effectiveInterests(setOf("Kultur"), setOf("ENGINEERING_AUTOMOTIVE", "FOOTBALL_COACHING"))
        assertEquals(setOf("Kultur", "Technologie", "Wirtschaft", "Sport", "Gesellschaft"), eff)
    }

    @Test fun unknownFieldIdsAreIgnored() {
        assertEquals(emptySet<String>(), Fachgebiet.effectiveInterests(emptySet(), setOf("NOPE")))
    }

    @Test fun everyFieldTopicIsARealInterestTopic() {
        Fachgebiet.ALL.forEach { f -> assertTrue(f.id, InterestTopics.ALL.containsAll(f.topics)) }
    }
}
