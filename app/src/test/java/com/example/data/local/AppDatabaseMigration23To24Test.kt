package com.example.data.local

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Phase 3 item 4: Room 23 -> 24 adds
 * FOREIGN KEY(lessonId) REFERENCES authentic_lessons(lessonId)
 * ON DELETE CASCADE on authentic_lesson_stages, with an orphan purge in the
 * migration. The instrumented MigrationChainTest covers the same migration
 * through runMigrationsAndValidate, but that path needs the generated
 * 24.json schema export (see its @Ignore) and CI only compile-gates
 * androidTest — so these Robolectric unit tests run the real migration
 * object against a hand-built v23 database and assert the same outcomes.
 * The v23 CREATE TABLE text below is Room's own 23.json createSql, verbatim.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AppDatabaseMigration23To24Test {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun openV23Database(): SupportSQLiteDatabase {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null)
            .callback(object : SupportSQLiteOpenHelper.Callback(23) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `authentic_lessons` (`lessonId` TEXT NOT NULL, `resourceId` TEXT NOT NULL, `epochDay` INTEGER NOT NULL, `learnerFingerprint` TEXT NOT NULL, `sourceTitle` TEXT NOT NULL, `sourceUrl` TEXT NOT NULL, `provenance` TEXT NOT NULL, `generationState` TEXT NOT NULL, `generationError` TEXT, `validatedPayloadJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`lessonId`))"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `authentic_lesson_stages` (`stageId` TEXT NOT NULL, `lessonId` TEXT NOT NULL, `ordinal` INTEGER NOT NULL, `skillId` TEXT NOT NULL, `estimatedMinutes` INTEGER NOT NULL, `status` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, `evidenceObservationId` TEXT, `completedAt` INTEGER, PRIMARY KEY(`stageId`))"
                    )
                    db.execSQL(
                        "CREATE UNIQUE INDEX IF NOT EXISTS `index_authentic_lesson_stages_lessonId_ordinal` ON `authentic_lesson_stages` (`lessonId`, `ordinal`)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()
        return FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase
    }

    @Test
    fun `migration 23 to 24 purges orphan stages and adds the lesson foreign key`() {
        val db = openV23Database()
        try {
            db.execSQL(
                "INSERT INTO authentic_lessons (lessonId, resourceId, epochDay, learnerFingerprint, sourceTitle, sourceUrl, provenance, generationState, generationError, validatedPayloadJson, createdAt, updatedAt) " +
                    "VALUES ('L1', 'r1', 20780, 'fp', 'Title', 'https://example.org', 'test', 'READY', NULL, '{}', 1, 1)"
            )
            db.execSQL(
                "INSERT INTO authentic_lesson_stages (stageId, lessonId, ordinal, skillId, estimatedMinutes, status, payloadJson, evidenceObservationId, completedAt) " +
                    "VALUES ('S1', 'L1', 0, 'READING', 5, 'PENDING', '{}', NULL, NULL)"
            )
            db.execSQL(
                "INSERT INTO authentic_lesson_stages (stageId, lessonId, ordinal, skillId, estimatedMinutes, status, payloadJson, evidenceObservationId, completedAt) " +
                    "VALUES ('S2', 'missing', 0, 'READING', 5, 'PENDING', '{}', NULL, NULL)"
            )
            AppDatabase.migrations.single { it.startVersion == 23 }.migrate(db)

            // Valid stage survives verbatim, all columns intact.
            db.query("SELECT * FROM authentic_lesson_stages WHERE stageId = 'S1'").use { cursor ->
                assertTrue("Valid stage S1 must survive the migration.", cursor.moveToFirst())
                assertEquals("L1", cursor.getString(cursor.getColumnIndexOrThrow("lessonId")))
                assertEquals(0, cursor.getInt(cursor.getColumnIndexOrThrow("ordinal")))
                assertEquals("READING", cursor.getString(cursor.getColumnIndexOrThrow("skillId")))
                assertEquals(5, cursor.getInt(cursor.getColumnIndexOrThrow("estimatedMinutes")))
                assertEquals("PENDING", cursor.getString(cursor.getColumnIndexOrThrow("status")))
                assertEquals("{}", cursor.getString(cursor.getColumnIndexOrThrow("payloadJson")))
                assertTrue("Expected exactly one S1 row.", !cursor.moveToNext())
            }
            // Orphan stage is purged.
            db.query("SELECT COUNT(*) FROM authentic_lesson_stages WHERE stageId = 'S2'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0, cursor.getInt(0))
            }
            // Unique index is recreated on the new table.
            db.query(
                "SELECT name FROM sqlite_master WHERE type = 'index' AND name = 'index_authentic_lesson_stages_lessonId_ordinal'"
            ).use { cursor ->
                assertTrue("Unique (lessonId, ordinal) index must exist after migration.", cursor.moveToFirst())
            }
            // The foreign key is declared on the new table.
            db.query("PRAGMA foreign_key_list(`authentic_lesson_stages`)").use { cursor ->
                assertTrue("The migrated stages table must declare a foreign key.", cursor.moveToFirst())
                assertEquals("authentic_lessons", cursor.getString(cursor.getColumnIndexOrThrow("table")))
                assertEquals("lessonId", cursor.getString(cursor.getColumnIndexOrThrow("from")))
                assertEquals("lessonId", cursor.getString(cursor.getColumnIndexOrThrow("to")))
                assertEquals("CASCADE", cursor.getString(cursor.getColumnIndexOrThrow("on_delete")))
                assertTrue("Expected exactly one foreign key.", !cursor.moveToNext())
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun `lesson stage with unknown lesson id is rejected by the foreign key`() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            val dao = db.authenticLessonDao()
            assertThrows(SQLiteConstraintException::class.java) {
                runBlocking {
                    dao.insertStages(
                        listOf(
                            AuthenticLessonStageEntity(
                                stageId = "orphan-stage", lessonId = "no-such-lesson",
                                ordinal = 0, skillId = "READING", estimatedMinutes = 5,
                                status = "PENDING", payloadJson = "{}",
                                evidenceObservationId = null, completedAt = null
                            )
                        )
                    )
                }
            }
        } finally {
            db.close()
        }
    }
}
