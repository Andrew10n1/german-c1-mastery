package com.example

import com.example.data.resource.InterestTopics
import com.example.data.resource.LiveTextPool
import com.example.data.resource.LiveVideoPool
import com.example.domain.engine.RealTextAttachment
import com.example.domain.engine.RealVideoAttachment
import com.example.domain.model.C1SkillDomain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 10 Dec 2026: the session's real text and video follow the learner's interests, with a variety floor. */
class InterestPreferenceTest {

    @After fun reset() { LiveTextPool.clear() }

    private val filler = "Ein langer Satz über allgemeine Dinge, der den Text lang genug macht. ".repeat(12)

    private fun text(id: String, title: String, body: String = filler) =
        RealTextAttachment(id, title, "Quelle $id", "https://example.org/$id", body + title)

    @Test fun newTopicsAreChipsAndHaveKeywords() {
        assertTrue(InterestTopics.ALL.containsAll(listOf("Politik", "Geschichte", "Gesundheit")))
        assertEquals(setOf("Sport"), InterestTopics.topicsOfText("Die Bundesliga am Spieltag"))
        assertTrue("Gesundheit" in InterestTopics.topicsOfText("Neue Therapie gegen Krebs"))
        assertTrue("Geschichte" in InterestTopics.topicsOfText("Das Kaiserreich im 19. Jahrhundert"))
    }

    @Test fun noInterestsKeepsTheOldPick() {
        LiveTextPool.update((1..6).map { text("t$it", "Titel $it") })
        val plain = LiveTextPool.attachmentFor(7)
        assertEquals(plain, LiveTextPool.attachmentFor(7, emptySet()))
    }

    @Test fun matchingTextWinsOnNormalDaysAndVarietyDaysIgnoreInterests() {
        val pool = (1..9).map { text("t$it", "Allgemeiner Titel $it").copy(text = filler) } +
            text("sport", "Bundesliga: Der Spieltag im Rückblick").copy(text = filler)
        LiveTextPool.update(pool)
        // epochDay % 4 != 0: interest applies
        listOf(1L, 2L, 3L, 5L, 6L, 7L).forEach {
            assertEquals("sport", LiveTextPool.attachmentFor(it, setOf("Sport"))?.id)
        }
        // epochDay % 4 == 0: variety day, the normal pick
        assertEquals(LiveTextPool.attachmentFor(8), LiveTextPool.attachmentFor(8, setOf("Sport")))
    }

    @Test fun fallbackInterestCannotSwapTheMaterialToAnUnequalBody() {
        val ordinary = text("ordinary", "Allgemeiner Titel")
        val sport = text("sport", "Bundesliga", filler.repeat(2))
        LiveTextPool.update(listOf(sport, ordinary))
        assertEquals(ordinary.id, LiveTextPool.attachmentFor(1, setOf("Sport"))?.id)
    }

    @Test fun noMatchFallsBackToTheNormalPick() {
        LiveTextPool.update((1..6).map { text("t$it", "Titel $it") })
        assertEquals(LiveTextPool.attachmentFor(3), LiveTextPool.attachmentFor(3, setOf("Umwelt")))
    }

    @Test fun videoFollowsInterestsOnListeningDays() {
        LiveVideoPool.update(
            listOf(
                RealVideoAttachment("a", "Ein Tag am Strand", "Quelle A", "https://example.org/a", "https://upload.wikimedia.org/a.webm"),
                RealVideoAttachment("b", "Klimawandel und Energie", "Quelle B", "https://example.org/b", "https://upload.wikimedia.org/b.webm"),
            )
        )
        val focus = setOf(C1SkillDomain.LISTENING)
        assertEquals("b", LiveVideoPool.attachmentFor(focus, 1, setOf("Umwelt"))?.id)
        assertEquals(LiveVideoPool.attachmentFor(focus, 4), LiveVideoPool.attachmentFor(focus, 4, setOf("Umwelt")))
        assertEquals(null, LiveVideoPool.attachmentFor(setOf(C1SkillDomain.READING), 1, setOf("Umwelt")))
    }
}
