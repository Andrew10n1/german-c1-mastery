package com.example.export

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.example.data.local.AppDatabase
import com.example.data.local.SavedWordSenseEntity
import com.example.domain.engine.AuthenticLessonStore
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.zip.ZipFile

/**
 * Anki .apkg import (10 Dec 2026, item 10, direction corrected by the owner: Sonare imports decks,
 * the existing TSV export stays as it is). Reads a real Anki package - a zip holding the collection
 * as a SQLite database - and turns its notes into saved words, so a learner's existing Anki
 * vocabulary lands in the Wortschatz review queue. Verified against real exports of the official
 * 26.11 backend (10 Dec 2026): a DEFAULT current export stores the collection as zstd-compressed
 * collection.anki21b and its collection.anki2 compat copy is only an upgrade placeholder, not real
 * notes; Sonare has no zstd decoder, so such a package is refused with an honest message telling
 * the learner to re-export with "Ältere Anki-Versionen unterstützen" (legacy checkbox). Exports
 * made that way (and all older ones) are fully read: collection.anki21 (field names from the plain
 * fields table) or collection.anki2 (field names from the col.models JSON).
 *
 * Field mapping follows the note's own model: "Vorderseite"/"Front" (or the first field) is the
 * word, "Rückseite"/"Back" (or the second field) the translation; "Beispiel"/"Example" and
 * "Quelle"/"Source" ride along when a model carries them. Anki fields are HTML; tags are stripped
 * and entities unescaped. Imported words get provenance "anki-import" so they stay honestly
 * labelled, and no review schedule is imported: new words enter FSRS fresh.
 *
 * Dedup matches PersonalVocabularyRepository.save exactly (word|lemma|meaningDe|targetLanguage,
 * lowercased German), so re-importing the same deck or importing words already saved skips them
 * and the UI can report the numbers truthfully.
 */
object AnkiApkgImport {
    data class ImportedNote(val front: String, val back: String, val example: String, val sourceCredit: String, val tags: List<String>)

    /** [imported] new words, [duplicates] already saved under the same sense key, [skipped] notes without a front or a back. */
    data class Result(val imported: Int, val duplicates: Int, val skipped: Int)

    private const val FIELD_SEPARATOR = '\u001F'

    private val FRONT_NAMES = listOf("vorderseite", "front", "vorne")
    private val BACK_NAMES = listOf("rückseite", "back", "rueckseite", "hinten")
    private val EXAMPLE_NAMES = listOf("beispiel", "example")
    private val SOURCE_NAMES = listOf("quelle", "source")

    /** Registers Sonare knows; an Anki tag matching one becomes the word's register, otherwise empty. */
    private val KNOWN_REGISTERS = listOf("gehoben", "umgangssprachlich", "neutral", "formell", "salopp")

    /** Packages above this size are refused before unzipping (a vocabulary deck is a few MB at most). */
    private const val MAX_PACKAGE_BYTES = 64L * 1024 * 1024

