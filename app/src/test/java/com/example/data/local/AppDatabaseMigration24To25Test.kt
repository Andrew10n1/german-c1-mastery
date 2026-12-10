package com.example.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.domain.engine.DiscussionProgress
import com.example.domain.engine.DiscussionTurn
import com.example.domain.engine.completedDiscussionTopicIds
import com.example.domain.engine.discussedDiscussionTopicIds
import com.example.domain.engine.toDiscussionProgress
import com.example.domain.engine.toTurnEntities
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Room 24 -> 25 adds the `discussion_turns` table (one row per learner
 * discussion turn, composite PK (topicId, turnIndex), index on topicId)
 * for durable discussion progression (MASTER-SPEC §19). No existing
 * table is touched. The instrumented MigrationChainTest covers the same
 * migration through runMigrationsAndValidate, but that path needs the
 * generated 24.json/25.json schema exports (see its @Ignore) and CI only
 * compile-gates androidTest — so these Robolectric unit tests run the
 * real migration object against a hand-built v24 database and assert the
 * same outcomes, plus the DAO round-trip through the real v25 schema.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AppDatabaseMigration24To25Test {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun openV24Database(): SupportSQLiteDatabase {
        // The 24->25 migration only creates a new table, so the v24
        // database needs no pre-existing tables for this test.
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null)
            .callback(object : SupportSQLiteOpenHelper.Callback(24) {
                override fun onCreate(db: SupportSQLiteDatabase) {}

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()
        return FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase
    }

    @Test
    fun `migration 24 to 25 creates discussion turns with the entity schema`() {
        val db = openV24Database()
        try {
            AppDatabase.migrations.single { it.startVersion == 24 }.migrate(db)

            db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'discussion_turns'").use { cursor ->
                assertTrue("discussion_turns must exist after the migration.", cursor.moveToFirst())
            }
            db.query("PRAGMA table_info(`discussion_turns`)").use { cursor ->
                val nameIndex = cursor.getColumnIndexOrThrow("name")
                val typeIndex = cursor.getColumnIndexOrThrow("type")
                val notNullIndex = cursor.getColumnIndexOrThrow("notnull")
                val pkIndex = cursor.getColumnIndexOrThrow("pk")
                val columns = mutableListOf<String>()
                val types = mutableMapOf<String, String>()
                val pkPositions = mutableMapOf<String, Int>()
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIndex)
                    columns += name
                    types[name] = cursor.getString(typeIndex)
                    if (name != "perspectiveId") {
                        assertEquals("Column $name must be NOT NULL.", 1, cursor.getInt(notNullIndex))
                    }
                    pkPositions[name] = cursor.getInt(pkIndex)
                }
                assertEquals(
                    listOf("topicId", "turnIndex", "perspectiveId", "replyText", "recordedAt"),
                    columns
                )
                assertEquals("TEXT", types["topicId"])
                assertEquals("INTEGER", types["turnIndex"])
                assertEquals("TEXT", types["replyText"])
                assertEquals("INTEGER", types["recordedAt"])
                assertEquals("Composite PK position of topicId.", 1, pkPositions["topicId"])
                assertEquals("Composite PK position of turnIndex.", 2, pkPositions["turnIndex"])
                assertEquals("perspectiveId is not part of the PK.", 0, pkPositions["perspectiveId"])
            }
            // perspectiveId is the only nullable column (a turn may argue no perspective).
            db.query("PRAGMA table_info(`discussion_turns`)").use { cursor ->
                val nameIndex = cursor.getColumnIndexOrThrow("name")
                val notNullIndex = cursor.getColumnIndexOrThrow("notnull")
                while (cursor.moveToNext()) {
                    if (cursor.getString(nameIndex) == "perspectiveId") {
                        assertEquals("perspectiveId must be nullable.", 0, cursor.getInt(notNullIndex))
                    }
                }
            }
            db.query(
                "SELECT name FROM sqlite_master WHERE type = 'index' AND name = 'index_discussion_turns_topicId'"
            ).use { cursor ->
                assertTrue("Index on discussion_turns(topicId) must exist after migration.", cursor.moveToFirst())
            }
            db.query("SELECT COUNT(*) FROM discussion_turns").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("The new table starts empty.", 0, cursor.getInt(0))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun `discussion turns round-trip through the dao and restore completion`() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            val dao = db.diagnosticDao()
            val progress = DiscussionProgress.EMPTY
                .recordTurn(DiscussionTurn("ai", "efficiency", "Meiner Ansicht nach spart KI Zeit im Alltag."))
                .recordTurn(DiscussionTurn("ai", "risk", "Zugegebenermaßen entlastet KI viele Teams."))
                .recordTurn(DiscussionTurn("ai", "risk", "Da würde ich widersprechen, weil Verantwortung verlagert wird."))
                .recordTurn(DiscussionTurn("mobility", null, "Meiner Ansicht nach ist Mobilität wichtig."))
            assertTrue("Fixture must complete the ai topic in memory.", progress.isTopicComplete("ai"))
            assertFalse("One turn must not complete the mobility topic.", progress.isTopicComplete("mobility"))

            runBlocking {
                dao.replaceDiscussionTurnsForTopic("ai", progress.toTurnEntities(now = 1_000L).filter { it.topicId == "ai" })
                dao.replaceDiscussionTurnsForTopic("mobility", progress.toTurnEntities(now = 1_000L).filter { it.topicId == "mobility" })

                val stored = dao.getDiscussionTurnsOnce()
                assertEquals("Four turns stored.", 4, stored.size)
                assertEquals("Rows are ordered by topic, then turn.", listOf("ai", "ai", "ai", "mobility"), stored.map { it.topicId })
                assertEquals(listOf(0, 1, 2, 0), stored.map { it.turnIndex })
                assertEquals("Save timestamp is recorded.", listOf(1_000L), stored.map { it.recordedAt }.distinct())
                assertEquals("Unassigned perspective stays null.", null, stored.last().perspectiveId)

                val restored = stored.toDiscussionProgress()
                assertTrue("Restored turns re-derive ai completion.", restored.isTopicComplete("ai"))
                assertFalse("Restored turns keep mobility incomplete.", restored.isTopicComplete("mobility"))
                assertEquals(setOf("ai"), stored.completedDiscussionTopicIds())
                assertEquals(setOf("ai", "mobility"), stored.discussedDiscussionTopicIds())
                assertEquals(
                    "Restored reply text is verbatim.",
                    "Da würde ich widersprechen, weil Verantwortung verlagert wird.",
                    restored.turnsFor("ai")[2].replyText
                )

                // Per-topic clear removes only that topic.
                dao.clearDiscussionTurns("mobility")
                assertEquals(listOf("ai"), dao.getDiscussionTurnsOnce().map { it.topicId }.distinct())

                dao.clearAllDiscussionTurns()
                assertTrue("All discussion turns clear.", dao.getDiscussionTurnsOnce().isEmpty())
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun `progress mapping preserves turn order and perspective choices`() {
        val progress = DiscussionProgress.EMPTY
            .recordTurn(DiscussionTurn("klima", "staat", "Meiner Ansicht nach braucht es Vorgaben."))
            .recordTurn(DiscussionTurn("klima", null, "Ein Grund dafür ist die Infrastruktur."))
        val entities = progress.toTurnEntities(now = 42L)
        assertEquals(listOf(0, 1), entities.map { it.turnIndex })
        assertEquals(listOf("staat", null), entities.map { it.perspectiveId })
        assertEquals("klima", entities.first().topicId)
        assertEquals("Turn order and text survive the round-trip.", progress, entities.toDiscussionProgress())
    }
}
