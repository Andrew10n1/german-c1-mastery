package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AdaptiveGeminiJsonClient
import com.example.data.local.AppDatabase
import com.example.domain.vocabulary.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class PersonalVocabularyTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    private val repo = PersonalVocabularyRepository(db, AdaptiveGeminiJsonClient {
        """{"status":"complete","lemma":"schaffen","meaningDe":"hier: arbeiten","translation":"to work","registerDe":"regional, schwäbisch","exampleDe":"Wo schaffst du?"}"""
    })
    @After fun close() = db.close()
    @Test fun selectedSenseKeepsContextAndDeduplicatesWithoutMastery() = runBlocking {
        val meaning = repo.lookup("schaffst", "Wo schaffst du?", "Regionaler Beispieldialog").getOrThrow()
        val saved = repo.save(meaning)
        assertEquals(saved.id, repo.save(meaning).id)
        assertEquals(1, repo.words.first().size)
        assertEquals("Wo schaffst du?", saved.contextSentence)
        assertEquals("to work", saved.translation)
        assertTrue(db.diagnosticDao().getMasteryEvents().isEmpty())
        repo.review(saved.id, 3)
        assertNotNull(repo.words.first().single().nextReviewAt)
        val evidence = db.diagnosticDao().getMasteryEvents().single()
        assertEquals("PRACTICE", evidence.eventType)
        assertNull(evidence.pillarId)
        assertNull(evidence.scorePercent)
        repo.remove(saved.id)
        assertTrue(repo.words.first().isEmpty())
        assertNull(db.diagnosticDao().getSrsState(saved.id))
    }
    @Test fun missingWordAndAmbiguousMeaningAreNotSaved() = runBlocking {
        assertTrue(repo.lookup("fehlt", "Wo schaffst du?", "Quelle").isFailure)
        val uncertain = PersonalVocabularyRepository(db, AdaptiveGeminiJsonClient { """{"status":"needs_context"}""" })
        assertTrue(uncertain.lookup("schaffst", "Wo schaffst du?", "Quelle").isFailure)
        assertTrue(uncertain.words.first().isEmpty())
    }
    @Test fun deleteAllLearnerDataIncludesSavedWords() = runBlocking {
        repo.save(repo.lookup("schaffst", "Wo schaffst du?", "Quelle").getOrThrow())
        db.diagnosticDao().deleteAllLearnerData()
        assertTrue(repo.words.first().isEmpty())
    }
}

class GermanWordTapTargetsTest {
    @Test fun germanWordsUseComposeOffsetsAndIgnorePunctuation() {
        val text = "Öl-Filter, größere Straße!"
        assertEquals(listOf("Öl-Filter", "größere", "Straße"), GermanWordTapTargets.inText(text).map { it.word })
        assertNull(GermanWordTapTargets.at(text, 9))
        assertEquals("größere", GermanWordTapTargets.at(text, 11)!!.word)
        assertEquals(text, GermanWordTapTargets.sentenceAt(text, 11))
    }
}
