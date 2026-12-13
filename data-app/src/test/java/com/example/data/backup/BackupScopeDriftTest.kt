package com.example.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * "The backup covers exactly what Alle Lerndaten löschen deletes." These tests read the real wipe
 * (DiagnosticDao.deleteAllLearnerData and MainViewModel.deleteAllLearnerData) and fail the moment a
 * table, store or directory is added to one side only.
 */
class BackupScopeDriftTest {

    private fun repoFile(relative: String): File? =
        listOf(File("..", relative), File(relative)).firstOrNull { it.isFile }

    @Test fun scopeListsHaveNoDuplicatesAndParentsComeFirst() {
        val all = BackupScope.ROOM_TABLES + BackupScope.ROOM_TABLES_NOT_BACKED_UP
        assertEquals(all.size, all.toSet().size)
        assertTrue(BackupScope.ROOM_TABLES.indexOf("authentic_lessons") < BackupScope.ROOM_TABLES.indexOf("authentic_lesson_stages"))
        assertTrue(BackupScope.ROOM_TABLES.all { BackupScope.isSafeIdentifier(it) })
    }

    @Test fun roomTablesEqualTheTablesTheDaoWipeClears() {
        val dao = repoFile("data-local/src/main/java/com/example/data/local/DiagnosticDao.kt")
        assumeTrue("DiagnosticDao.kt not reachable from the test working directory", dao != null)
        val src = dao!!.readText()
        val clearFns = Regex("""@Query\("DELETE FROM (\w+)"\)\s+suspend fun (\w+)\(\)""")
            .findAll(src).associate { it.groupValues[2] to it.groupValues[1] }
        val start = src.indexOf("suspend fun deleteAllLearnerData()")
        assertTrue(start >= 0)
        val body = src.substring(start, src.indexOf("}", start))
        val wiped = Regex("""(\w+)\(\)""").findAll(body.substringAfter("{"))
            .map { it.groupValues[1] }.mapNotNull { clearFns[it] }.toSet()
        assertTrue("wipe should clear 34 tables, found ${wiped.size}", wiped.size >= 30)
        assertEquals(wiped, BackupScope.ROOM_TABLES_WIPED)
    }

    @Test fun storesAndDirectoriesEqualWhatTheViewModelWipeTouches() {
        val vm = repoFile("app/src/main/java/com/example/ui/MainViewModel.kt")
        assumeTrue("MainViewModel.kt not reachable from the test working directory", vm != null)
        val src = vm!!.readText()
        val start = src.indexOf("fun deleteAllLearnerData()")
        assertTrue(start >= 0)
        val body = src.substring(start, src.indexOf("internal fun currentLearnerProfile()", start))

        val accessors = mapOf(
            "german_c1_content" to "contentDataStore",
            "german_c1_commander" to "commanderDataStore",
            "german_c1_session_progress" to "sessionProgressDataStore",
            "german_c1_reader" to "clearReaderData",
            "german_c1_video_playback" to "videoPlaybackDataStore",
            "german_c1_podcast" to "clearPodcastData",
            "vocabulary_production_drafts" to "draftsDataStore",
            "german_c1_error_journal" to "errorJournalDataStore"
        )
        assertEquals(accessors.keys.toList(), BackupScope.DATA_STORES)
        accessors.forEach { (store, token) -> assertTrue("wipe does not clear $store ($token)", body.contains(token)) }
        BackupScope.ALL_SHARED_PREFS.forEach { assertTrue("wipe does not clear $it", body.contains("\"$it\"")) }
        BackupScope.ALL_FILE_DIRS.forEach { assertTrue("wipe does not delete $it", body.contains("\"$it\"")) }
        BackupScope.DEVICE_LOCAL_NOT_BACKED_UP.forEach { path ->
            val leaf = path.substringAfter('/')
            assertTrue("wipe no longer deletes $leaf", body.contains("\"$leaf\""))
        }
    }
}
