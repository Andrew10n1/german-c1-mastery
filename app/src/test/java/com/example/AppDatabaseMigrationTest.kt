package com.example

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppDatabaseMigrationTest {
    @Test
    fun `shipped version 3 migrates to current schema without dropping learner data`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val callback = object : SupportSQLiteOpenHelper.Callback(10) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE pillar_mastery (
                        pillarId TEXT NOT NULL PRIMARY KEY,
                        masteryScore REAL NOT NULL,
                        confidenceSigma REAL NOT NULL
                    )"""
                )
                db.execSQL(
                    "INSERT INTO pillar_mastery (pillarId, masteryScore, confidenceSigma) VALUES ('rhetorik', 61.0, 14.0)"
                )
                db.execSQL(
                    """CREATE TABLE ai_generated_quiz (
                        id TEXT NOT NULL PRIMARY KEY,
                        pillarId TEXT NOT NULL
                    )"""
                )
                db.execSQL("INSERT INTO ai_generated_quiz (id, pillarId) VALUES ('legacy-quiz', 'rhetorik')")
                var version = 3
                while (version < 10) {
                    val migration = AppDatabase.migrations.single { it.startVersion == version }
                    migration.migrate(db)
                    version = migration.endVersion
                }
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                error("Unexpected upgrade from $oldVersion to $newVersion.")
            }
        }
        val currentHelper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(callback)
                .build()
        )

        try {
            val db = currentHelper.writableDatabase
            db.query("SELECT masteryScore FROM pillar_mastery WHERE pillarId = 'rhetorik'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(61.0, cursor.getDouble(0), 0.001)
            }
            db.query("SELECT id FROM ai_generated_quiz WHERE id = 'legacy-quiz'").use { cursor ->
                assertTrue(cursor.moveToFirst())
            }
            assertColumnExists(db, "pillar_mastery", "activityCompletionCount")
            assertColumnExists(db, "learning_observations", "skillId")
            assertColumnExists(db, "adaptive_task_evidence", "scorePercent")
            assertColumnExists(db, "ai_generated_quiz", "generatedContentKey")
            assertColumnExists(db, "ai_generated_quiz", "sourceResourceAccessNote")
            assertColumnExists(db, "adaptive_learning_tasks", "sourceResourceAccessNote")
            assertColumnExists(db, "adaptive_task_prompts", "sourceResourceAccessNote")
            assertTableExists(db, "generated_content_versions")
            assertTableExists(db, "daily_activity")
        } finally {
            currentHelper.close()
        }
    }

    private fun assertColumnExists(db: SupportSQLiteDatabase, table: String, column: String) {
        db.query("PRAGMA table_info(`$table`)").use { cursor ->
            val nameColumn = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) {
                if (cursor.getString(nameColumn) == column) return
            }
        }
        throw AssertionError("Expected $table.$column after migration.")
    }

    private fun assertTableExists(db: SupportSQLiteDatabase, table: String) {
        db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = '$table'").use { cursor ->
            assertTrue("Expected table $table after migration.", cursor.moveToFirst())
        }
    }
}
