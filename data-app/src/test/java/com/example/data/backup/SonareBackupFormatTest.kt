package com.example.data.backup

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.security.SecureRandom

/** Pure-JVM tests of the backup envelope: round trip, encryption, tampering, versions, partial files. */
class SonareBackupFormatTest {

    private val roomVersion = 26
    private val meta = BackupMeta(createdAtMs = 1_796_600_000_000L, appVersion = "1.2.6", roomVersion = roomVersion, deviceLabel = "Testgerät")

    // Low iteration count keeps the suite fast; the real default is exercised once below.
    private val fast = 1_000

    private fun samplePayload(): BackupPayload {
        val tables = linkedMapOf<String, TableDump>()
        BackupScope.ROOM_TABLES.forEach { tables[it] = TableDump(listOf("id", "v"), emptyList()) }
        tables["saved_word_senses"] = TableDump(
            listOf("id", "word", "score", "ratio", "blob", "note"),
            listOf(
                listOf("w1", "Hausaufgabe, größer – “Ä”", 7L, 0.1 + 0.2, byteArrayOf(0, 1, 2, -1), null),
                listOf("w2", "", Long.MAX_VALUE, 1.0, byteArrayOf(), "x")
            )
        )
        val prefs = linkedMapOf<String, Map<String, PrefValue>>()
        BackupScope.DATA_STORES.forEach { prefs[it] = emptyMap() }
        prefs["german_c1_content"] = mapOf(
            "flag" to PrefValue.Bool(true),
            "n" to PrefValue.Int32(-5),
            "big" to PrefValue.Int64(1_796_600_000_000L),
            "f" to PrefValue.Flt(0.9f),
            "d" to PrefValue.Dbl(0.1),
            "s" to PrefValue.Str("Zeile 1\nZeile 2 \"zitiert\" ü"),
            "set" to PrefValue.StrSet(setOf("Technologie", "Kultur")),
            LocalProfile.KEY_NAME to PrefValue.Str("Andrew"),
            LocalProfile.KEY_CREATED_AT to PrefValue.Int64(1_796_000_000_000L)
        )
        val shared = linkedMapOf<String, Map<String, PrefValue>>()
        BackupScope.SHARED_PREFS.forEach { shared[it] = emptyMap() }
        shared["flashcards_v1"] = mapOf("card-1" to PrefValue.Str("3,20000"))
        // Schema 3 optional learner prefs (wave 4, 12 Dec 2026).
        shared["sonare_level_calibration"] = mapOf("stats" to PrefValue.Str("{\"n\":12}"))
        shared["sonare_reading_state"] = mapOf("read" to PrefValue.StrSet(setOf("text-1", "text-2")))
        val files = linkedMapOf<String, Map<String, ByteArray>>()
        BackupScope.ALL_FILE_DIRS.forEach { files[it] = emptyMap() }
        files["progress"] = mapOf("listening_seconds.tsv" to "20261209\t600\n".toByteArray())
        files["my-sources"] = mapOf("abc123.src" to "Titel\nText".toByteArray())
        files["fsrs"] = mapOf("fsrs_review_log.tsv" to "a\t1\t3\n".toByteArray())
        files["sentence_cards"] = mapOf("card1.json" to "{\"sentence\":\"Das ist gut.\"}".toByteArray())
        return BackupPayload(tables, prefs, shared, files)
    }

    private fun assertSame(a: BackupPayload, b: BackupPayload) {
        assertEquals(a.roomTables.keys, b.roomTables.keys)
        a.roomTables.forEach { (name, dump) ->
            val other = b.roomTables.getValue(name)
            assertEquals(dump.columns, other.columns)
            fun norm(rows: List<List<Any?>>) = rows.map { r -> r.map { c -> if (c is ByteArray) c.toList() else c } }
            assertEquals("rows of $name", norm(dump.rows), norm(other.rows))
        }
        assertEquals(a.dataStores, b.dataStores)
        assertEquals(a.sharedPrefs, b.sharedPrefs)
        assertEquals(a.files.keys, b.files.keys)
        a.files.forEach { (dir, entries) ->
            assertEquals(entries.keys, b.files.getValue(dir).keys)
            entries.forEach { (n, bytes) -> assertArrayEquals(bytes, b.files.getValue(dir).getValue(n)) }
        }
    }

