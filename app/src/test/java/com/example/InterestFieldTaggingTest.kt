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
        val both = res("Neue Studie zur Heimat", "", setOf("Umwelt"))
        val one = res("Nachrichten", "", setOf("Umwelt"))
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

// Proof harness for the personalisation spine: two profiles must produce different output.
class PersonalisationProfileTest {
    private val autoCoach = com.example.data.resource.PersonalisationProfile(
        fields = mapOf("ENGINEERING_AUTOMOTIVE" to 50, "FOOTBALL_COACHING" to 50)
    )
    private val lawIt = com.example.data.resource.PersonalisationProfile(
        fields = mapOf("LAW" to 50, "IT_SOFTWARE" to 50)
    )
    private data class Item(val name: String, val tags: Set<String>)
    private val items = listOf(
        Item("Vertrag prüfen", setOf("LAW")),
        Item("Getriebe erklären", setOf("ENGINEERING_AUTOMOTIVE")),
        Item("Training planen", setOf("FOOTBALL_COACHING")),
        Item("Schnittstelle dokumentieren", setOf("IT_SOFTWARE")),
        Item("Neutral", emptySet())
    )

    @Test fun differentProfilesPickDifferentHeads() {
        val a = autoCoach.pick(items, limit = 2) { it.tags }.map { it.name }.toSet()
        val b = lawIt.pick(items, limit = 2) { it.tags }.map { it.name }.toSet()
        assertEquals(setOf("Getriebe erklären", "Training planen"), a)
        assertEquals(setOf("Vertrag prüfen", "Schnittstelle dokumentieren"), b)
    }

    @Test fun sameProfileSameOutput() {
        assertEquals(autoCoach.pick(items) { it.tags }, autoCoach.pick(items) { it.tags })
    }

    @Test fun emptyProfileKeepsOrder() {
        assertEquals(items, com.example.data.resource.PersonalisationProfile().pick(items) { it.tags })
    }

    @Test fun requireMatchDropsNeutral() {
        assertFalse(autoCoach.pick(items, requireMatch = true) { it.tags }.any { it.name == "Neutral" })
    }

    @Test fun weightedRotationFavoursHeavierField() {
        val p = com.example.data.resource.PersonalisationProfile(
            fields = mapOf("ENGINEERING_AUTOMOTIVE" to 75, "FOOTBALL_COACHING" to 25)
        )
        val ids = (0 until 4).map { p.fieldFor(it)!!.id }
        assertEquals(3, ids.count { it == "ENGINEERING_AUTOMOTIVE" })
    }

    @Test fun registerFollowsStyleWeights() {
        val std = com.example.data.resource.PersonalisationProfile()
        assertEquals(com.example.data.resource.Register.NEUTRAL, std.registerFor(0))
        val both = com.example.data.resource.PersonalisationProfile(styles = mapOf("STANDARD" to 50, "UMGANGSSPRACHE" to 50))
        val regs = (0 until 4).map { both.registerFor(it) }.toSet()
        assertEquals(setOf(com.example.data.resource.Register.NEUTRAL, com.example.data.resource.Register.INFORMELL), regs)
    }

    @Test fun mixLabelShowsShares() {
        assertEquals("Ingenieur  ·  Fußball-Coaching", autoCoach.mixLabel().replace(" 50", ""))
    }

    @Test fun payoffLineNamesFieldsAndCounts() {
        val line = autoCoach.payoffLine(readings = 2, speakingRounds = 1)
        assertEquals("Heute: 2 Lesetexte zu Automotive und Fußball-Coaching, 1 Sprechrunde", line)
        assertEquals("", com.example.data.resource.PersonalisationProfile().payoffLine(2, 1))
    }

    @Test fun fieldSuggestionEveryTwoWeeksOnly() {
        val sel = setOf("ENGINEERING_AUTOMOTIVE")
        val P = com.example.data.resource.PersonalisationProfile
        assertEquals(null, P.suggestField(emptySet(), -1, 100))
        assertEquals("FOOTBALL_COACHING", P.suggestField(sel, -1, 100)?.id)
        assertEquals(null, P.suggestField(sel, 90, 100))
        assertEquals("FOOTBALL_COACHING", P.suggestField(sel, 86, 100)?.id)
        assertEquals(null, P.suggestField(com.example.data.resource.Fachgebiet.ALL.map { it.id }.toSet(), -1, 100))
    }
}
