package com.example

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.local.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDatabaseInstrumentedTest {
    @Test
    fun dailyActivitySurvivesClosingAndReopeningDiskDatabase() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "agent3-persistence-regression"
        val epochDay = System.currentTimeMillis() / 86_400_000L
        val timestamp = System.currentTimeMillis()
        context.deleteDatabase(name)
        try {
            val first = Room.databaseBuilder(context, AppDatabase::class.java, name)
                .addMigrations(*AppDatabase.migrations.toTypedArray())
                .build()
            try {
                first.diagnosticDao().recordDailyActivity(epochDay, timestamp)
            } finally {
                first.close()
            }

            val reopened = Room.databaseBuilder(context, AppDatabase::class.java, name)
                .addMigrations(*AppDatabase.migrations.toTypedArray())
                .build()
            try {
                val persisted = reopened.diagnosticDao().getDailyActivity(epochDay)
                assertNotNull("Daily activity must survive a database reopen.", persisted)
                assertEquals(1, persisted?.activityCount)
                assertEquals(timestamp, persisted?.lastActivityAt)
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun roomDatabasePersistsDailyActivityThroughDao() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(BuildConfig.APPLICATION_ID, context.packageName)
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val epochDay = System.currentTimeMillis() / 86_400_000L
            val timestamp = System.currentTimeMillis()
            val dao = database.diagnosticDao()
            dao.recordDailyActivity(epochDay, timestamp)

            val persisted = dao.getDailyActivity(epochDay)
            assertNotNull(persisted)
            assertEquals(1, persisted?.activityCount)
            assertEquals(timestamp, persisted?.lastActivityAt)
        } finally {
            database.close()
        }
    }
}
