package com.example.ui.screens

import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceOrigin
import com.example.data.resource.ResourceVerificationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExploreDiscoveryTest {
    private fun res(
        id: String,
        format: GermanResourceFormat = GermanResourceFormat.ARTICLE,
        source: String = "Quelle",
        seconds: Int? = null,
        words: Int? = null,
        tier: String? = null,
        origin: ResourceOrigin = ResourceOrigin.CURATED
    ) = GermanLearningResource(
        id = id, title = id, sourceName = source, url = "https://example.org/$id", format = format,
        summaryDe = "x", publishedAt = null, relatedSkills = emptySet(), accessNoteDe = "",
        origin = origin, practiceTier = tier, durationSeconds = seconds, wordCount = words
    )

    @Test fun minutesFromRealFieldsOnly() {
        assertEquals(6, exploreMinutes(res("a", words = 1200)))
        assertEquals(18, exploreMinutes(res("b", GermanResourceFormat.PODCAST, seconds = 1080)))
        assertNull(exploreMinutes(res("c")))
        assertNull(exploreMinutes(res("d", GermanResourceFormat.VIDEO, words = 900)))
    }

    @Test fun durationFilterExcludesUnknownLength() {
        val items = listOf(
            res("short", words = 1000),
            res("mid", GermanResourceFormat.PODCAST, seconds = 900),
            res("long", GermanResourceFormat.PODCAST, seconds = 3000),
            res("unknown")
        )
        assertEquals(listOf("short"), filterByDifficultyAndDuration(items, null, ExploreDuration.KURZ).map { it.id })
        assertEquals(listOf("mid"), filterByDifficultyAndDuration(items, null, ExploreDuration.MITTEL).map { it.id })
        assertEquals(listOf("long"), filterByDifficultyAndDuration(items, null, ExploreDuration.LANG).map { it.id })
        assertEquals(4, filterByDifficultyAndDuration(items, null, null).size)
    }

    @Test fun difficultyFilter() {
        val items = listOf(res("hard", tier = "HARD_MODE"), res("plain"))
        assertEquals(listOf("hard"), filterByDifficultyAndDuration(items, ExploreDifficulty.ANSPRUCHSVOLL, null).map { it.id })
        assertEquals(listOf("plain"), filterByDifficultyAndDuration(items, ExploreDifficulty.STANDARD, null).map { it.id })
    }

    @Test fun credibilityNeedsWholeWord() {
        assertEquals("Öffentlich-rechtlich", sourceCredibilityLabel("ZDF heute"))
        assertEquals("Öffentlich-rechtlich", sourceCredibilityLabel("Deutsche Welle"))
        assertEquals("Öffentliche Institution", sourceCredibilityLabel("Umweltbundesamt"))
        assertNull(sourceCredibilityLabel("Kuba Reisen"))
        assertNull(sourceCredibilityLabel("Rasenfunk"))
    }

    @Test fun verificationLabelsFollowOrigin() {
        assertEquals("Geprüft", verificationLabel(res("a")))
        assertEquals("Gespeicherte Fassung", verificationLabel(res("b", origin = ResourceOrigin.STALE_FEED)))
        assertEquals("Öffentlich-rechtlich · Geprüft", exploreTrustLine(res("c", source = "Tagesschau")))
        assertEquals("Geprüft", exploreTrustLine(res("d")))
    }

    @Test fun offlineCopyHasNoErrorWords() {
        val text = (exploreOfflineTitle() + exploreOfflineBody()).lowercase()
        listOf("fehler", "fehlgeschlagen", "konnten nicht", "error").forEach {
            assertEquals(it, false, text.contains(it))
        }
    }

    @Test fun unavailableMaterialNeverPromisesFullText() {
        val unavailable = ResourceVerificationState.UNAVAILABLE
        assertEquals("Gerade nicht erreichbar", verificationLabel(unavailable))
        val classification = exploreResourceClass(unavailable) { error("Unavailable material must not use the open route") }
        assertEquals("Nur Vorschau", exploreClassLabelDe(classification))
        assertEquals("Offline: Gespeichertes bleibt verfügbar.", exploreOfflineBody())
    }

}
