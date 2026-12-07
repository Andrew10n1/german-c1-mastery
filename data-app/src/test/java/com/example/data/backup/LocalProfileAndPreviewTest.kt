package com.example.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class LocalProfileAndPreviewTest {

    @Test fun nameIsTrimmedCollapsedAndCapped() {
        assertEquals("Andrew Müller", LocalProfile.normalizeName("  Andrew \n  Müller  "))
        assertEquals(LocalProfile.MAX_NAME_LENGTH, LocalProfile.normalizeName("x".repeat(100)).length)
        assertEquals("", LocalProfile.normalizeName(" \t "))
        assertEquals("ab", LocalProfile.normalizeName("a\u0000b".replace("\u0000", "")))
    }

    @Test fun initialsComeFromFirstAndLastWord() {
        assertEquals("AM", LocalProfile.initialsOf("Andrew Müller"))
        assertEquals("AZ", LocalProfile.initialsOf("andrew van der zee"))
        assertEquals("A", LocalProfile.initialsOf("Andrew"))
        assertEquals("", LocalProfile.initialsOf("   "))
        assertEquals("", LocalProfile.initialsOf("--"))
        assertEquals("ÄÖ", LocalProfile.initialsOf("änne öztürk"))
    }

    @Test fun explicitInitialsWinAndAreLimitedToTwoLettersOrDigits() {
        assertEquals("XY", LocalProfile.normalizeInitials("x y z"))
        assertEquals("", LocalProfile.normalizeInitials("!?"))
        val p = LocalProfile(displayName = "Andrew Müller", avatarInitials = "AX", createdAtMs = 5)
        assertEquals("AX", p.initials)
        assertEquals("AM", p.copy(avatarInitials = "").initials)
    }

    @Test fun profileIsCreatedOnFirstSaveAndKeepsItsDate() {
        val first = LocalProfile.saved(LocalProfile.EMPTY, " Andrew ", "", nowMs = 1_000L)
        assertTrue(first.exists)
        assertEquals("Andrew", first.displayName)
        assertEquals(1_000L, first.createdAtMs)
        val renamed = LocalProfile.saved(first, "Andi", "ab", nowMs = 9_999L)
        assertEquals(1_000L, renamed.createdAtMs)
        assertEquals("Andi", renamed.displayName)
        assertEquals("AB", renamed.avatarInitials)
    }

    @Test fun missingOrZeroCreationDateMeansNoProfile() {
        assertFalse(LocalProfile.fromValues("Andrew", "A", null).exists)
        assertFalse(LocalProfile.fromValues("Andrew", "A", 0L).exists)
        assertEquals("Andrew", LocalProfile.fromValues("Andrew", null, 10L).displayName)
    }

    @Test fun datesAreGermanAndFileNamesAreStable() {
        val utc = TimeZone.getTimeZone("UTC")
        // 2026-12-07 12:00 UTC
        val ms = 1_796_644_800_000L
        assertEquals("7. Dezember 2026", LocalProfile.formatDate(ms, utc))
        assertEquals("sonare-sicherung-2026-12-07.json", LocalProfile.backupFileName(ms, utc))
    }

    private fun payload(words: Int, srs: Int, name: String?): BackupPayload {
        val tables = linkedMapOf<String, TableDump>()
        BackupScope.ROOM_TABLES.forEach { tables[it] = TableDump(listOf("id"), emptyList()) }
        tables["saved_word_senses"] = TableDump(listOf("id"), (1..words).map { listOf<Any?>("w$it") })
        tables["srs_card_state"] = TableDump(listOf("id"), (1..srs).map { listOf<Any?>("c$it") })
        val stores = linkedMapOf<String, Map<String, PrefValue>>()
        BackupScope.DATA_STORES.forEach { stores[it] = emptyMap() }
        if (name != null) {
            stores["german_c1_content"] = mapOf(
                LocalProfile.KEY_NAME to PrefValue.Str(name),
                LocalProfile.KEY_CREATED_AT to PrefValue.Int64(5L)
            )
        }
        val shared = linkedMapOf<String, Map<String, PrefValue>>()
        BackupScope.SHARED_PREFS.forEach { shared[it] = emptyMap() }
        return BackupPayload(tables, stores, shared, mapOf("fsrs" to emptyMap()))
    }

    @Test fun previewShowsBeforeAndAfterPerArea() {
        val header = BackupHeader(1, 5L, "1.2.6", 26, "Altes Handy", false)
        val preview = BackupPreviewBuilder.build(header, current = payload(3, 10, null), incoming = payload(31, 4, "Andrew"))
        val words = preview.lines.first { it.labelDe == "Gespeicherte Wörter" }
        assertEquals(3, words.current)
        assertEquals(31, words.incoming)
        val cards = preview.lines.first { it.labelDe == "Wiederholungskarten" }
        assertEquals(10, cards.current)
        assertEquals(4, cards.incoming)
        assertEquals("Andrew", preview.incomingProfileName)
        assertEquals("", preview.currentProfileName)
        assertTrue(preview.otherAreasDe.contains("Fehler-Journal"))
        assertEquals("Altes Handy", preview.header.deviceLabel)
    }

    @Test fun schemaCheckAcceptsCompatibleAndRefusesMissingRequiredColumns() {
        val live = listOf(LiveColumn("id", true, false), LiveColumn("word", true, false), LiveColumn("extra", false, false), LiveColumn("flag", true, true))
        val full = TableDump(listOf("id", "word", "gone"), emptyList())
        assertNull(BackupSchemaCheck.problem("t", full, live))
        assertEquals(listOf(0, 1), BackupSchemaCheck.usableColumnIndexes(full, live))
        val lacking = TableDump(listOf("id"), emptyList())
        assertTrue(BackupSchemaCheck.problem("t", lacking, live)!!.contains("word"))
        assertTrue(BackupSchemaCheck.problem("t", full, emptyList())!!.contains("existiert nicht"))
    }
}
