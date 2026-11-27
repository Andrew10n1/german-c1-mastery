package com.example.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationChainTest {
    private val helper by lazy {
        MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            AppDatabase::class.java
        )
    }

    @Test
    fun migration_15_to_23_preserves_all_existing_rows_through_full_chain() {
        val databaseName = "migration-chain-15-23"
        val oldDatabase = helper.createDatabase(databaseName, 15)
        val originalRows = try {
            insertAndSnapshotEveryUserTable(oldDatabase)
        } finally {
            oldDatabase.close()
        }

        val migratedDatabase = helper.runMigrationsAndValidate(
            databaseName,
            23,
            true,
            *AppDatabase.migrations.toTypedArray()
        )
        try {
            originalRows.forEach { row ->
                assertRowUnchanged(migratedDatabase, row)
            }
        } finally {
            migratedDatabase.close()
        }
    }

    @Test
    @Ignore("needs canonical schema export for version 3")
    fun migration_3_to_4_preserves_all_existing_rows() {
        // assessment_results and speaking_benchmark_ratings are created by this migration.
        assertMigrationPreservesRows(fromVersion = 3, toVersion = 4)
    }

    @Test
    @Ignore("needs canonical schema export for version 4")
    fun migration_4_to_5_preserves_all_existing_rows() {
        // learning_observations and speaking_recordings are created by this migration.
        assertMigrationPreservesRows(fromVersion = 4, toVersion = 5)
    }

    @Test
    @Ignore("needs canonical schema export for version 5")
    fun migration_5_to_6_preserves_all_existing_rows() {
        assertMigrationPreservesRows(fromVersion = 5, toVersion = 6)
    }

    @Test
    @Ignore("needs canonical schema export for version 6")
    fun migration_6_to_7_preserves_all_existing_rows() {
        // adaptive_learning_tasks and adaptive_task_evidence are created by this migration.
        assertMigrationPreservesRows(fromVersion = 6, toVersion = 7)
    }

    @Test
    @Ignore("needs canonical schema export for version 7")
    fun migration_7_to_8_preserves_all_existing_rows() {
        // adaptive_task_prompts is created by this migration.
        assertMigrationPreservesRows(fromVersion = 7, toVersion = 8)
    }

    @Test
    @Ignore("needs canonical schema export for version 8")
    fun migration_8_to_9_preserves_all_existing_rows() {
        // generated_content_versions is created by this migration.
        assertMigrationPreservesRows(fromVersion = 8, toVersion = 9)
    }

    @Test
    @Ignore("needs canonical schema export for version 9")
    fun migration_9_to_10_preserves_all_existing_rows() {
        // daily_activity is created by this migration.
        assertMigrationPreservesRows(fromVersion = 9, toVersion = 10)
    }

    private fun assertMigrationPreservesRows(fromVersion: Int, toVersion: Int) {
        val databaseName = "migration-chain-$fromVersion-$toVersion"
        val oldDatabase = helper.createDatabase(databaseName, fromVersion)
        val originalRows = try {
            insertAndSnapshotEveryUserTable(oldDatabase)
        } finally {
            oldDatabase.close()
        }

        val migration = AppDatabase.migrations.single {
            it.startVersion == fromVersion && it.endVersion == toVersion
        }
        val migratedDatabase = helper.runMigrationsAndValidate(
            databaseName,
            toVersion,
            true,
            migration
        )
        try {
            originalRows.forEach { row ->
                assertRowUnchanged(migratedDatabase, row)
            }
        } finally {
            migratedDatabase.close()
        }
    }

    private fun insertAndSnapshotEveryUserTable(
        database: SupportSQLiteDatabase
    ): List<TableRowSnapshot> {
        val tableNames = mutableListOf<String>()
        database.query(
            """
            SELECT name
            FROM sqlite_master
            WHERE type = 'table'
              AND name NOT LIKE 'sqlite_%'
              AND name NOT IN ('room_master_table', 'android_metadata')
            ORDER BY name
            """.trimIndent()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                tableNames += cursor.getString(0)
            }
        }

        return tableNames.map { tableName ->
            val columns = tableColumns(database, tableName)
            val integerPrimaryKeyCount = columns.count {
                it.primaryKeyPosition > 0 && it.type.equals("INTEGER", ignoreCase = true)
            }
            val primaryKeyColumnCount = columns.count { it.primaryKeyPosition > 0 }
            val values = ContentValues()
            columns.forEach { column ->
                if (
                    integerPrimaryKeyCount == 1 &&
                    primaryKeyColumnCount == 1 &&
                    column.primaryKeyPosition > 0 &&
                    column.type.equals("INTEGER", ignoreCase = true)
                ) {
                    return@forEach
                }
                putDeterministicValue(values, tableName, column)
            }

            val insertedRowId = database.insert(
                tableName,
                SQLiteDatabase.CONFLICT_ABORT,
                values
            )
            assertNotEquals("Could not insert a test row into $tableName.", -1L, insertedRowId)
            snapshotSingleRow(database, tableName, columns.map { it.name })
        }
    }

    private fun tableColumns(
        database: SupportSQLiteDatabase,
        tableName: String
    ): List<TableColumn> {
        val columns = mutableListOf<TableColumn>()
        database.query("PRAGMA table_info(`$tableName`)").use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            val typeIndex = cursor.getColumnIndexOrThrow("type")
            val primaryKeyIndex = cursor.getColumnIndexOrThrow("pk")
            while (cursor.moveToNext()) {
                columns += TableColumn(
                    name = cursor.getString(nameIndex),
                    type = cursor.getString(typeIndex),
                    primaryKeyPosition = cursor.getInt(primaryKeyIndex)
                )
            }
        }
        assertTrue("Expected columns for table $tableName.", columns.isNotEmpty())
        return columns
    }

    private fun putDeterministicValue(
        values: ContentValues,
        tableName: String,
        column: TableColumn
    ) {
        val normalizedName = column.name.lowercase()
        when {
            column.type.contains("INT", ignoreCase = true) -> {
                val value = if (
                    normalizedName.startsWith("is") ||
                    normalizedName == "assisted" ||
                    normalizedName == "diagnosticcalibrated"
                ) 1L else 37L
                values.put(column.name, value)
            }
            column.type.contains("REAL", ignoreCase = true) ||
                column.type.contains("FLOA", ignoreCase = true) ||
                column.type.contains("DOUB", ignoreCase = true) -> {
                values.put(column.name, 37.25)
            }
            column.type.contains("BLOB", ignoreCase = true) -> {
                values.put(column.name, byteArrayOf(3, 7, 10))
            }
            else -> values.put(column.name, "migration-$tableName-${column.name}")
        }
    }

    private fun snapshotSingleRow(
        database: SupportSQLiteDatabase,
        tableName: String,
        expectedColumns: List<String>
    ): TableRowSnapshot {
        database.query("SELECT * FROM `$tableName`").use { cursor ->
            assertTrue("Expected one inserted row in $tableName.", cursor.moveToFirst())
            val values = expectedColumns.associateWith { columnName ->
                cursor.getString(cursor.getColumnIndexOrThrow(columnName))
            }
            assertTrue("Expected exactly one inserted row in $tableName.", !cursor.moveToNext())
            return TableRowSnapshot(tableName, values)
        }
    }

    private fun assertRowUnchanged(
        database: SupportSQLiteDatabase,
        expected: TableRowSnapshot
    ) {
        database.query("SELECT * FROM `${expected.tableName}`").use { cursor ->
            assertTrue("Expected migrated row in ${expected.tableName}.", cursor.moveToFirst())
            expected.values.forEach { (columnName, expectedValue) ->
                assertEquals(
                    "${expected.tableName}.$columnName changed during migration.",
                    expectedValue,
                    cursor.getString(cursor.getColumnIndexOrThrow(columnName))
                )
            }
            assertTrue(
                "Expected exactly one migrated row in ${expected.tableName}.",
                !cursor.moveToNext()
            )
        }
    }

    private data class TableColumn(
        val name: String,
        val type: String,
        val primaryKeyPosition: Int
    )

    private data class TableRowSnapshot(
        val tableName: String,
        val values: Map<String, String?>
    )
}