    /**
     * Reads [uri] (SAF document) and inserts new words. [targetLanguage] is the language of the
     * card backs, chosen by the learner in the import UI - a deck carries no language metadata, so
     * Sonare never guesses it. Throws on unreadable, oversized or non-Anki files.
     */
    suspend fun importIntoVocabulary(context: Context, uri: Uri, targetLanguage: String): Result {
        val tmp = File.createTempFile("anki-import", ".apkg", context.cacheDir)
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                tmp.outputStream().use { input.copyTo(it) }
            } ?: error("Datei nicht lesbar")
            require(tmp.length() <= MAX_PACKAGE_BYTES) { "Das Paket ist zu groß (über 64 MB)." }
            return importApkgFile(context, tmp, targetLanguage)
        } finally {
            tmp.delete()
        }
    }

    /** Imports an .apkg [file] directly; split from the SAF entry so tests can feed fixture files. */
    internal suspend fun importApkgFile(context: Context, file: File, targetLanguage: String = "English"): Result {
        require(file.length() <= MAX_PACKAGE_BYTES) { "Das Paket ist zu groß (über 64 MB)." }
        val dbFile = unpack(file, context)
        try {
            val notes = readNotes(dbFile)
            val dao = AppDatabase.getInstance(context).savedVocabularyDao()
            val existing = dao.getAllOnce().mapTo(HashSet()) { it.senseKey }
            var imported = 0
            var duplicates = 0
            var skipped = 0
            val now = System.currentTimeMillis()
            notes.forEach { note ->
                val word = note.front
                // Blank backs are skipped too: save() would reject a blank translation, so the
                // import never writes a card it could not have saved through the normal flow.
                if (word.isBlank() || note.back.isBlank()) {
                    skipped++
                    return@forEach
                }
                val key = listOf(word, word, "", targetLanguage)
                    .joinToString("|") { it.trim().lowercase(Locale.GERMAN) }
                if (!existing.add(key)) {
                    duplicates++
                    return@forEach
                }
                dao.insert(
                    SavedWordSenseEntity(
                        id = "saved-word:" + AuthenticLessonStore.fingerprint(key),
                        senseKey = key,
                        word = word,
                        lemma = word,
                        meaningDe = "",
                        translation = note.back,
                        targetLanguage = targetLanguage,
                        registerDe = registerFromTags(note.tags),
                        exampleDe = note.example,
                        contextSentence = "",
                        sourceTitle = note.sourceCredit,
                        sourceUrl = null,
                        provenance = "anki-import",
                        createdAt = now
                    )
                )
                imported++
            }
            return Result(imported, duplicates, skipped)
        } finally {
            dbFile.delete()
        }
    }

    private val SQLITE_MAGIC = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
    private val ZSTD_MAGIC = byteArrayOf(0x28, 0xb5.toByte(), 0x2f, 0xfd.toByte())

    /**
     * Extracts the first collection entry that is a plain SQLite database. A zstd-compressed
     * collection (current default exports) means the only real data is unreadable here - the plain
     * compat copy in those packages is an upgrade placeholder - so that package is refused with
     * re-export guidance instead of importing nothing or a placeholder note.
     */
    private fun unpack(apkg: File, context: Context): File {
        val dbFile = File(context.cacheDir, "anki-import-collection-${apkg.hashCode()}.anki2")
        ZipFile(apkg).use { zip ->
            // A zstd collection.anki21b means a current default export: its compat collection.anki2
            // is a placeholder, so the package is refused before that copy can be read as real data.
            zip.getEntry("collection.anki21b")?.let { entry ->
                val head = zip.getInputStream(entry).use { it.readNBytes(SQLITE_MAGIC.size) }
                if (head.copyOfRange(0, ZSTD_MAGIC.size.coerceAtMost(head.size)).contentEquals(ZSTD_MAGIC)) {
                    dbFile.delete()
                    error(
                        "Dieses Paket ist im aktuellen Anki-Format komprimiert, das Sonare nicht lesen kann. " +
                            "Exportiere das Deck in Anki erneut und aktiviere dabei 'Ältere Anki-Versionen unterstützen'."
                    )
                }
            }
            for (name in listOf("collection.anki21b", "collection.anki21", "collection.anki2")) {
                val entry = zip.getEntry(name) ?: continue
                val head = zip.getInputStream(entry).use { it.readNBytes(SQLITE_MAGIC.size) }
                if (head.contentEquals(SQLITE_MAGIC)) {
                    zip.getInputStream(entry).use { input ->
                        dbFile.outputStream().use { input.copyTo(it) }
                    }
                    return dbFile
                }
            }
            dbFile.delete()
            error("Keine Anki-Sammlung in dieser Datei")
        }
    }

    /** Parses the collection in one pass: model field names from col, note rows from notes. */
    private fun readNotes(dbFile: File): List<ImportedNote> {
        val db = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            val modelFields = mutableMapOf<Long, List<String>>()
            val hasFieldsTable = db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type='table' AND name='fields'", null
            ).use { it.moveToFirst() }
            if (hasFieldsTable) {
                // Current Anki schema (collection.anki21): one row per field, ordered by model + position.
                db.rawQuery("SELECT ntid, name FROM fields ORDER BY ntid, ord", null).use { c ->
                    while (c.moveToNext()) {
                        val ntid = c.getLong(0)
                        modelFields[ntid] = modelFields.getOrDefault(ntid, emptyList()) + c.getString(1)
                    }
                }
            } else {
                // Legacy schema (collection.anki2): field names inside the col.models JSON.
                db.rawQuery("SELECT models FROM col", null).use { c ->
                    if (c.moveToFirst()) {
                        val models = JSONObject(c.getString(0))
                        models.keys().forEach { k ->
                            val m = models.getJSONObject(k)
                            val flds = m.getJSONArray("flds")
                            modelFields[m.optLong("id", k.toLongOrNull() ?: 0L)] =
                                (0 until flds.length()).map { flds.getJSONObject(it).optString("name") }
                        }
                    }
                }
            }
            val notes = mutableListOf<ImportedNote>()
            db.rawQuery("SELECT mid, flds, tags FROM notes", null).use { c ->
                while (c.moveToNext()) {
                    val modelId = c.getLong(0)
                    val flds = c.getString(1).split(FIELD_SEPARATOR)
                    val tags = c.getString(2).trim().split(' ').filter { it.isNotBlank() }
                    val names = modelFields[modelId].orEmpty()
                    fun indexOf(candidates: List<String>, fallback: Int): Int {
                        val byName = names.indexOfFirst { it.trim().lowercase(Locale.GERMAN) in candidates }
                        return if (byName >= 0) byName else fallback.coerceIn(0, (flds.size - 1).coerceAtLeast(0))
                    }
                    fun optional(candidates: List<String>): String {
                        val i = names.indexOfFirst { it.trim().lowercase(Locale.GERMAN) in candidates }
                        return if (i >= 0) stripHtml(flds.getOrElse(i) { "" }) else ""
                    }
                    notes += ImportedNote(
                        front = stripHtml(flds.getOrElse(indexOf(FRONT_NAMES, 0)) { "" }),
                        back = stripHtml(flds.getOrElse(indexOf(BACK_NAMES, 1)) { "" }),
                        example = optional(EXAMPLE_NAMES),
                        sourceCredit = optional(SOURCE_NAMES),
                        tags = tags
                    )
                }
            }
            return notes
        } finally {
            db.close()
        }
    }

    private fun registerFromTags(tags: List<String>): String =
        tags.firstOrNull { it.lowercase(Locale.GERMAN) in KNOWN_REGISTERS }?.lowercase(Locale.GERMAN) ?: ""

    /** Anki fields are HTML: line breaks for block tags, every other tag dropped, entities decoded. */
    internal fun stripHtml(raw: String): String {
        var s = raw
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</(div|p|li)>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), "")
        val entities = listOf("&nbsp;" to " ", "&amp;" to "&", "&lt;" to "<", "&gt;" to ">",
            "&quot;" to "\"", "&#39;" to "'", "&apos;" to "'", "&auml;" to "ä", "&ouml;" to "ö",
            "&uuml;" to "ü", "&Auml;" to "Ä", "&Ouml;" to "Ö", "&Uuml;" to "Ü", "&szlig;" to "ß")
        entities.forEach { (k, v) -> s = s.replace(k, v) }
        return s.lines().joinToString("\n") { it.trim() }.trim()
    }
}
