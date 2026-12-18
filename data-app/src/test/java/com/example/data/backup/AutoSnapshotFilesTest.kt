package com.example.data.backup

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AutoSnapshotFilesTest {
    @get:Rule val storage = TemporaryFolder()

    @Test fun successfulPublishReplacesOnlyTheSnapshotAndCleansTheTempFile() {
        val files = AutoSnapshotFiles()
        val target = storage.newFile("snapshot.json").apply { writeText("old") }
        assertTrue(files.publish(target, files.beginWrite(), "synthetic".toByteArray()) { true })
        assertEquals("synthetic", target.readText())
        assertFalse(storage.root.resolve("snapshot.json.tmp").exists())
    }

    @Test fun wipeDeletesExistingAndStrandedTempAndRejectsAnAlreadyCollectingWriter() {
        val files = AutoSnapshotFiles()
        val target = storage.newFile("snapshot.json").apply { writeText("old") }
        val temp = storage.newFile("snapshot.json.tmp").apply { writeText("stranded") }
        val collecting = files.beginWrite()
        files.delete(target)
        assertFalse(files.publish(target, collecting, "stale".toByteArray()) { true })
        assertFalse(target.exists())
        assertFalse(temp.exists())
        files.delete(target)  // Already absent is a successful wipe, not a failure.
    }

    @Test fun failedRemovalNeverReportsSuccessAndStillInvalidatesAnOldWriter() {
        val files = AutoSnapshotFiles()
        val target = storage.newFolder("snapshot.json")
        val protectedChild = target.resolve("could-not-remove").apply { writeText("synthetic") }
        val temp = storage.newFile("snapshot.json.tmp")
        val before = files.beginWrite()
        try {
            files.delete(target)
            fail("An undeleted local snapshot path must not be reported as a successful wipe")
        } catch (_: IOException) {
            assertTrue(protectedChild.isFile)
            assertFalse(temp.exists())
        }
        assertFalse(files.publish(target, before, "stale".toByteArray()) { true })
        assertFalse(temp.exists())
    }

    @Test fun failedRenameDoesNotUnlinkTheExistingDestinationOrLeaveStagedData() {
        val files = AutoSnapshotFiles()
        val target = storage.newFolder("snapshot.json")
        val protectedChild = target.resolve("existing").apply { writeText("synthetic") }
        assertFalse(files.publish(target, files.beginWrite(), "new".toByteArray()) { true })
        assertEquals("synthetic", protectedChild.readText())
        assertFalse(storage.root.resolve("snapshot.json.tmp").exists())
    }

    @Test fun aRestoredOfferCannotBeReplacedBeforeTheWelcomeIsComplete() {
        val files = AutoSnapshotFiles()
        val target = storage.newFile("snapshot.json").apply { writeText("restorable") }
        assertFalse(files.publish(target, files.beginWrite(), "fresh".toByteArray()) { false })
        assertEquals("restorable", target.readText())
        assertFalse(storage.root.resolve("snapshot.json.tmp").exists())
    }
}
