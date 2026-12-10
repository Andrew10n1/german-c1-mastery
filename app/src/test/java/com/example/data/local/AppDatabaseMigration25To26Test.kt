package com.example.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Room 25 -> 26 (29 Nov 2026, bug-scan fix P0-2/C-D1 + D12 + D14).
 *
 * The instrumented MigrationChainTest covers the same migration through
 * runMigrationsAndValidate, but that path seeds v25 from the 25.json schema
 * export — which already has all 9 controller_decision_records columns — so
 * it cannot prove the actual repair. These Robolectric unit tests run the
 * real migration object against a hand-built v25 database whose
 * controller_decision_records table was created by the verbatim 12->13 SQL
 * (7 columns, no confidence/metadataJson), i.e. the exact table a device
 * whose database was created at v12-v14 still holds.
 *
 * The migration is conditional (PRAGMA table_info): a fresh install at v15+
 * already has both columns, and a blind ADD COLUMN would fail those
 * upgrades with "duplicate column name" — so the tests also run the
 * migration twice to prove idempotence.
 *
 * SWEEP-C (29 Nov 2026): the fixture deliberately creates NONE of the seven
 * v3-era tables the prevention sweep flags with no migration reference at
 * all (error_patterns, diagnostic_session_logs, mistake_ledger,
 * pruned_content, ai_generated_slides, ai_generated_vocab,
 * repo_unit_progress), so the new test proves MIGRATION_25_26 creates each
 * with the exact v25 columns.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AppDatabaseMigration25To26Test {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun openV25DatabaseWithSevenColumnDecisionTable(): SupportSQLiteDatabase {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null)
            .callback(object : SupportSQLiteOpenHelper.Callback(25) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    // Verbatim MIGRATION_12_13 CREATE TABLE (7 columns).
                    db.execSQL(
                        """CREATE TABLE IF NOT EXISTS controller_decision_records (
                            decisionId TEXT NOT NULL PRIMARY KEY,
                            decisionType TEXT NOT NULL,
                            selectedAction TEXT NOT NULL,
                            rationale TEXT NOT NULL,
                            evidenceObservationIdsJson TEXT NOT NULL,
                            controllerVersion TEXT NOT NULL,
                            createdAt INTEGER NOT NULL
                        )""".trimIndent()
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS index_controller_decision_records_decisionType_createdAt " +
                            "ON controller_decision_records(decisionType, createdAt)"
                    )
                    // Tables the migration adds indices to (v25 entity columns).
                    // SWEEP-C (29 Nov 2026): diagnostic_session_logs is
                    // deliberately NOT created here any more — the migration
                    // itself must create it (see the new test below), which
                    // also proves the CREATEs run before the D14 index on it.
                    db.execSQL(
                        """CREATE TABLE IF NOT EXISTS content_asset_usages (
                            usageId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            assetId TEXT NOT NULL,
                            epochDay INTEGER NOT NULL,
                            sessionKind TEXT NOT NULL,
                            usedAt INTEGER NOT NULL
                        )""".trimIndent()
                    )
                    db.execSQL(
                        """CREATE TABLE IF NOT EXISTS learning_observations (
                            observationId TEXT NOT NULL PRIMARY KEY,
                            sessionId TEXT,
                            taskType TEXT NOT NULL,
                            itemVersion TEXT NOT NULL,
                            pillarId TEXT,
                            scorePercent INTEGER,
                            dimensionsJson TEXT NOT NULL,
                            rawEvidenceJson TEXT NOT NULL,
                            evaluatorVersion TEXT NOT NULL,
                            confidence REAL NOT NULL,
                            isValid INTEGER NOT NULL,
                            validityReason TEXT,
                            promptId TEXT,
                            recordingUri TEXT,
                            createdAt INTEGER NOT NULL,
                            skillId TEXT
                        )""".trimIndent()
                    )
                    db.execSQL(
                        """CREATE TABLE IF NOT EXISTS speaking_recordings (
                            recordingId TEXT NOT NULL PRIMARY KEY,
                            promptId TEXT NOT NULL,
                            taskType TEXT NOT NULL,
                            audioUri TEXT,
                            transcript TEXT NOT NULL,
                            assessmentObservationId TEXT,
                            evaluatorVersion TEXT NOT NULL,
                            createdAt INTEGER NOT NULL
                        )""".trimIndent()
                    )
                    db.execSQL(
                        """CREATE TABLE IF NOT EXISTS assessment_results (
                            assessmentId TEXT NOT NULL PRIMARY KEY,
                            assessmentType TEXT NOT NULL,
                            pillarId TEXT,
                            scorePercent INTEGER NOT NULL,
                            durationMs INTEGER,
                            structuredPayload TEXT NOT NULL,
                            modelVersion TEXT NOT NULL,
                            provenance TEXT NOT NULL,
                            createdAt INTEGER NOT NULL,
                            rubricVersion TEXT NOT NULL DEFAULT 'legacy-unversioned'
                        )""".trimIndent()
                    )
                    db.execSQL(
                        """CREATE TABLE IF NOT EXISTS writing_submissions (
                            submissionId TEXT NOT NULL PRIMARY KEY,
                            promptId TEXT NOT NULL,
                            writingType TEXT NOT NULL,
                            draftText TEXT NOT NULL,
                            feedbackJson TEXT NOT NULL,
                            rewrittenText TEXT,
                            scorePercent INTEGER NOT NULL,
                            attemptNumber INTEGER NOT NULL,
                            createdAt INTEGER NOT NULL
                        )""".trimIndent()
                    )
                    db.execSQL(
                        """CREATE TABLE IF NOT EXISTS srs_card_state (
                            cardId TEXT NOT NULL PRIMARY KEY,
                            stabilityDays REAL NOT NULL,
                            difficulty REAL NOT NULL,
                            repetitions INTEGER NOT NULL,
                            lapses INTEGER NOT NULL,
                            nextReviewAt INTEGER NOT NULL,
                            lastQuality INTEGER NOT NULL,
                            lastReviewedAt INTEGER NOT NULL DEFAULT 0
                        )""".trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()
        return FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase
    }

    private fun tableColumns(db: SupportSQLiteDatabase, table: String): Map<String, String> {
        val columns = mutableMapOf<String, String>()
        db.query("PRAGMA table_info(`$table`)").use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            val typeIndex = cursor.getColumnIndexOrThrow("type")
            while (cursor.moveToNext()) {
                columns[cursor.getString(nameIndex)] = cursor.getString(typeIndex)
            }
        }
        return columns
    }

    @Test
    fun `migration 25 to 26 adds the missing decision columns with entity defaults`() {
        val db = openV25DatabaseWithSevenColumnDecisionTable()
        try {
            // A pre-existing decision row, as written by the 7-column table.
            db.execSQL(
                "INSERT INTO controller_decision_records (decisionId, decisionType, selectedAction, rationale, evidenceObservationIdsJson, controllerVersion, createdAt) " +
                    "VALUES ('d1', 'PLAN', 'ACT', 'why', '[]', 'v1', 1000)"
            )
            // Pre-existing duplicate usage rows for D12 (same asset + day).
            db.execSQL(
                "INSERT INTO content_asset_usages (assetId, epochDay, sessionKind, usedAt) " +
                    "VALUES ('asset-a', 20780, 'SESSION', 1000)"
            )
            db.execSQL(
                "INSERT INTO content_asset_usages (assetId, epochDay, sessionKind, usedAt) " +
                    "VALUES ('asset-a', 20780, 'SESSION', 2000)"
            )
            AppDatabase.migrations.single { it.startVersion == 25 }.migrate(db)

            val columns = tableColumns(db, "controller_decision_records")
            assertEquals(
                listOf("decisionId", "decisionType", "selectedAction", "rationale", "evidenceObservationIdsJson", "controllerVersion", "createdAt", "confidence", "metadataJson"),
                columns.keys.toList()
            )
            assertEquals("REAL", columns["confidence"])
            assertEquals("TEXT", columns["metadataJson"])
            db.query("SELECT confidence, metadataJson FROM controller_decision_records WHERE decisionId = 'd1'").use { cursor ->
                assertTrue("Pre-existing decision row must survive 25->26.", cursor.moveToFirst())
                assertEquals("Pre-existing row takes the entity default confidence.", 1.0, cursor.getDouble(0), 0.0001)
                assertEquals("Pre-existing row takes the entity default metadataJson.", "{}", cursor.getString(1))
            }
            // D12: duplicates deduped to the earliest row, unique index present.
            db.query("SELECT COUNT(*) FROM content_asset_usages WHERE assetId = 'asset-a' AND epochDay = 20780").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Duplicate usage rows must be deduped to one.", 1, cursor.getInt(0))
            }
            db.query("SELECT usedAt FROM content_asset_usages WHERE assetId = 'asset-a' AND epochDay = 20780").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("The earliest usage row is kept.", 1000, cursor.getLong(0))
            }
            db.query(
                "SELECT sql FROM sqlite_master WHERE type = 'index' AND name = 'index_content_asset_usages_assetId_epochDay'"
            ).use { cursor ->
                assertTrue("Unique (assetId, epochDay) index must exist.", cursor.moveToFirst())
                assertTrue(cursor.getString(0).contains("CREATE UNIQUE INDEX"))
            }
            // D14: all six query indices exist.
            listOf(
                "index_learning_observations_taskType_itemVersion_createdAt",
                "index_speaking_recordings_promptId",
                "index_assessment_results_assessmentType",
                "index_writing_submissions_promptId",
                "index_diagnostic_session_logs_timestamp",
                "index_srs_card_state_nextReviewAt"
            ).forEach { indexName ->
                db.query(
                    "SELECT name FROM sqlite_master WHERE type = 'index' AND name = '$indexName'"
                ).use { cursor ->
                    assertTrue("Index $indexName must exist after 25->26.", cursor.moveToFirst())
                }
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun `migration 25 to 26 creates the seven v3-era tables when a dormant database lacks them`() {
        // SWEEP-C (29 Nov 2026): seven of the sweep-flagged tables have no
        // reference in any migration at all. A dormant database from the
        // Nov 20-21 v3->15 sprint that lacks one would pass every migration
        // and fail Room's final validation. The fixture above creates none
        // of the seven (not even diagnostic_session_logs), so this test
        // proves MIGRATION_25_26 creates each with the exact v25 columns.
        val db = openV25DatabaseWithSevenColumnDecisionTable()
        try {
            AppDatabase.migrations.single { it.startVersion == 25 }.migrate(db)
            val expected = mapOf(
                "error_patterns" to listOf("archetypeId", "errorCount", "remediationCount", "lastTriggeredAt"),
                "diagnostic_session_logs" to listOf("id", "timestamp", "pillarId", "difficulty", "isCorrect", "responseTimeMs", "archetypeId"),
                "mistake_ledger" to listOf("mistakeKey", "sourceItemId", "pillarId", "archetypeId", "contextSnippet", "wrongChoice", "correctForm", "explanationDe", "occurrences", "remediationPasses", "isResolved", "lastSeenAt"),
                "pruned_content" to listOf("contentId", "contentType", "pillarId", "titleLabel", "reason", "minutesSaved", "prunedAt"),
                "ai_generated_slides" to listOf("id", "pillarId", "headline", "subheadline", "diagramTypeName", "formulaBefore", "formulaAfter", "highlightRule", "keyInsight", "microExampleDe", "microExampleGloss", "commonTrap", "createdAt"),
                "ai_generated_vocab" to listOf("id", "pillarId", "expression", "grammarTag", "register", "meaningEn", "exampleDe", "trapWarning", "visualHint", "diagramTypeName", "createdAt"),
                "repo_unit_progress" to listOf("unitId", "masteryScore", "visualDone", "puzzleDone", "bookDone", "situationDone", "lastPracticedAt")
            )
            expected.forEach { (table, columns) ->
                assertEquals(
                    "Table $table must be created by 25->26 with the v25 columns.",
                    columns,
                    tableColumns(db, table).keys.toList()
                )
            }
            // The D14 index on diagnostic_session_logs must exist too, which
            // proves the CREATE ran before the index statement.
            db.query(
                "SELECT name FROM sqlite_master WHERE type = 'index' AND name = 'index_diagnostic_session_logs_timestamp'"
            ).use { cursor ->
                assertTrue("Index index_diagnostic_session_logs_timestamp must exist after 25->26.", cursor.moveToFirst())
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun `migration 25 to 26 is idempotent when the columns already exist`() {
        // Fresh installs at v15+ already hold the 9-column table (Room
        // creates it from the entity). Running the migration on such a
        // database must be a no-op, not a "duplicate column name" failure.
        val db = openV25DatabaseWithSevenColumnDecisionTable()
        try {
            val migration = AppDatabase.migrations.single { it.startVersion == 25 }
            migration.migrate(db)
            migration.migrate(db)
            assertEquals(
                listOf("decisionId", "decisionType", "selectedAction", "rationale", "evidenceObservationIdsJson", "controllerVersion", "createdAt", "confidence", "metadataJson"),
                tableColumns(db, "controller_decision_records").keys.toList()
            )
        } finally {
            db.close()
        }
    }
}
