package com.example

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.core.DataStore
import com.example.data.settings.ErrorJournalStore
import com.example.domain.errorjournal.MASTERY_STREAK
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeObservation
import com.example.domain.errorjournal.MistakeSkill
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Lane H, 2 Dec 2026 (Instinct): Fehler-Journal DataStore persistence tests.
 *
 * Isolation rule (3 Dec 2026, Instinct, after the shard-2 fork-mate failure in
 * run 47050947922): DataStore keeps one active instance per canonical FILE per
 * JVM, and releasing the file is asynchronous. Every store here gets its own
 * SupervisorJob scope, and tearDown cancelAndJoins all of them so the actor
 * has actually let go of the file before the next test/class in the same fork
 * runs. Reopening a file inside one test likewise cancelAndJoins first.
 */
class ErrorJournalStoreTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val storeJobs = mutableListOf<kotlinx.coroutines.Job>()

    private fun newStore(name: String): DataStore<Preferences> {
        val job = SupervisorJob()
        storeJobs += job
        return PreferenceDataStoreFactory.create(
            scope = CoroutineScope(Dispatchers.IO + job),
            produceFile = { File(temporaryFolder.root, name) },
        )
    }

    @After
    fun tearDown() = runBlocking {
        storeJobs.forEach { it.cancelAndJoin() }
        storeJobs.clear()
    }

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
        // DataStore enforces one active instance per file: write with one
        // scope, cancel AND JOIN it (releasing the file is asynchronous),
        // then reopen with a fresh store.
        val firstJob = SupervisorJob()
        storeJobs += firstJob
        val first = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(Dispatchers.IO + firstJob),
            produceFile = { File(temporaryFolder.root, file) },
        )
        ErrorJournalStore.record(first, obs())
        firstJob.cancelAndJoin()
        val second = newStore(file)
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
    fun `writing correction, drill contexts and last practice survive the round trip`() {
        val c = com.example.domain.errorjournal.MistakeCorrection(
            "Ich habe gestern zu Hause gebleiben.", "Ich bin gestern zu Hause geblieben.",
            "Ich war gestern zu Hause.", "„bleiben“ bildet das Perfekt mit „sein“.",
            com.example.domain.errorjournal.MistakeKind.ERROR, aiMade = true,
        )
        var records = com.example.domain.errorjournal.ErrorJournalEngine.record(
            emptyList(),
            com.example.domain.errorjournal.MistakeObservation(
                MistakeCategory.GRAMMAR, MistakeSkill.WRITING, "habe gestern zu Hause gebleiben", "bin gestern zu Hause geblieben",
                c.sentence, 5_000L, c,
            ),
        )
        records = com.example.domain.errorjournal.ErrorJournalEngine.markProduced(records, records.single().key, "own:1", 6_000L)
        val back = ErrorJournalStore.decode(ErrorJournalStore.encode(records)).single()
        assertEquals(c, back.correction)
        assertEquals(listOf("own:1"), back.masteryContexts)
        assertEquals(6_000L, back.lastPracticedEpochSec)
        assertTrue(back.requiresProduction)
    }

    @Test
    fun `clear empties the journal`() = runBlocking {
        val store = newStore("clear.preferences_pb")
        ErrorJournalStore.record(store, obs())
        ErrorJournalStore.clear(store)
        assertTrue(ErrorJournalStore.load(store).isEmpty())
    }

    @Test
    fun `corrupt payload decodes to an empty journal and a bad record is skipped`() {
        assertTrue(ErrorJournalStore.decode("not json at all").isEmpty())
        val good = ErrorJournalStore.encode(
            com.example.domain.errorjournal.ErrorJournalEngine.record(emptyList(), obs())
        )
        // Append a broken record (missing fields) after the good one.
        val withBad = good.dropLast(1) + ",{\"key\":\"x\"}]"
        assertEquals(1, ErrorJournalStore.decode(withBad).size)
    }

    @Test
    fun `cap evicts oldest active records but never mastered ones`() {
        var records = com.example.domain.errorjournal.ErrorJournalEngine.record(
            emptyList(), obs(wrong = "alt", correct = "neu", at = 1L)
        )
        val key = records.single().key
        repeat(MASTERY_STREAK) {
            records = com.example.domain.errorjournal.ErrorJournalEngine.markCorrect(records, key)
        }
        assertTrue(records.single().mastered)
        val many = (1..250).fold(records) { acc, i ->
            com.example.domain.errorjournal.ErrorJournalEngine.record(acc, obs(wrong = "f$i", correct = "r$i", at = 10L + i))
        }
        val capped = ErrorJournalStore.capRecords(many)
        assertTrue(capped.any { it.key == key && it.mastered })
        assertEquals(200, capped.count { !it.mastered })
    }

    @Test
    fun `markCorrectForm retires matching patterns after a streak`() = runBlocking {
        val store = newStore("correctform.preferences_pb")
        ErrorJournalStore.record(store, obs(wrong = "dem Haus", correct = "das Haus"))
        repeat(MASTERY_STREAK) { ErrorJournalStore.markCorrectForm(store, "Das Haus") }
        val loaded = ErrorJournalStore.load(store)
        assertTrue(loaded.single().mastered)
    }

    @Test
    fun `concurrent records are all kept`() = runBlocking {
        val store = newStore("concurrent.preferences_pb")
        coroutineScope {
            (1..20).map { i ->
                async(Dispatchers.IO) {
                    ErrorJournalStore.record(store, obs(wrong = "w$i", correct = "c$i", at = i.toLong()))
                }
            }.forEach { it.await() }
        }
        assertEquals(20, ErrorJournalStore.load(store).size)
    }

    // Bug sweep 8 Dec 2026: a corrupt preferences file makes data.first() throw an IOException;
    // the journal screens must get an empty journal instead of a crash.
    @Test
    fun `load returns an empty journal when the DataStore read fails`() = runBlocking {
        val broken = object : DataStore<Preferences> {
            override val data: kotlinx.coroutines.flow.Flow<Preferences> =
                kotlinx.coroutines.flow.flow { throw java.io.IOException("corrupt") }
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
                throw java.io.IOException("corrupt")
        }
        assertEquals(emptyList<Any>(), ErrorJournalStore.load(broken))
    }

    @Test
    fun `markMastered retires a record through the streak rule`() = runBlocking {
        val store = newStore("mastered.preferences_pb")
        val key = ErrorJournalStore.record(store, obs()).first().key
        val after = ErrorJournalStore.markMastered(store, key)
        assertTrue(after.first { it.key == key }.mastered)
    }
}