    private fun open(bytes: ByteArray, pass: String? = null, room: Int = roomVersion) = SonareBackupFormat.open(bytes, pass, room)

    private fun failCode(o: BackupOutcome<*>): BackupErrorCode {
        assertTrue("expected a failure but got $o", o is BackupOutcome.Fail)
        return (o as BackupOutcome.Fail).error.code
    }

    private fun opened(o: BackupOutcome<OpenedBackup>): OpenedBackup {
        if (o is BackupOutcome.Fail) fail("open failed: ${o.error.code} ${o.error.messageDe}")
        return (o as BackupOutcome.Ok).value
    }

    private fun text(bytes: ByteArray) = String(bytes, Charsets.UTF_8)

    // ---- round trips ------------------------------------------------------------------------

    @Test fun schemaOneStylePayloadWithoutOptionalDirsIsStillComplete() {
        val full = samplePayload()
        val old = BackupPayload(full.roomTables, full.dataStores, full.sharedPrefs, full.files.filterKeys { it in BackupScope.FILE_DIRS })
        val back = BackupPayload.fromJson(old.toJson())
        back.validateComplete(roomVersion, roomVersion)
        assertEquals(BackupScope.FILE_DIRS.toSet(), back.files.keys)
    }

    @Test fun missingRequiredDirStillRejected() {
        val full = samplePayload()
        val bad = BackupPayload(full.roomTables, full.dataStores, full.sharedPrefs, full.files.filterKeys { it != "fsrs" })
        try { BackupPayload.fromJson(bad.toJson()).validateComplete(roomVersion, roomVersion); fail("expected rejection") }
        catch (e: IllegalArgumentException) { assertTrue(e.message!!.contains("Dateien fehlen")) }
    }

    @Test fun roundTripCarriesProgressAndMeineQuellen() {
        val back = BackupPayload.fromJson(samplePayload().toJson())
        assertEquals("Titel\nText", String(back.files.getValue("my-sources").getValue("abc123.src")))
        assertEquals(setOf("listening_seconds.tsv"), back.files.getValue("progress").keys)
    }

    @Test fun plainRoundTripKeepsEveryValue() {
        val original = samplePayload()
        val file = SonareBackupFormat.seal(original, meta, passphrase = null)
        val back = opened(open(file))
        assertSame(original, back.payload)
        assertFalse(back.header.encrypted)
        assertEquals(BackupScope.SCHEMA_VERSION, back.header.schemaVersion)
        assertEquals(meta.createdAtMs, back.header.createdAtMs)
        assertEquals("1.2.6", back.header.appVersion)
        assertEquals("Testgerät", back.header.deviceLabel)
        assertEquals(roomVersion, back.header.roomVersion)
    }

    @Test fun fileIsValidJsonTextWithReadableHeader() {
        val s = text(SonareBackupFormat.seal(samplePayload(), meta, null))
        assertTrue(s.contains("\"format\": \"sonare-backup\""))
        assertTrue(s.contains("\"schemaVersion\": ${BackupScope.SCHEMA_VERSION}"))
        assertFalse("learner text must not appear in clear", s.contains("Hausaufgabe"))
    }

    @Test fun encryptedRoundTripWithUmlautPassphrase() {
        val original = samplePayload()
        val file = SonareBackupFormat.seal(original, meta, "Käse-Straße 123", iterations = fast)
        val back = opened(open(file, "Käse-Straße 123"))
        assertSame(original, back.payload)
        assertTrue(back.header.encrypted)
        assertFalse("ciphertext must not leak content", text(file).contains("Andrew"))
    }

