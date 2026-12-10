package com.example

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AuthenticLessonMigrationTest {
    @Test fun migrationAddsLessonTablesWithoutReplacingLearnerData() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(17) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE learner_sentinel (id TEXT PRIMARY KEY, score INTEGER NOT NULL)")
                        db.execSQL("INSERT INTO learner_sentinel VALUES ('keep', 61)")
                        AppDatabase.migrations.single { it.startVersion == 16 && it.endVersion == 17 }.migrate(db)
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                }).build()
        )
        try {
            val db = helper.writableDatabase
            db.query("SELECT score FROM learner_sentinel WHERE id = 'keep'").use {
                assertTrue(it.moveToFirst()); assertEquals(61, it.getInt(0))
            }
            listOf("authentic_lessons", "authentic_lesson_stages").forEach { name ->
                db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?", arrayOf(name)).use {
                    assertTrue("Missing $name", it.moveToFirst())
                }
            }
            db.query("PRAGMA index_list(authentic_lessons)").use { c ->
                var uniqueDay = false
                while (c.moveToNext()) if (c.getString(c.getColumnIndexOrThrow("name")) == "index_authentic_lessons_epochDay") {
                    uniqueDay = c.getInt(c.getColumnIndexOrThrow("unique")) == 1
                }
                assertTrue(uniqueDay)
            }
        } finally { helper.close() }
    }
}
