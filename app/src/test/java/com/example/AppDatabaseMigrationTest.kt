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
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AppDatabaseMigrationTest {
    @Test
    fun `shipped version 3 migrates to current schema without dropping learner data`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val callback = object : SupportSQLiteOpenHelper.Callback(23) {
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
                db.execSQL(
                    """CREATE TABLE controller_config (
                        id INTEGER NOT NULL PRIMARY KEY,
                        planMode TEXT NOT NULL,
                        sessionsInMode INTEGER NOT NULL DEFAULT 0
                    )"""
                )
                db.execSQL("INSERT INTO controller_config (id, planMode, sessionsInMode) VALUES (1, 'NORMAL', 7)")
                db.execSQL(
                    """CREATE TABLE srs_card_state (
                        cardId TEXT NOT NULL PRIMARY KEY,
                        stabilityDays REAL NOT NULL,
                        difficulty REAL NOT NULL,
                        repetitions INTEGER NOT NULL,
                        lapses INTEGER NOT NULL,
                        nextReviewAt INTEGER NOT NULL,
                        lastQuality INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    "INSERT INTO srs_card_state VALUES ('legacy-card', 5.0, 4.0, 2, 0, 5000, 3)"
                )
                var version = 3
                while (version < 23) {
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
            assertColumnExists(db, "srs_card_state", "lastReviewedAt")
            assertTableExists(db, "generated_content_versions")
            assertTableExists(db, "daily_activity")
            assertTableExists(db, "mastery_events")
            assertTableExists(db, "content_gate_results")
            assertTableExists(db, "controller_decision_records")
            assertTableExists(db, "reading_mission_steps")
            assertTableExists(db, "offline_assessment_queue")
            assertTableExists(db, "writing_submissions")
            assertTableExists(db, "authentic_lessons")
            assertTableExists(db, "authentic_lesson_stages")
            assertTableExists(db, "saved_word_senses")
            assertTableExists(db, "cached_article_bodies")
            assertTableExists(db, "story_arc_progress")
            assertTableExists(db, "content_assets")
            assertTableExists(db, "content_asset_usages")
            assertColumnExists(db, "assessment_results", "rubricVersion")
            assertColumnExists(db, "controller_config", "repairRequestSessions")
            assertColumnExists(db, "controller_config", "recoverySessions")
            assertColumnExists(db, "controller_config", "repairStuckSessions")
            db.query("SELECT planMode, sessionsInMode, repairRequestSessions, recoverySessions, repairStuckSessions FROM controller_config WHERE id = 1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("NORMAL", cursor.getString(0))
                assertEquals(7, cursor.getInt(1))
                assertEquals(0, cursor.getInt(2))
                assertEquals(0, cursor.getInt(3))
                assertEquals(0, cursor.getInt(4))
            }
            db.query("SELECT cardId, lastReviewedAt FROM srs_card_state WHERE cardId = 'legacy-card'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("legacy-card", cursor.getString(0))
                assertEquals(0L, cursor.getLong(1))
            }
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

    @Test
    fun `shipped versions 21 to 23 preserve controller_config and content_assets data`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // Schema as it existed at version 21: content_assets just introduced
        // (MIGRATION_20_21), controller_config pre-repair-stability columns.
        val callback = object : SupportSQLiteOpenHelper.Callback(21) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE controller_config (
                        id INTEGER NOT NULL PRIMARY KEY,
                        planMode TEXT NOT NULL,
                        sessionsInMode INTEGER NOT NULL DEFAULT 0
                    )"""
                )
                db.execSQL("INSERT INTO controller_config (id, planMode, sessionsInMode) VALUES (1, 'NORMAL', 7)")
                db.execSQL(
                    """CREATE TABLE content_assets (
                        sourceUrl TEXT NOT NULL PRIMARY KEY,
                        assetId TEXT NOT NULL,
                        kind TEXT NOT NULL,
                        title TEXT NOT NULL,
                        sourceName TEXT NOT NULL,
                        stage TEXT NOT NULL,
                        extractionJson TEXT NOT NULL,
                        objectivesJson TEXT NOT NULL,
                        tasksJson TEXT NOT NULL,
                        validationJson TEXT NOT NULL,
                        qualityScore INTEGER NOT NULL,
                        qualityState TEXT NOT NULL,
                        usageCount INTEGER NOT NULL,
                        lastUsedAt INTEGER NOT NULL,
                        discoveredAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """INSERT INTO content_assets (sourceUrl, assetId, kind, title, sourceName, stage,
                        extractionJson, objectivesJson, tasksJson, validationJson, qualityScore, qualityState,
                        usageCount, lastUsedAt, discoveredAt, updatedAt)
                        VALUES ('https://example.org/a', 'a1', 'AUDIO', 'Titel', 'Quelle', 'INPUT',
                        '{}', '[]', '[]', '{}', 80, 'VERIFIED', 2, 1000, 900, 1000)"""
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                error("Unexpected upgrade from $oldVersion to $newVersion.")
            }
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(callback)
                .build()
        )
        try {
            val db = helper.writableDatabase
            // Run only the 21→23 chain.
            for (version in 21..22) {
                AppDatabase.migrations.single { it.startVersion == version }.migrate(db)
            }

            // Pre-existing controller_config row survived with the new columns defaulted to 0.
            db.query("SELECT planMode, sessionsInMode, repairRequestSessions, recoverySessions, repairStuckSessions FROM controller_config WHERE id = 1").use { cursor ->
                assertTrue("controller_config row lost in 21→23", cursor.moveToFirst())
                assertEquals("NORMAL", cursor.getString(0))
                assertEquals(7, cursor.getInt(1))
                assertEquals(0, cursor.getInt(2))
                assertEquals(0, cursor.getInt(3))
                assertEquals(0, cursor.getInt(4))
            }
            // content_assets row survived untouched (21→22/22→23 never touch it).
            db.query("SELECT assetId, qualityState FROM content_assets WHERE sourceUrl = 'https://example.org/a'").use { cursor ->
                assertTrue("content_assets row lost in 21→23", cursor.moveToFirst())
                assertEquals("a1", cursor.getString(0))
                assertEquals("VERIFIED", cursor.getString(1))
            }
        } finally {
            helper.close()
        }
    }
}