    @Test fun passphraseIsNormalisedSoComposedAndDecomposedUmlautsMatch() {
        val composed = "Käse" // a-umlaut as one code point
        val decomposed = "Käse" // a + combining diaeresis
        val file = SonareBackupFormat.seal(samplePayload(), meta, composed, iterations = fast)
        assertNotNull(opened(open(file, decomposed)))
    }

    @Test fun twoSealsOfTheSameDataDiffer() {
        val a = SonareBackupFormat.seal(samplePayload(), meta, "pass", iterations = fast)
        val b = SonareBackupFormat.seal(samplePayload(), meta, "pass", iterations = fast)
        assertFalse(text(a) == text(b)) // fresh salt and IV
    }

    @Test fun defaultIterationCountRoundTrips() {
        val file = SonareBackupFormat.seal(samplePayload(), meta, "Passphrase")
        assertTrue(text(file).contains("\"iterations\": ${BackupCrypto.ITERATIONS_DEFAULT}"))
        assertNotNull(opened(open(file, "Passphrase")))
    }

    // ---- passphrase -------------------------------------------------------------------------

    @Test fun wrongPassphraseIsRefusedWithAClearMessage() {
        val file = SonareBackupFormat.seal(samplePayload(), meta, "richtig", iterations = fast)
        val result = open(file, "falsch")
        assertEquals(BackupErrorCode.WRONG_PASSPHRASE, failCode(result))
        assertTrue((result as BackupOutcome.Fail).error.messageDe.contains("Passphrase"))
    }

    @Test fun encryptedFileWithoutPassphraseAsksForOne() {
        val file = SonareBackupFormat.seal(samplePayload(), meta, "richtig", iterations = fast)
        assertEquals(BackupErrorCode.PASSPHRASE_REQUIRED, failCode(open(file, null)))
        assertEquals(BackupErrorCode.PASSPHRASE_REQUIRED, failCode(open(file, "")))
    }

    @Test fun inspectReadsHeaderWithoutPassphrase() {
        val file = SonareBackupFormat.seal(samplePayload(), meta, "richtig", iterations = fast)
        val header = (SonareBackupFormat.inspect(file) as BackupOutcome.Ok).value
        assertTrue(header.encrypted)
        assertEquals(meta.createdAtMs, header.createdAtMs)
    }

    // ---- tampering --------------------------------------------------------------------------

    private fun flipPayloadChar(file: ByteArray): ByteArray {
        val s = text(file)
        val marker = "\"payload\": \""
        val at = s.indexOf(marker) + marker.length + 20
        val c = s[at]
        val replacement = if (c == 'A') 'B' else 'A'
        return (s.substring(0, at) + replacement + s.substring(at + 1)).toByteArray(Charsets.UTF_8)
    }

    @Test fun tamperedPlainFileFailsTheChecksum() {
        val file = SonareBackupFormat.seal(samplePayload(), meta, null)
        assertEquals(BackupErrorCode.CORRUPT, failCode(open(flipPayloadChar(file))))
    }

    @Test fun tamperedEncryptedFileFailsTheChecksumBeforeAskingForAnything() {
        val file = SonareBackupFormat.seal(samplePayload(), meta, "pw", iterations = fast)
        assertEquals(BackupErrorCode.CORRUPT, failCode(open(flipPayloadChar(file), "pw")))
    }

    @Test fun editedHeaderOfAnEncryptedFileIsDetectedByTheTag() {
        val file = SonareBackupFormat.seal(samplePayload(), meta, "pw", iterations = fast)
        val edited = text(file).replace("\"createdAt\": ${meta.createdAtMs}", "\"createdAt\": 1")
        assertTrue(edited != text(file))
        assertEquals(BackupErrorCode.WRONG_PASSPHRASE, failCode(open(edited.toByteArray(), "pw")))
    }

    @Test fun payloadThatIsNotValidBase64IsCorrupt() {
        val file = SonareBackupFormat.seal(samplePayload(), meta, null)
        val s = text(file)
        val marker = "\"payload\": \""
        val at = s.indexOf(marker) + marker.length
        val broken = s.substring(0, at) + "!!" + s.substring(at + 2)
        assertEquals(BackupErrorCode.CORRUPT, failCode(open(broken.toByteArray())))
    }

