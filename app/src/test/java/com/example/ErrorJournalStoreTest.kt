package com.example

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.data.settings.ErrorJournalStore
import com.example.domain.errorjournal.MASTERY_STREAK
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeObservation
import com.example.domain.errorjournal.MistakeSkill
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Lane H, 2 Dec 2026 (Instinct): Fehler-Journal DataStore persistence tests.
 */
class ErrorJournalStoreTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun newStore(name: String) = PreferenceDataStoreFactory.create(
        produceFile = { File(temporaryFolder.root, name) }
    )

    private fun obs(
        wrong: String = "die Termin",
        correct: String = "der Termin",
        skill: MistakeSkill = MistakeSkill.WRITING,
        at: Long = 1_000L,
    ) = MistakeObservation(MistakeCategory.GENDER_ARTICLE, skill, wrong, correct, "Kontext", at)

    @Test
    fun `empty store loads an empty journal`() = runBlocking {
        assertTrue(ErrorJournalStore.load(newStore("empty.preferences_pb")).isEmpty())
    }

    @Test
    fun `record persists across store instances`() = runBlocking {
        val file = "roundtrip.preferences_pb"
        // DataStore enforces one active instance per file: write with one scope,
        // cancel it, then reopen the file with a fresh store.
        val firstScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO)
        val first = PreferenceDataStoreFactory.create(
            scope = firstScope,
            produceFile = { File(temporaryFolder.root, file) },
        )
        ErrorJournalStore.record(first, obs())
        firstScope.cancel()
        val second = PreferenceDataStoreFactory.create(produceFile = { File(temporaryFolder.root, file) })
        val loaded = ErrorJournalStore.load(second)
        assertEquals(1, loaded.size)
        assertEquals("die Termin", loaded.single().wrongForm)
        assertEquals("der Termin", loaded.single().correctForm)
        assertEquals(1, loaded.single().occurrences)
    }

    @Test
    fun `merging, mastery and special characters survive the round trip`() = runBlocking {
        val store = newStore("merge.preferences_pb")
        ErrorJournalStore.record(store, obs(at = 1_000L))
        ErrorJournalStore.record(store, obs(wrong = "groß Übung", correct = "große Übung", skill = MistakeSkill.QUIZ, at = 2_000L))
        val key = ErrorJournalStore.load(store).first { it.wrongForm == "die Termin" }.key
        repeat(MASTERY_STREAK) { ErrorJournalStore.markCorrect(store, key) }

        val loaded = ErrorJournalStore.load(store)
        assertEquals(2, loaded.size)
        val mastered = loaded.first { it.wrongForm == "die Termin" }
        assertTrue(mastered.mastered)
        assertEquals(MASTERY_STREAK, mastered.consecutiveCorrect)
        val umlauts = loaded.first { it.wrongForm == "groß Übung" }
        assertEquals(setOf(MistakeSkill.QUIZ), umlauts.skills)
    }

    @Test
    fun `clear empties the journal`() = runBlocking {
        val store = newStore("clear.preferences_pb")
        ErrorJournalStore.record(store, obs())
        ErrorJournalStore.clear(store)
        assertTrue(ErrorJournalStore.load(store).isEmpty())
    }
}
