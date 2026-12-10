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
class SavedVocabularyMigrationTest {
    @Test fun v18AddsSenseTableWithoutReplacingExistingData() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(18) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE sentinel (id TEXT NOT NULL PRIMARY KEY)")
                        db.execSQL("INSERT INTO sentinel VALUES ('preserved')")
                        AppDatabase.migrations.single { it.startVersion == 17 && it.endVersion == 18 }.migrate(db)
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                }).build()
        )
        try {
            helper.writableDatabase.query("SELECT id FROM sentinel").use {
                assertTrue(it.moveToFirst()); assertEquals("preserved", it.getString(0))
            }
            helper.writableDatabase.query("PRAGMA table_info(saved_word_senses)").use {
                val columns = mutableSetOf<String>()
                while (it.moveToNext()) columns += it.getString(it.getColumnIndexOrThrow("name"))
                assertTrue(columns.containsAll(setOf("lemma", "translation", "contextSentence", "sourceUrl", "provenance")))
            }
        } finally { helper.close() }
    }
}