    // ---- versions ---------------------------------------------------------------------------

    @Test fun newerSchemaIsRefused() {
        val file = SonareBackupFormat.seal(samplePayload(), meta, null)
        val current = BackupScope.SCHEMA_VERSION
        val newer = text(file).replace("\"schemaVersion\": $current", "\"schemaVersion\": ${current + 1}")
        val result = open(newer.toByteArray())
        assertEquals(BackupErrorCode.NEWER_SCHEMA, failCode(result))
        assertTrue((result as BackupOutcome.Fail).error.messageDe.contains("neueren Version"))
    }

    @Test fun backupFromANewerDatabaseIsRefused() {
        val file = SonareBackupFormat.seal(samplePayload(), meta.copy(roomVersion = 27), null)
        assertEquals(BackupErrorCode.NEWER_SCHEMA, failCode(open(file, room = 26)))
        assertEquals(BackupErrorCode.NEWER_SCHEMA, failCode(SonareBackupFormat.inspect(file, 26)))
    }

    @Test fun olderDatabaseVersionIsAcceptedAndMayLackNewerTables() {
        val full = samplePayload()
        val older = BackupPayload(full.roomTables - "story_arc_progress", full.dataStores, full.sharedPrefs, full.files)
        val file = SonareBackupFormat.seal(older, meta.copy(roomVersion = 20), null)
        assertNotNull(opened(open(file, room = 26)))
    }

    // ---- not a backup / partial -------------------------------------------------------------

    @Test fun strangersAreNotBackups() {
        assertEquals(BackupErrorCode.NOT_A_BACKUP, failCode(open("hallo welt".toByteArray())))
        assertEquals(BackupErrorCode.NOT_A_BACKUP, failCode(open(ByteArray(0))))
        assertEquals(BackupErrorCode.NOT_A_BACKUP, failCode(open("{\"format\":\"other\"}".toByteArray())))
        assertEquals(BackupErrorCode.NOT_A_BACKUP, failCode(open("[1,2,3]".toByteArray())))
    }

    @Test fun truncatedFileIsReportedAsIncomplete() {
        val file = SonareBackupFormat.seal(samplePayload(), meta, null)
        val cut = file.copyOf(file.size / 2)
        val result = open(cut)
        assertEquals(BackupErrorCode.INCOMPLETE, failCode(result))
        assertTrue((result as BackupOutcome.Fail).error.messageDe.contains("unvollständig"))
    }

    @Test fun headerOnlyFileIsIncomplete() {
        val s = "{\"format\":\"sonare-backup\",\"schemaVersion\":1,\"roomVersion\":26,\"createdAt\":5}"
        assertEquals(BackupErrorCode.INCOMPLETE, failCode(open(s.toByteArray())))
    }

    @Test fun payloadMissingATableIsRefusedBecauseImportReplaces() {
        val full = samplePayload()
        val partial = BackupPayload(full.roomTables - "srs_card_state", full.dataStores, full.sharedPrefs, full.files)
        val file = SonareBackupFormat.seal(partial, meta, null)
        assertEquals(BackupErrorCode.INVALID_CONTENT, failCode(open(file)))
    }

    @Test fun payloadMissingASettingsStoreIsRefused() {
        val full = samplePayload()
        val partial = BackupPayload(full.roomTables, full.dataStores - "german_c1_reader", full.sharedPrefs, full.files)
        assertEquals(BackupErrorCode.INVALID_CONTENT, failCode(open(SonareBackupFormat.seal(partial, meta, null))))
        val noFiles = BackupPayload(full.roomTables, full.dataStores, full.sharedPrefs, emptyMap())
        assertEquals(BackupErrorCode.INVALID_CONTENT, failCode(open(SonareBackupFormat.seal(noFiles, meta, null))))
    }

