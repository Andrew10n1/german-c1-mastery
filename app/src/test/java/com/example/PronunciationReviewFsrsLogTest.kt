package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.FsrsPersonalizationStore
import com.example.domain.engine.SrsSchedulingConfig
import com.example.domain.engine.VocabularySrsRollout
import com.example.domain.engine.createDiagnosticController
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 7 Dec 2026 (M3 follow-up): pronunciation (shadowing) cards feed the SAME FSRS review log
 * as vocabulary cards. Pins: exactly one log entry per scheduled pronunciation review (no
 * double logging, also next to a vocabulary review), the entry carries the content-addressed
 * card id and the scheduled grade, strong attempts schedule and log nothing, and a failing
 * observer never breaks the review.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class PronunciationReviewFsrsLogTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private data class Logged(val cardId: String, val timeMs: Long, val grade: Int)

    private lateinit var db: AppDatabase
    private lateinit var context: Context
    private val logged = mutableListOf<Logged>()
    private var observerThrows = false
    private lateinit var controller: DiagnosticController

    private val line = "Die Kündigungsfrist beträgt vier Wochen zum Monatsende."
    private val lineCardId get() = VocabularySrsRollout.contentAddressedCardId("pron_", line)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        controller = createDiagnosticController(
            context = context,
            database = db,
            srsSchedulingConfigProvider = {
                SrsSchedulingConfig(
                    useFsrs = true,
                    reviewObserver = { id, t, g ->
                        if (observerThrows) error("disk full")
                        logged += Logged(id, t, g)
                    }
                )
            }
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun weakAttemptLogsExactlyOneReviewWithTheScheduledGrade() = runTest {
        controller.recordPronunciationReview(line, 50)

        assertEquals(1, logged.size)
        assertEquals(lineCardId, logged.single().cardId)
        assertEquals(2, logged.single().grade) // below 60 percent -> rating 2
        val row = db.diagnosticDao().getSrsState(lineCardId)
        assertNotNull(row)
        assertEquals(2, row!!.lastQuality)
        assertEquals(row.lastReviewedAt, logged.single().timeMs)
    }

    @Test
    fun middleAttemptLogsGradeThree() = runTest {
        controller.recordPronunciationReview(line, 70)

        assertEquals(listOf(3), logged.map { it.grade })
    }

    @Test
    fun strongAttemptSchedulesAndLogsNothing() = runTest {
        controller.recordPronunciationReview(line, 85)

        assertEquals(emptyList<Logged>(), logged)
        assertNull(db.diagnosticDao().getSrsState(lineCardId))
    }

    @Test
    fun eachScheduledAttemptIsOneEntryAndVocabularyUsesTheSameStream() = runTest {
        controller.recordPronunciationReview(line, 40)
        controller.recordPronunciationReview(line, 65)
        val card = C1CurriculumRepository(context).getAllVocabCards().first()
        controller.recordSrsReview(card, 3)

        assertEquals(listOf(lineCardId, lineCardId, card.id), logged.map { it.cardId })
        assertEquals(listOf(2, 3, 3), logged.map { it.grade })
    }

    @Test
    fun entriesReachTheFileBackedStoreTheFitterReads() = runTest {
        val store = FsrsPersonalizationStore(File(tmp.root, "fsrs"))
        val fileBacked = createDiagnosticController(
            context = context,
            database = db,
            srsSchedulingConfigProvider = {
                SrsSchedulingConfig(
                    useFsrs = true,
                    reviewObserver = { id, t, g -> store.appendReview(id, t, g) }
                )
            }
        )

        fileBacked.recordPronunciationReview(line, 30)

        val reviews = store.loadReviews()
        assertEquals(1, reviews.size)
        assertEquals(lineCardId, reviews.single().cardId)
        assertEquals(2, reviews.single().grade)
        assertEquals(1, store.status().reviewCount)
    }

    @Test
    fun aFailingObserverNeverBreaksTheReview() = runTest {
        observerThrows = true

        controller.recordPronunciationReview(line, 50)

        assertEquals(emptyList<Logged>(), logged)
        assertNotNull(db.diagnosticDao().getSrsState(lineCardId))
    }
}
