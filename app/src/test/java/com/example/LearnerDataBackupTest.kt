package com.example

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.room.Room
import com.example.data.backup.AutoBackup
import com.example.data.backup.BackupErrorCode
import com.example.data.backup.BackupOutcome
import com.example.data.backup.BackupPayload
import com.example.data.backup.LearnerDataBackup
import com.example.data.backup.LocalProfileStore
import com.example.data.backup.PrefValue
import com.example.data.backup.SonareBackupFormat
import com.example.data.backup.TableDump
import com.example.data.local.AppDatabase
import com.example.data.local.SavedWordSenseEntity
import com.example.data.local.SrsCardStateEntity
import com.example.data.settings.contentDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * Android half of the Sicherung: Room + DataStore + SharedPreferences + files, exported and applied
 * through [LearnerDataBackup]. The pure format is covered in data-app (SonareBackupFormatTest).
 *
 * UNRUN: written without an Android SDK; run on CI (`:app:testDebugUnitTest --tests '*LearnerDataBackupTest'`).
 */
@RunWith(SonareRobolectricTestRunner::class)
class LearnerDataBackupTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var backup: LearnerDataBackup
    private lateinit var transactions: ExecutorService
    private val pauseNextTransaction = AtomicReference<Pair<CountDownLatch, CountDownLatch>?>(null)
    private val marker = stringPreferencesKey("test_marker")

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        transactions = Executors.newSingleThreadExecutor()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .setTransactionExecutor { command ->
                transactions.execute {
                    pauseNextTransaction.getAndSet(null)?.let { (arrived, resume) ->
                        arrived.countDown()
                        check(resume.await(15, TimeUnit.SECONDS)) { "Test transaction was not released" }
                    }
                    command.run()
                }
            }
            .allowMainThreadQueries()
            .build()
        backup = LearnerDataBackup(context, db)
        runBlocking { wipeEverything() }
    }

    @After
    fun tearDown() {
        runBlocking { wipeEverything() }
        db.close()
        transactions.shutdownNow()
    }

    private suspend fun wipeEverything() {
        db.diagnosticDao().deleteAllLearnerData()
        context.contentDataStore.edit { it.clear() }
        context.getSharedPreferences("flashcards_v1", Context.MODE_PRIVATE).edit().clear().commit()
        File(context.filesDir, "fsrs").deleteRecursively()
    }

    private fun word(id: String, text: String) = SavedWordSenseEntity(
        id = id, senseKey = "key-$id", word = text, lemma = text.lowercase(),
        meaningDe = "Bedeutung", translation = "translation", targetLanguage = "en",
        registerDe = "neutral", exampleDe = "Beispiel", contextSentence = "Kontext",
        sourceTitle = "Quelle", sourceUrl = null, provenance = "test", createdAt = 100
    )

    private fun srs(cardId: String) = SrsCardStateEntity(
        cardId = cardId, stabilityDays = 4f, difficulty = 5f, repetitions = 2,
        lapses = 1, nextReviewAt = 300, lastQuality = 4, lastReviewedAt = 200
    )

    private suspend fun seed(wordId: String, wordText: String, flashcard: String, fsrsLine: String) {
        db.savedVocabularyDao().insert(word(wordId, wordText))
        db.diagnosticDao().upsertSrsState(srs("card-$wordId"))
        context.contentDataStore.edit {
            it[marker] = "marker-$wordId"
            it[stringPreferencesKey("gemini_api_key")] = "AIzaSy-must-never-leave"
        }
        context.getSharedPreferences("flashcards_v1", Context.MODE_PRIVATE).edit().putString("card-$wordId", flashcard).commit()
        File(context.filesDir, "fsrs").apply { mkdirs() }.let { File(it, "fsrs_review_log.tsv").writeText(fsrsLine) }
    }

    private fun words() = runBlocking { db.savedVocabularyDao().getAllOnce().map { it.word } }

    private fun open(bytes: ByteArray): BackupPayload {
        val opened = SonareBackupFormat.open(bytes, null, backup.currentRoomVersion())
        assertTrue("open failed: ${(opened as? BackupOutcome.Fail)?.error?.code}", opened is BackupOutcome.Ok)
        return (opened as BackupOutcome.Ok).value.payload
    }

    @Test
    fun exportThenApplyRestoresEveryStoreAfterAWipe() = runBlocking {
        seed("w1", "Haus", "3,20000", "card-w1\t1000\t3\n")
        val file = backup.export(passphrase = null, deviceLabel = "Test", appVersion = "1.2.6", nowMs = 5_000L)

        wipeEverything()
        assertTrue(words().isEmpty())

        val result = backup.apply(open(file))
        assertTrue("apply failed: ${(result as? BackupOutcome.Fail)?.error?.messageDe}", result is BackupOutcome.Ok)

        assertEquals(listOf("Haus"), words())
        assertEquals(1, db.diagnosticDao().getAllSrsStatesOnce().size)
        assertEquals("marker-w1", context.contentDataStore.data.first()[marker])
        assertEquals("3,20000", context.getSharedPreferences("flashcards_v1", Context.MODE_PRIVATE).getString("card-w1", null))
        assertEquals("card-w1\t1000\t3\n", File(context.filesDir, "fsrs/fsrs_review_log.tsv").readText())
        // Import marks the learner as set up, so the welcome does not show again on the new phone.
        assertTrue(context.getSharedPreferences("sonare_first_run", Context.MODE_PRIVATE).getBoolean("welcome_completed", false))
    }

    @Test
    fun theApiKeyNeverLeavesTheDevice() = runBlocking {
        seed("w1", "Haus", "3,1", "x\n")
        val file = backup.export(null, "Test", "1.2.6", 5_000L)
        val text = String(file, Charsets.UTF_8)
        // Plain backups are gzip+Base64, so also check the decoded payload.
        val payload = open(file)
        assertFalse(payload.dataStores.getValue("german_c1_content").containsKey("gemini_api_key"))
        assertFalse(text.contains("AIzaSy-must-never-leave"))
        assertNotNull(payload.dataStores.getValue("german_c1_content")["test_marker"])
    }

    @Test
    fun automaticSnapshotInventoryAndRestoreUseOnlySyntheticScopedData() = runBlocking {
        val welcome = context.getSharedPreferences("sonare_first_run", Context.MODE_PRIVATE)
        val originalWelcome = welcome.getBoolean("welcome_completed", false)
        val consent = com.example.data.settings.ContentPrefs.VOICE_RECORDING_CONSENT
        val tsv = File(context.filesDir, "progress/sonare-fixture-progress.tsv")
        val source = File(context.filesDir, "my-sources/sonare-fixture-source.txt")
        val audio = File(context.filesDir, "speaking-recordings/sonare-fixture.wav")
        val card = File(context.filesDir, "sentence_cards/sonare-fixture.json")
        val clip = File(context.filesDir, "sentence_cards/sonare-fixture.m4a")
        val draft = "Synthetic writing draft for an isolated backup fixture."
        try {
            AutoBackup.delete(context)
            welcome.edit().putBoolean("welcome_completed", true).commit()
            seed("synth", "Musterwort", "3,1", "synth\t1000\t3\n")
            context.contentDataStore.edit { it[consent] = true }
            db.diagnosticDao().upsertWritingSubmission(com.example.data.local.WritingSubmissionEntity(
                "synth-submission", "synth-prompt", "fixture", draft, "{}", null, 55, 1, 123L
            ))
            listOf(tsv, source, audio, card, clip).forEach { f ->
                f.parentFile?.mkdirs()
                f.writeText("synthetic fixture ${f.name}")
            }
            assertTrue(AutoBackup.writeIfDue(context, db, "fixture", 5_000L))
            val snapshot = open(AutoBackup.file(context).readBytes())
            assertTrue(snapshot.roomTables.getValue("writing_submissions").rows.any { it.contains(draft) })
            assertTrue("speaking_recordings" !in snapshot.roomTables)
            assertTrue("speaking-recordings" !in snapshot.files)
            assertTrue(tsv.name in snapshot.files.getValue("progress"))
            assertTrue(source.name in snapshot.files.getValue("my-sources"))
            assertTrue(card.name in snapshot.files.getValue("sentence_cards"))
            assertTrue(clip.name !in snapshot.files.getValue("sentence_cards"))
            assertEquals(PrefValue.Bool(true), snapshot.dataStores.getValue("german_c1_content")[consent.name])
            assertTrue("gemini_api_key" !in snapshot.dataStores.getValue("german_c1_content"))
            wipeEverything()
            tsv.delete()
            source.delete()
            card.delete()
            assertTrue(backup.apply(snapshot) is BackupOutcome.Ok)
            assertEquals("synthetic fixture ${tsv.name}", tsv.readText())
            assertEquals("synthetic fixture ${source.name}", source.readText())
            assertEquals("synthetic fixture ${card.name}", card.readText())
            assertTrue(backup.collect().roomTables.getValue("writing_submissions").rows.any { it.contains(draft) })
            assertTrue(db.diagnosticDao().getRecentLearningObservations(10).isEmpty())
        } finally {
            listOf(tsv, source, audio, card, clip).forEach { it.delete() }
            AutoBackup.delete(context)
            welcome.edit().putBoolean("welcome_completed", originalWelcome).commit()
        }
    }

    @Test
    fun deletingTheSnapshotDuringItsRoomReadPreventsFinalFileFromReappearing() = runBlocking {
        val welcome = context.getSharedPreferences("sonare_first_run", Context.MODE_PRIVATE)
        val original = welcome.getBoolean("welcome_completed", false)
        val arrived = CountDownLatch(1)
        val resume = CountDownLatch(1)
        try {
            AutoBackup.delete(context)
            welcome.edit().putBoolean("welcome_completed", true).commit()
            seed("synth-race", "Musterwort", "3,1", "fixture\t1000\t3\n")
            pauseNextTransaction.set(arrived to resume)
            val queued = async(Dispatchers.IO) { AutoBackup.writeIfDue(context, db, "fixture", 5_000L) }
            assertTrue("The snapshot reached its real Room export boundary", arrived.await(10, TimeUnit.SECONDS))
            AutoBackup.delete(context)
            resume.countDown()
            assertFalse(queued.await())
            val target = AutoBackup.file(context)
            assertFalse(target.exists())
            assertFalse(File(target.parentFile, "${AutoBackup.FILE_NAME}.tmp").exists())
        } finally {
            resume.countDown()
            pauseNextTransaction.set(null)
            AutoBackup.delete(context)
            welcome.edit().putBoolean("welcome_completed", original).commit()
        }
    }

    @Test
    fun applyReplacesLocalDataInsteadOfMergingIt() = runBlocking {
        seed("old", "Alt", "1,1", "old\n")
        val file = backup.export(null, "Test", "1.2.6", 5_000L)
        // Local state now differs from the file.
        db.savedVocabularyDao().insert(word("extra", "Zusatz"))
        File(context.filesDir, "fsrs/extra.txt").writeText("extra")

        val result = backup.apply(open(file))
        assertTrue(result is BackupOutcome.Ok)
        assertEquals(listOf("Alt"), words())
        assertFalse(File(context.filesDir, "fsrs/extra.txt").exists())
        assertFalse(File(context.filesDir, "fsrs.import-old").exists())
        assertFalse(File(context.filesDir, "fsrs.import-tmp").exists())
    }

    @Test
    fun aFailingImportLeavesTheCurrentStateIntact() = runBlocking {
        seed("keep", "Bleibt", "2,2", "keep\n")
        val good = open(backup.export(null, "Test", "1.2.6", 5_000L))
        // A row that violates NOT NULL passes the schema check (all columns present) and fails inside
        // the Room transaction, after the old rows were deleted: the rollback must bring them back.
        val table = good.roomTables.getValue("saved_word_senses")
        val wordColumn = table.columns.indexOf("word")
        val badRow = table.rows.first().toMutableList().also { it[wordColumn] = null }
        val broken = BackupPayload(
            roomTables = good.roomTables + ("saved_word_senses" to TableDump(table.columns, listOf(badRow))),
            dataStores = good.dataStores.toMutableMap().also { it["german_c1_content"] = mapOf("test_marker" to PrefValue.Str("from-file")) },
            sharedPrefs = good.sharedPrefs,
            files = mapOf("fsrs" to mapOf("fsrs_review_log.tsv" to "from-file\n".toByteArray()))
        )

        val result = backup.apply(broken)

        assertTrue(result is BackupOutcome.Fail)
        assertEquals(BackupErrorCode.APPLY_FAILED, (result as BackupOutcome.Fail).error.code)
        assertEquals(listOf("Bleibt"), words())
        assertEquals("marker-keep", context.contentDataStore.data.first()[marker])
        assertEquals("keep\n", File(context.filesDir, "fsrs/fsrs_review_log.tsv").readText())
    }

    @Test
    fun aTableTheLiveSchemaCannotTakeIsRefusedBeforeAnythingIsDeleted() = runBlocking {
        seed("keep", "Bleibt", "2,2", "keep\n")
        val good = open(backup.export(null, "Test", "1.2.6", 5_000L))
        val lacking = BackupPayload(
            roomTables = good.roomTables + ("saved_word_senses" to TableDump(listOf("id"), listOf(listOf<Any?>("b1")))),
            dataStores = good.dataStores, sharedPrefs = good.sharedPrefs, files = good.files
        )
        val result = backup.apply(lacking)
        assertTrue(result is BackupOutcome.Fail)
        assertEquals(listOf("Bleibt"), words())
    }

    @Test
    fun profileIsSavedKeepsItsCreationDayAndGoesWithTheStore() = runBlocking {
        assertFalse(LocalProfileStore.load(context).exists)
        val first = LocalProfileStore.save(context, "  Andrew ", "", nowMs = 1_000L)
        assertEquals("Andrew", first.displayName)
        val renamed = LocalProfileStore.save(context, "Andi", "AB", nowMs = 9_000L)
        assertEquals(1_000L, renamed.createdAtMs)
        assertEquals("AB", LocalProfileStore.load(context).initials)

        // The full wipe clears the content store; the profile is gone with it.
        context.contentDataStore.edit { it.clear() }
        assertFalse(LocalProfileStore.load(context).exists)
        assertNull(context.contentDataStore.data.first()[stringPreferencesKey("profile_display_name")])
    }

    @Test
    fun profileTravelsInTheBackup() = runBlocking {
        LocalProfileStore.save(context, "Andrew", "", nowMs = 1_000L)
        val file = backup.export(null, "Test", "1.2.6", 5_000L)
        context.contentDataStore.edit { it.clear() }
        assertFalse(LocalProfileStore.load(context).exists)

        backup.apply(open(file))

        val restored = LocalProfileStore.load(context)
        assertEquals("Andrew", restored.displayName)
        assertEquals(1_000L, restored.createdAtMs)
    }
}
