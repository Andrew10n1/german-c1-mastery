package com.example

import android.content.Context
import androidx.room.Room
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupMerge
import com.example.data.local.AppDatabase
import com.example.data.local.DailyActivityEntity
import com.example.data.local.ErrorPatternEntity
import com.example.data.local.PillarMasteryEntity
import com.example.data.local.SavedWordSenseEntity
import com.example.data.local.SrsCardStateEntity
import com.example.diagnostics.CrashCapture
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.util.concurrent.Executors

/**
 * Tests for the two previously-untested data-integrity classes:
 *  - [CrashCapture]: local crash-report writing, trimming and clearing.
 *  - [BackupManager]: the Room bridge around [BackupMerge] — export and
 *    restore must never lose the newer of two versions of a row (the
 *    data-loss-capable path).
 */
@RunWith(SonareRobolectricTestRunner::class)
class CrashCaptureAndBackupManagerTest {

    @get:Rule
    val tmp = org.junit.rules.TemporaryFolder()

    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication() as Context
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .setTransactionExecutor(Executors.newSingleThreadExecutor())
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    // ── CrashCapture ─────────────────────────────────────────────────────────

    @Test
    fun crash_report_is_written_with_thread_and_cause() {
        val context = RuntimeEnvironment.getApplication()
        val cause = IllegalStateException("root cause here")
        val error = RuntimeException("wrapper", cause)

        val file = CrashCapture.writeReport(context, Thread.currentThread(), error)

        assertNotNull(file)
        val text = file!!.readText()
        assertTrue(text.contains("thread: ${Thread.currentThread().name}"))
        assertTrue(text.contains("wrapper"))
        assertTrue(text.contains("caused by:"))
        assertTrue(text.contains("root cause here") || text.contains("IllegalStateException"))
    }

    @Test
    fun crash_reports_are_trimmed_to_ten_and_clear_empties() {
        val context = RuntimeEnvironment.getApplication()
        repeat(12) { i ->
            CrashCapture.writeReport(context, Thread.currentThread(), RuntimeException("crash-$i"))
            Thread.sleep(2) // distinct second-resolution timestamps where possible
        }
        val afterTrim = CrashCapture.reports(context)
        assertEquals(10, afterTrim.size)

        CrashCapture.clear(context)
        assertEquals(0, CrashCapture.reports(context).size)
    }

    // ── BackupManager: the Room bridge ──────────────────────────────────────

    private fun word(id: String, word: String, stamp: Long) = SavedWordSenseEntity(
        id = id, senseKey = "key-$id", word = word, lemma = word.lowercase(),
        meaningDe = "Bedeutung", translation = "translation", targetLanguage = "en",
        registerDe = "neutral", exampleDe = "Beispiel", contextSentence = "Kontext",
        sourceTitle = "Quelle", sourceUrl = null, provenance = "test", createdAt = stamp
    )

    private fun srs(cardId: String, lapses: Int, stamp: Long) = SrsCardStateEntity(
        cardId = cardId, stabilityDays = 4f, difficulty = 5f, repetitions = 2,
        lapses = lapses, nextReviewAt = stamp + 100, lastQuality = 4, lastReviewedAt = stamp
    )

    @Test
    fun export_then_restore_roundtrips_into_a_fresh_database() {
        val dao = db.diagnosticDao()
        runBlocking {
            db.savedVocabularyDao().insert(word("w1", "Haus", 100))
            dao.upsertSrsState(srs("card-1", lapses = 1, stamp = 200))
            dao.upsertAllPillarMastery(
                listOf(PillarMasteryEntity("WORTSCHATZ", 72f, 10f, 2, 10, 8, 3, 0, 0, 250))
            )
            dao.upsertAllErrorPatterns(listOf(ErrorPatternEntity("KASUS", 4, 2, 260)))
            dao.upsertDailyActivity(DailyActivityEntity(20_000, 5, 270))
        }
        val file = File(tmp.newFolder(), "backup.json")

        val exportResult = runBlocking { BackupManager.exportTo(db, "test-device", file) }
        assertTrue("export failed: $exportResult", exportResult.isSuccess)

        // Restore into a clean database: everything must come back.
        val fresh = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(), AppDatabase::class.java
        ).allowMainThreadQueries().build()
        try {
            val applied = runBlocking { BackupManager.restoreFrom(fresh, file) }
            assertTrue("restore failed: $applied", applied.isSuccess)
            assertTrue(applied.getOrThrow() > 0)

            runBlocking {
                assertEquals(1, fresh.savedVocabularyDao().getAllOnce().size)
                assertEquals("Haus", fresh.savedVocabularyDao().getAllOnce()[0].word)
                val srsStates = fresh.diagnosticDao().getAllSrsStatesOnce()
                assertEquals(1, srsStates.size)
                assertEquals(1, srsStates[0].lapses)
                assertEquals(1, fresh.diagnosticDao().getAllPillarMasteryOnce().size)
                assertEquals(1, fresh.diagnosticDao().getErrorPatternsOnce().size)
            }
        } finally {
            fresh.close()
        }
    }

    @Test
    fun restore_keeps_the_newer_of_local_and_incoming() {
        val dao = db.diagnosticDao()
        runBlocking {
            // Local row is NEWER than the backup's row for the same card.
            dao.upsertSrsState(srs("card-1", lapses = 9, stamp = 1_000))
            dao.upsertSrsState(srs("card-2", lapses = 0, stamp = 1))
        }
        val file = File(tmp.newFolder(), "backup.json")
        runBlocking {
            // Build a backup from a DB whose card-1 is older (lapses = 1, stamp = 200).
            val other = Room.inMemoryDatabaseBuilder(
                RuntimeEnvironment.getApplication(), AppDatabase::class.java
            ).allowMainThreadQueries().build()
            other.diagnosticDao().upsertSrsState(srs("card-1", lapses = 1, stamp = 200))
            other.diagnosticDao().upsertSrsState(srs("card-2", lapses = 5, stamp = 500))
            val result = BackupManager.exportTo(other, "old-device", file)
            assertTrue(result.isSuccess)
            other.close()
        }

        val applied = runBlocking { BackupManager.restoreFrom(db, file) }
        assertTrue(applied.isSuccess)

        runBlocking {
            val states = dao.getAllSrsStatesOnce().associateBy { it.cardId }
            // Newer local row survived; older incoming row for card-2 applied.
            assertEquals(9, states["card-1"]!!.lapses)
            assertEquals(5, states["card-2"]!!.lapses)
        }
    }

    @Test
    fun restore_of_a_malformed_file_fails_without_touching_data() {
        val dao = db.diagnosticDao()
        runBlocking { dao.upsertSrsState(srs("card-1", lapses = 3, stamp = 100)) }
        val bad = File(tmp.newFolder(), "bad.json")
        bad.writeText("""{"type":"something-else"}""")

        val result = runBlocking { BackupManager.restoreFrom(db, bad) }
        assertTrue(result.isFailure)

        runBlocking {
            assertEquals(3, dao.getAllSrsStatesOnce()[0].lapses)
        }
    }

    @Test
    fun snapshot_reports_schema_version() {
        val snap = runBlocking { BackupManager.snapshot(db, "dev") }
        assertEquals(BackupMerge.SCHEMA_VERSION, snap.schemaVersion)
        assertEquals("dev", snap.deviceLabel)
        assertNull(snap.tables["diagnostic_cache"]) // reproducible tables stay excluded
    }
}
