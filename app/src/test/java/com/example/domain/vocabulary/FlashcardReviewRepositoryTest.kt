package com.example.domain.vocabulary

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1VocabCard
import com.example.domain.model.VisualDiagramType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * TRACK C (6 Dec 2026): the unified review write. Every review goes through
 * FlashcardReviewRepository.recordReview — one call that persists the Leitner state
 * (box/dueDay) and mirrors the grade into the shared SRS/FSRS path. During the
 * migration both models stay readable; these tests pin that contract.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], application = android.app.Application::class)
class FlashcardReviewRepositoryTest {
    private val today = 100L
    private lateinit var store: FlashcardStore
    private val srsWrites = mutableListOf<Pair<C1VocabCard, Int>>()
    private lateinit var repository: FlashcardReviewRepository

    private fun card(id: String, mine: Boolean = false) = Flashcard(
        id = id,
        expression = "Kosten senken",
        meaningEn = "to cut costs",
        exampleDe = "Wir müssen die Kosten deutlich senken.",
        clozeSentence = null,
        clozeAnswer = null,
        mine = mine
    )

    private fun libraryCard(id: String, pillar: C1Pillar) = C1VocabCard(
        id = id,
        pillar = pillar,
        expression = "Kosten senken",
        grammarTag = "Funktionsverb",
        register = "",
        meaningEn = "to cut costs",
        exampleDe = "Wir müssen die Kosten deutlich senken.",
        trapWarning = "",
        visualHint = "",
        diagramType = VisualDiagramType.COLLOCATION_NETWORK
    )

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("flashcards_v1", Context.MODE_PRIVATE).edit().clear().commit()
        store = FlashcardStore(context)
        srsWrites.clear()
        repository = FlashcardReviewRepository(store) { c, q -> srsWrites += c to q }
    }

    @Test
    fun knewOnNewCardAdvancesBoxAndPersists() {
        val next = repository.recordReview(card("c1"), CardGrade.KNEW, today, emptyMap(), emptyMap())
        assertEquals(1, next.box)
        assertEquals(today + 1, next.dueDay)
        // Leitner model readable after the write.
        assertEquals(next, repository.load()["c1"])
    }

    @Test
    fun almostKeepsBoxDueTomorrow_andMissedResets() {
        store.save("c2", CardState(box = 3, dueDay = today))
        val almost = repository.recordReview(card("c2"), CardGrade.ALMOST, today, mapOf("c2" to CardState(3, today)), emptyMap())
        assertEquals(3, almost.box)
        assertEquals(today + 1, almost.dueDay)

        store.save("c3", CardState(box = 4, dueDay = today))
        val missed = repository.recordReview(card("c3"), CardGrade.MISSED, today, mapOf("c3" to CardState(4, today)), emptyMap())
        assertEquals(0, missed.box)
        assertEquals(today, missed.dueDay)
    }

    @Test
    fun fsrsWriteMirrorsEveryReviewWithMappedQuality() {
        repository.recordReview(card("k"), CardGrade.KNEW, today, emptyMap(), emptyMap())
        repository.recordReview(card("a"), CardGrade.ALMOST, today, emptyMap(), emptyMap())
        repository.recordReview(card("m"), CardGrade.MISSED, today, emptyMap(), emptyMap())
        repository.recordReview(card("e"), CardGrade.EASY, today, emptyMap(), emptyMap())
        assertEquals(listOf("k" to 3, "a" to 2, "m" to 1, "e" to 4), srsWrites.map { it.first.id to it.second })
    }

    @Test
    fun libraryCardKeepsItsIdentityAndPillarOnTheFsrsSide() {
        val lib = libraryCard("lib-1", C1Pillar.RHETORIK)
        repository.recordReview(card("lib-1"), CardGrade.KNEW, today, emptyMap(), mapOf("lib-1" to lib))
        assertEquals(1, srsWrites.size)
        assertEquals("lib-1", srsWrites[0].first.id)
        assertEquals(C1Pillar.RHETORIK, srsWrites[0].first.pillar)
    }

    @Test
    fun nonLibraryCardFallsBackToVocabularyPillar() {
        repository.recordReview(card("saved-1", mine = true), CardGrade.KNEW, today, emptyMap(), emptyMap())
        assertEquals(C1Pillar.NOMEN_VERB, srsWrites[0].first.pillar)
        assertEquals("Eigenes Wort", srsWrites[0].first.grammarTag)
    }

    @Test
    fun bothModelsReadableDuringMigration() {
        val ids = listOf("r1", "r2", "r3")
        var states = emptyMap<String, CardState>()
        ids.forEach { id ->
            val next = repository.recordReview(card(id), CardGrade.KNEW, today, states, emptyMap())
            states = states + (id to next)
        }
        // Leitner side: all three states readable.
        assertEquals(3, repository.load().size)
        assertEquals(states, repository.load())
        // FSRS side: one mirrored write per review.
        assertEquals(3, srsWrites.size)
        assertTrue(srsWrites.all { it.second == 3 })
    }
}
