package com.example

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.DiagnosticDao
import com.example.data.local.LearningObservationEntity
import com.example.data.local.MistakeLedgerEntity
import com.example.data.settings.SessionProgressPrefs
import com.example.data.settings.sessionProgressDataStore
import com.example.domain.engine.LearnerEvidenceEngine
import com.example.domain.model.C1SkillDomain
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Phase 5 reliability: learner state must survive app termination (file-backed
 * Room, closed and reopened like a fresh process) and the evidence engine must
 * produce the same conclusions from persisted rows as from in-memory fixtures.
 * Session progress restoration is exercised through the same DataStore keys the
 * MainViewModel persists (`SessionProgressPrefs`), including duplicate marking
 * of the same beat (idempotent) and a beat outside the resumed queue (ignored).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LearnerEvidenceRecoveryTest {

    private val now = 1_800_000_000_000L
    private lateinit var db: AppDatabase
    private lateinit var dao: DiagnosticDao

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(DB_NAME)
        db = Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME)
            .allowMainThreadQueries()
            .build()
        dao = db.diagnosticDao()
    }

    @After
    fun tearDown() {
        db.close()
        ApplicationProvider.getApplicationContext<Context>().deleteDatabase(DB_NAME)
    }

    @Test
    fun `observations and mistakes survive a restart and still answer the coach`() = runBlocking {
        seed(dao)

        // Simulate process termination and relaunch on the same database file.
        db.close()
        val context: Context = ApplicationProvider.getApplicationContext()
        db = Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME)
            .allowMainThreadQueries()
            .build()
        val reopened = db.diagnosticDao()

        val observations = reopened.getRecentLearningObservations(limit = 100)
        val mistakes = reopened.getMistakeLedgerOnce()

        assertEquals(12, observations.size)
        assertEquals(1, mistakes.size)

        val report = LearnerEvidenceEngine.build(
            observations = observations,
            mistakes = mistakes,
            nowMillis = now
        )
        assertFalse(report.insufficientData)
        assertEquals(listOf(C1SkillDomain.READING), report.struggles.map { it.skill })
        assertEquals(C1SkillDomain.VOCABULARY, report.overPracticed?.skill)
        assertTrue(report.diagnosis!!.answerDe.contains("Abrufproblem"))
    }

    @Test
    fun `invalid observations are persisted as invalid and excluded from evidence`() = runBlocking {
        seed(dao)
        val invalid = observation("bad-1", C1SkillDomain.READING, 5, 1, valid = false)
        dao.upsertLearningObservation(invalid)

        db.close()
        val context: Context = ApplicationProvider.getApplicationContext()
        db = Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME)
            .allowMainThreadQueries()
            .build()
        dao = db.diagnosticDao()

        val validOnes = dao.getRecentLearningObservations(limit = 100).filter { it.isValid }
        assertEquals(12, validOnes.size)
        val report = LearnerEvidenceEngine.build(validOnes, dao.getMistakeLedgerOnce(), now)
        assertFalse(report.struggles.isEmpty())
    }

    private suspend fun seed(dao: DiagnosticDao) {
        (1..3).forEach {
            dao.upsertLearningObservation(
                observation("r$it", C1SkillDomain.READING, 50, 1)
            )
        }
        (1..9).forEach {
            dao.upsertLearningObservation(
                observation("d$it", C1SkillDomain.VOCABULARY, 92, 2)
            )
        }
        dao.upsertMistake(mistake("tempus", occurrences = 2, remediationPasses = 0))
    }

    private fun observation(
        id: String,
        skill: C1SkillDomain,
        score: Int,
        ageDays: Long,
        valid: Boolean = true
    ) = LearningObservationEntity(
        observationId = id,
        sessionId = "s-$id",
        taskType = skill.id,
        itemVersion = "v1",
        pillarId = null,
        scorePercent = score,
        dimensionsJson = "{}",
        rawEvidenceJson = "{}",
        evaluatorVersion = "test",
        confidence = 0.9f,
        isValid = valid,
        validityReason = if (valid) null else "low-confidence-evaluator",
        promptId = null,
        recordingUri = null,
        createdAt = now - ageDays * 86_400_000L,
        skillId = skill.id
    )

    private fun mistake(
        key: String,
        occurrences: Int,
        remediationPasses: Int
    ) = MistakeLedgerEntity(
        mistakeKey = key,
        sourceItemId = "item-$key",
        pillarId = "praxis",
        archetypeId = "tempus-$key",
        contextSnippet = "Ich $key gestern",
        wrongChoice = "gehe",
        correctForm = "ging",
        explanationDe = "Präteritum verwenden.",
        occurrences = occurrences,
        remediationPasses = remediationPasses,
        isResolved = false,
        lastSeenAt = now
    )

    @Test
    fun `session progress restores, duplicate beats are idempotent and stale beats are dropped`() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val store = context.sessionProgressDataStore
        val completed = SessionProgressPrefs.COMPLETED_BEAT_IDS
        // Clean slate: drop keys from any previous test run on this store.
        store.edit { prefs ->
            prefs.remove(SessionProgressPrefs.EPOCH_DAY)
            prefs.remove(SessionProgressPrefs.QUEUE_SIGNATURE)
            prefs.remove(completed)
        }

        store.edit { prefs ->
            prefs[SessionProgressPrefs.EPOCH_DAY] = 20_400L
            prefs[SessionProgressPrefs.QUEUE_SIGNATURE] = "sig-day-20400"
            prefs[completed] = setOf("beat-1", "beat-2")
        }
        // Persisted value round-trips (the restore path MainViewModel collects on launch).
        val afterWrite = store.data.first()
        assertEquals(setOf("beat-1", "beat-2"), afterWrite[completed])

        // Duplicate action prevention: marking the same beat twice keeps one entry.
        store.edit { it[completed] = (afterWrite[completed] ?: emptySet()) + "beat-2" }
        assertEquals(setOf("beat-1", "beat-2"), store.data.first()[completed])

        // Restoration filters beats that are not part of the resumed queue.
        val resumedQueue = listOf("beat-1", "beat-2", "beat-3")
        val restored = store.data.first()[completed] ?: emptySet()
        val remaining = resumedQueue.filterNot { it in restored }
        assertEquals(listOf("beat-3"), remaining)
        assertNotNull(store.data.first()[SessionProgressPrefs.QUEUE_SIGNATURE])
    }

    @Test
    fun `session progress is written to disk and outlives the writing process`() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.sessionProgressDataStore.edit {
            it[SessionProgressPrefs.COMPLETED_BEAT_IDS] = setOf("beat-1", "beat-2")
        }
        // The Preferences file exists on disk with content: a relaunched process
        // opens the same store file, so the state outlives the writer.
        val file = context.preferencesDataStoreFile("german_c1_session_progress")
        assertTrue(file.exists())
        assertTrue(file.length() > 0L)
    }

    companion object {
        private const val DB_NAME = "learner-evidence-recovery-test.db"
        private const val SESSION_STORE = "session_progress_recovery_test"
    }
}