    @Test fun hostilePayloadsAreRefused() {
        val full = samplePayload()
        val badTable = BackupPayload(
            full.roomTables + ("users; DROP TABLE x" to TableDump(listOf("id"), emptyList())),
            full.dataStores, full.sharedPrefs, full.files
        )
        assertEquals(BackupErrorCode.INVALID_CONTENT, failCode(open(SonareBackupFormat.seal(badTable, meta, null))))

        val badColumn = BackupPayload(
            full.roomTables + ("saved_word_senses" to TableDump(listOf("id\"); DROP TABLE a;--"), emptyList())),
            full.dataStores, full.sharedPrefs, full.files
        )
        assertEquals(BackupErrorCode.INVALID_CONTENT, failCode(open(SonareBackupFormat.seal(badColumn, meta, null))))

        val ragged = BackupPayload(
            full.roomTables + ("saved_word_senses" to TableDump(listOf("id", "word"), listOf(listOf("a")))),
            full.dataStores, full.sharedPrefs, full.files
        )
        assertEquals(BackupErrorCode.INVALID_CONTENT, failCode(open(SonareBackupFormat.seal(ragged, meta, null))))

        val traversal = BackupPayload(full.roomTables, full.dataStores, full.sharedPrefs, mapOf("fsrs" to mapOf("../evil" to byteArrayOf(1))))
        assertEquals(BackupErrorCode.INVALID_CONTENT, failCode(open(SonareBackupFormat.seal(traversal, meta, null))))

        val foreignDir = BackupPayload(full.roomTables, full.dataStores, full.sharedPrefs, full.files + ("databases" to emptyMap()))
        assertEquals(BackupErrorCode.INVALID_CONTENT, failCode(open(SonareBackupFormat.seal(foreignDir, meta, null))))

        val foreignStore = BackupPayload(full.roomTables, full.dataStores + ("gemini_credentials" to emptyMap()), full.sharedPrefs, full.files)
        assertEquals(BackupErrorCode.INVALID_CONTENT, failCode(open(SonareBackupFormat.seal(foreignStore, meta, null))))
    }

    @Test fun unsafeFileNamesAreRefusedOnOpen() {
        val full = samplePayload()
        for (bad in listOf("a/b", "/etc/passwd", "..", ".hidden", "a\\b", "x..y", "")) {
            val p = BackupPayload(full.roomTables, full.dataStores, full.sharedPrefs, mapOf("fsrs" to mapOf(bad to byteArrayOf(1))))
            assertEquals("name '$bad'", BackupErrorCode.INVALID_CONTENT, failCode(open(SonareBackupFormat.seal(p, meta, null))))
        }
    }

    @Test fun oversizedFileIsRefusedBeforeParsing() {
        // One byte over the file cap; the reader must refuse on size alone.
        val big = ByteArray(BackupScope.MAX_BACKUP_FILE_BYTES + 1)
        assertEquals(BackupErrorCode.TOO_LARGE, failCode(open(big)))
    }

    @Test fun geminiCredentialsAreNotInTheBackupScope() {
        val all = BackupScope.SHARED_PREFS + BackupScope.DATA_STORES + BackupScope.FILE_DIRS
        assertFalse(all.any { it.contains("gemini", ignoreCase = true) || it.contains("credential", ignoreCase = true) })
        assertFalse(BackupScope.FILE_DIRS.any { it.contains("recording", ignoreCase = true) })
        assertTrue(BackupScope.isSensitiveKey("gemini_api_key"))
    }

    @Test fun readerKeysWithSecretLookingUrlsAreNotDropped() {
        val url = "https://example.org/artikel/passwort-token-secret"
        assertFalse(BackupScope.isSensitiveKey("notes_$url"))
        assertFalse(BackupScope.isSensitiveKey("bm_$url"))
        assertFalse(BackupScope.isSensitiveKey("scrollpos_$url"))
        assertTrue(BackupScope.isSensitiveKey("gemini_api_key"))
        assertTrue(BackupScope.isSensitiveKey("my_token"))
        assertTrue(BackupScope.isSensitiveKey("xnotes_secret"))
    }

    @Test fun ownTextFeedbackIsListedAsWipedDeviceLocal() {
        assertTrue(BackupScope.DEVICE_LOCAL_NOT_BACKED_UP.contains("filesDir/own_text_feedback"))
    }

