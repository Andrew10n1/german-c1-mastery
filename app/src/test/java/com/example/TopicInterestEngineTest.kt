package com.example

import com.example.domain.engine.TopicEngagement
import com.example.domain.engine.TopicInterestEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM coverage of the topic-interest engine (doc 1 §9 P2): declared
 * topics stay primary, observed engagement adjusts gently and the
 * exploration floor keeps unfamiliar topics surfacing.
 */
class TopicInterestEngineTest {

    private val engine = TopicInterestEngine()

    @Test
    fun `declared topics outweigh observed engagement`() {
        val profile = engine.buildProfile(
            declaredTopics = setOf("Technologie"),
            engagements = listOf(TopicEngagement("Sport", completions = 3))
        )

        assertEquals(1f, profile.weights.getValue("technologie"))
        assertTrue(profile.weights.getValue("sport") < 1f)
        assertTrue("sport" in profile.observedTopics)
        assertTrue("sport" !in profile.declaredTopics)
    }

    @Test
    fun `observed boost accumulates but stays capped`() {
        val profile = engine.buildProfile(
            declaredTopics = emptySet(),
            engagements = listOf(
                TopicEngagement("Wissenschaft", completions = 2),
                TopicEngagement("Kultur", completions = 100)
            )
        )

        assertEquals(0.3f, profile.weights.getValue("wissenschaft"), 0.001f)
        assertEquals(0.6f, profile.weights.getValue("kultur"), 0.001f)
    }

    @Test
    fun `starts count weaker than completions and empty engagements are ignored`() {
        val profile = engine.buildProfile(
            declaredTopics = emptySet(),
            engagements = listOf(
                TopicEngagement("Umwelt", completions = 0, starts = 2),
                TopicEngagement("Wirtschaft", completions = 0, starts = 0)
            )
        )

        assertEquals(0.1f, profile.weights.getValue("umwelt"), 0.001f)
        assertTrue("wirtschaft" !in profile.weights)
    }

    @Test
    fun `matching content scores the topic weight with prefix tolerance`() {
        val profile = engine.buildProfile(setOf("Technologie"), emptyList())

        val score = engine.scoreText("Neue technologische Entwicklungen in der Industrie", profile)

        assertEquals(1f, score, 0.001f)
    }

    @Test
    fun `unmatched content scores the exploration floor instead of zero`() {
        val profile = engine.buildProfile(setOf("Technologie"), emptyList())

        val score = engine.scoreText("Ein Porträt der zeitgenössischen Malerei", profile)

        assertEquals(0.2f, score, 0.001f)
    }

    @Test
    fun `an empty or absent profile scores nothing and never invents interests`() {
        val empty = engine.buildProfile(emptySet(), emptyList())

        assertEquals(0f, engine.scoreText("Beliebiger Inhalt", empty))
        assertEquals(0f, engine.scoreText("Beliebiger Inhalt", null))
    }

    @Test
    fun `source selection prefers a source matching declared interests`() {
        val profile = engine.buildProfile(setOf("Technologie"), emptyList())
        val sources = listOf(
            "Kultur und gesellschaftliche Debatten",
            "Technologische Entwicklungen in der Mobilität",
            "Sport und Gesundheit"
        )
        assertEquals(1, engine.selectIndex(sources, profile, rotationOffset = 0))
        assertEquals(1, engine.selectIndex(sources, profile, rotationOffset = 2))
    }

    @Test
    fun `matching sources rotate deterministically when scores tie`() {
        val profile = engine.buildProfile(setOf("Technologie"), emptyList())
        val sources = listOf(
            "Technologie in der Schule",
            "Technologie in der Arbeitswelt",
            "Technologie und Gesellschaft"
        )
        assertEquals(0, engine.selectIndex(sources, profile, rotationOffset = 0))
        assertEquals(1, engine.selectIndex(sources, profile, rotationOffset = 1))
        assertEquals(2, engine.selectIndex(sources, profile, rotationOffset = 2))
    }

    @Test
    fun `unmatched interests preserve exploration rotation`() {
        val profile = engine.buildProfile(setOf("Technologie"), emptyList())
        val sources = listOf("Kultur und Kunst", "Sport", "Umweltpolitik")
        assertEquals(0, engine.selectIndex(sources, profile, rotationOffset = 0))
        assertEquals(1, engine.selectIndex(sources, profile, rotationOffset = 1))
        assertEquals(2, engine.selectIndex(sources, profile, rotationOffset = 2))
        assertEquals(1, engine.selectIndex(sources, null, rotationOffset = 1))
    }

    @Test
    fun `discovery scale keeps a declared topic comparable to a skill match`() {
        val profile = engine.buildProfile(setOf("Gesellschaft"), emptyList())

        assertEquals(4, engine.scoreForDiscovery("Gesellschaftliche Debatte über Wohnen", profile))
        assertEquals(1, engine.scoreForDiscovery("Quantencomputer im Alltag", profile))
    }
}