    @Test fun secretLookingKeysNeverComeBackOut() {
        val full = samplePayload()
        val withSecret = BackupPayload(
            full.roomTables,
            full.dataStores + ("german_c1_content" to (full.dataStores.getValue("german_c1_content") + mapOf(
                "gemini_api_key" to PrefValue.Str("AIzaSy-geheim"),
                "oauth_Token" to PrefValue.Str("t")
            ))),
            full.sharedPrefs, full.files
        )
        val back = opened(open(SonareBackupFormat.seal(withSecret, meta, null)))
        val content = back.payload.dataStores.getValue("german_c1_content")
        assertNull(content["gemini_api_key"])
        assertNull(content["oauth_Token"])
        assertNotNull(content["flag"])
    }

    // ---- primitives -------------------------------------------------------------------------

    @Test fun pbkdf2MatchesRfcVectors() {
        fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it.toInt() and 0xff) }
        val pw = "password".toByteArray()
        val salt = "salt".toByteArray()
        assertEquals("120fb6cffcf8b32c43e7225256c4f837a86548c92ccc35480805987cb70be17b", hex(BackupCrypto.pbkdf2HmacSha256(pw, salt, 1, 32)))
        assertEquals("ae4d0c95af6b46d32d0adff928f06dd02a303f8ef3c251dfd6e2d85a95474c43", hex(BackupCrypto.pbkdf2HmacSha256(pw, salt, 2, 32)))
        assertEquals("c5e478d59288c841aa530db6845c4c8d962893a001ce4e11a4963873aa98134a", hex(BackupCrypto.pbkdf2HmacSha256(pw, salt, 4096, 32)))
    }

    @Test fun pbkdf2AgreesWithTheJdkForMultiBlockKeys() {
        val factory = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = javax.crypto.spec.PBEKeySpec("hunter2".toCharArray(), ByteArray(16) { it.toByte() }, 777, 64 * 8)
        val jdk = factory.generateSecret(spec).encoded
        val ours = BackupCrypto.pbkdf2HmacSha256("hunter2".toByteArray(), ByteArray(16) { it.toByte() }, 777, 64)
        assertArrayEquals(jdk, ours)
    }

    @Test fun base64MatchesTheJdkAndRejectsGarbage() {
        val rnd = SecureRandom()
        for (n in 0..40) {
            val data = ByteArray(n).also { rnd.nextBytes(it) }
            val ours = BackupBase64.encode(data)
            assertEquals(java.util.Base64.getEncoder().encodeToString(data), ours)
            assertArrayEquals(data, BackupBase64.decode(ours))
        }
        for (bad in listOf("abc", "ab=c", "====", "ab!d", "a===")) {
            try {
                BackupBase64.decode(bad)
                fail("accepted $bad")
            } catch (_: IllegalArgumentException) {
            }
        }
    }

    // ---- schema 3 (wave 4, 12 Dec 2026) ----------------------------------------------------

    @Test fun optionalLearnerPrefsAndSentenceCardsAreInScope() {
        assertTrue(BackupScope.ALL_SHARED_PREFS.containsAll(listOf("sonare_level_calibration", "sonare_exercise_kind_stats", "sonare_reading_state")))
        assertTrue("sentence_cards" in BackupScope.ALL_FILE_DIRS)
        assertTrue(BackupScope.includesFile("sentence_cards", "abc.json"))
        assertFalse("clips stay on the device", BackupScope.includesFile("sentence_cards", "abc.m4a"))
        assertTrue(BackupScope.includesFile("fsrs", "fsrs_review_log.tsv"))
    }

    @Test fun snapshotWithoutOptionalPrefsIsStillComplete() {
        val full = samplePayload()
        val older = BackupPayload(full.roomTables, full.dataStores, full.sharedPrefs.filterKeys { it in BackupScope.SHARED_PREFS }, full.files)
        older.validateComplete(roomVersion, roomVersion)
    }
}
