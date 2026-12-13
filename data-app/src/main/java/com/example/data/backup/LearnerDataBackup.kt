package com.example.data.backup

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.AppDatabase
import com.example.data.settings.AppPreferenceStores
import com.example.data.settings.OnboardingPrefs
import com.example.data.settings.commanderDataStore
import com.example.data.settings.contentDataStore
import com.example.data.settings.draftsDataStore
import com.example.data.settings.onboardingDataStore
import com.example.data.settings.podcastDataStore
import com.example.data.settings.readerDataStore
import com.example.data.settings.sessionProgressDataStore
import com.example.data.settings.videoPlaybackDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Android bridge of the Sonare backup (docs/design/backup-format.md): collects the learner data
 * named in [BackupScope] into a [BackupPayload], and applies a payload back with replace semantics.
 *
 * Everything is written through the app's own instances (the Room database, the singleton DataStores,
 * the cached SharedPreferences objects), never by swapping files underneath them, so no in-process
 * cache can later overwrite the restored data with stale values.
 *
 * The pure format/crypto/validation lives in [SonareBackupFormat]; this class only moves data.
 */
class LearnerDataBackup(context: Context, private val db: AppDatabase) {

    private val app: Context = context.applicationContext

    /** Version of the live Room schema; a file from a newer one is refused. */
    fun currentRoomVersion(): Int = db.openHelper.readableDatabase.version

    // ---- collect ------------------------------------------------------------------------------

    suspend fun collect(): BackupPayload {
        // One read transaction: the tables of a backup belong to one moment.
        val tables = db.withTransaction {
            val sdb = db.openHelper.readableDatabase
            val out = LinkedHashMap<String, TableDump>()
            for (table in BackupScope.ROOM_TABLES) out[table] = dumpTable(sdb, table)
            out
        }
        return withContext(Dispatchers.IO) {
            val stores = LinkedHashMap<String, Map<String, PrefValue>>()
            for (name in BackupScope.DATA_STORES) {
                val prefs = dataStore(name).data.catch { emit(emptyPreferences()) }.first()
                stores[name] = fromPreferences(prefs)
            }
            val shared = LinkedHashMap<String, Map<String, PrefValue>>()
            for (name in BackupScope.ALL_SHARED_PREFS) shared[name] = fromSharedPreferences(name)
            val files = LinkedHashMap<String, Map<String, ByteArray>>()
            for (dir in BackupScope.ALL_FILE_DIRS) files[dir] = readDirectory(dir, File(app.filesDir, dir))
            BackupPayload(tables, stores, shared, files)
        }
    }

    /** Collects and seals. The passphrase derivation is CPU work, so it runs off the main thread. */
    suspend fun export(passphrase: String?, deviceLabel: String, appVersion: String, nowMs: Long): ByteArray {
        val payload = collect()
        val meta = BackupMeta(nowMs, appVersion, currentRoomVersion(), deviceLabel)
        return withContext(Dispatchers.Default) { SonareBackupFormat.seal(payload, meta, passphrase) }
    }

    // ---- apply --------------------------------------------------------------------------------

    /**
     * Replaces the device's learner data with [payload]. All or nothing: the current state is
     * snapshotted first, and if any step fails the snapshot is applied the same way. The Room part is
     * one transaction; the other stores cannot share a transaction, hence the snapshot.
     */
    suspend fun apply(payload: BackupPayload): BackupOutcome<Unit> = withContext(Dispatchers.IO) {
        val safety = try {
            collect()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Safety snapshot failed; import refused", e)
            return@withContext BackupOutcome.Fail(BackupErrorCode.IO)
        }
        try {
            applyUnchecked(payload, markSetupDone = true)
            BackupOutcome.Ok(Unit)
        } catch (e: Exception) {
            Log.w(TAG, "Import failed; restoring the previous state", e)
            val restored = withContext(NonCancellable) {
                try {
                    applyUnchecked(safety, markSetupDone = false)
                    true
                } catch (inner: Exception) {
                    Log.e(TAG, "Rollback failed", inner)
                    false
                }
            }
            if (e is CancellationException) throw e
            if (restored) {
                BackupOutcome.Fail(BackupErrorCode.APPLY_FAILED)
            } else {
                BackupOutcome.Fail(
                    BackupError(
                        BackupErrorCode.APPLY_FAILED,
                        "Das Wiederherstellen hat nicht geklappt, und dein bisheriger Stand ist womöglich nicht vollständig zurückgesetzt. Starte die App neu und prüfe deine Daten."
                    )
                )
            }
        }
    }

    private suspend fun applyUnchecked(payload: BackupPayload, markSetupDone: Boolean) {
        // 1. Validate against the live schema and stage files. Nothing is deleted yet.
        val sdb = db.openHelper.writableDatabase
        val plans = BackupScope.ROOM_TABLES.map { table ->
            val live = liveColumns(sdb, table)
            val dump = payload.roomTables[table]
            if (dump != null) {
                BackupSchemaCheck.problem(table, dump, live)?.let { throw IllegalStateException(it) }
            } else {
                check(live.isNotEmpty()) { "Tabelle $table existiert nicht" }
            }
            TablePlan(table, dump, live)
        }
        val staged = stageFiles(payload.files)
        try {
            // 2. Room: one transaction, delete children first, insert parents first.
            db.withTransaction {
                val w = db.openHelper.writableDatabase
                for (table in BackupScope.ROOM_TABLES.asReversed()) w.execSQL("DELETE FROM \"$table\"")
                for (plan in plans) insertRows(w, plan)
            }
            // 3. Files.
            swapFiles(staged)
        } finally {
            staged.values.forEach { it.deleteRecursively() }
        }
        // 4. DataStores and SharedPreferences, through the live instances.
        for (name in BackupScope.DATA_STORES) writeDataStore(dataStore(name), payload.dataStores[name].orEmpty())
        for (name in BackupScope.SHARED_PREFS) writeSharedPreferences(name, payload.sharedPrefs[name].orEmpty())
        // Schema 3 optional prefs: only restored when the snapshot carries them, so an older snapshot leaves them as is.
        for (name in BackupScope.OPTIONAL_SHARED_PREFS) payload.sharedPrefs[name]?.let { writeSharedPreferences(name, it) }
        if (markSetupDone) markSetupDone()
    }

    private class TablePlan(val table: String, val dump: TableDump?, val live: List<LiveColumn>)

    // ---- Room ---------------------------------------------------------------------------------

    private fun dumpTable(sdb: SupportSQLiteDatabase, table: String): TableDump {
        sdb.query("SELECT * FROM \"$table\"").use { c ->
            val columns = c.columnNames.toList()
            val rows = ArrayList<List<Any?>>(c.count)
            while (c.moveToNext()) {
                val row = ArrayList<Any?>(columns.size)
                for (i in columns.indices) {
                    row.add(
                        when (c.getType(i)) {
                            Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
                            Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i)
                            Cursor.FIELD_TYPE_STRING -> c.getString(i)
                            Cursor.FIELD_TYPE_BLOB -> c.getBlob(i)
                            else -> null
                        }
                    )
                }
                rows.add(row)
            }
            return TableDump(columns, rows)
        }
    }

    private fun liveColumns(sdb: SupportSQLiteDatabase, table: String): List<LiveColumn> {
        sdb.query("PRAGMA table_info(\"$table\")").use { c ->
            val name = c.getColumnIndexOrThrow("name")
            val notNull = c.getColumnIndexOrThrow("notnull")
            val default = c.getColumnIndexOrThrow("dflt_value")
            val out = ArrayList<LiveColumn>()
            while (c.moveToNext()) {
                out.add(LiveColumn(c.getString(name), c.getInt(notNull) == 1, !c.isNull(default)))
            }
            return out
        }
    }

    private fun insertRows(w: SupportSQLiteDatabase, plan: TablePlan) {
        val dump = plan.dump ?: return
        val usable = BackupSchemaCheck.usableColumnIndexes(dump, plan.live)
        for (row in dump.rows) {
            val values = ContentValues()
            for (i in usable) {
                val column = dump.columns[i]
                when (val cell = row[i]) {
                    null -> values.putNull(column)
                    is Long -> values.put(column, cell)
                    is Double -> values.put(column, cell)
                    is String -> values.put(column, cell)
                    is ByteArray -> values.put(column, cell)
                    else -> throw IllegalStateException("Zellentyp in ${plan.table}")
                }
            }
            if (w.insert(plan.table, SQLiteDatabase.CONFLICT_REPLACE, values) == -1L) {
                throw IOException("Zeile in ${plan.table} konnte nicht geschrieben werden")
            }
        }
    }

    // ---- DataStore / SharedPreferences --------------------------------------------------------

    private fun dataStore(name: String): DataStore<Preferences> = when (name) {
        "german_c1_content" -> app.contentDataStore
        "german_c1_commander" -> app.commanderDataStore
        "german_c1_session_progress" -> app.sessionProgressDataStore
        "german_c1_reader" -> app.readerDataStore
        "german_c1_video_playback" -> app.videoPlaybackDataStore
        "german_c1_podcast" -> app.podcastDataStore
        "vocabulary_production_drafts" -> app.draftsDataStore
        // Same arguments as Context.errorJournalDataStore (app module, ErrorJournalStore.kt).
        "german_c1_error_journal" -> AppPreferenceStores.get(app, "german_c1_error_journal", "german_c1_error_journal")
        else -> throw IllegalArgumentException("Unbekannter Speicher: $name")
    }

    private fun fromPreferences(prefs: Preferences): Map<String, PrefValue> {
        val out = LinkedHashMap<String, PrefValue>()
        for ((key, value) in prefs.asMap()) {
            val name = key.name
            if (BackupScope.isSensitiveKey(name)) continue
            toPrefValue(value)?.let { out[name] = it }
        }
        return out
    }

    private fun toPrefValue(value: Any?): PrefValue? = when (value) {
        is Boolean -> PrefValue.Bool(value)
        is Int -> PrefValue.Int32(value)
        is Long -> PrefValue.Int64(value)
        is Float -> PrefValue.Flt(value)
        is Double -> PrefValue.Dbl(value)
        is String -> PrefValue.Str(value)
        is Set<*> -> PrefValue.StrSet(value.filterIsInstance<String>().toSet())
        else -> null // byte arrays: no Sonare store uses them
    }

    private suspend fun writeDataStore(store: DataStore<Preferences>, entries: Map<String, PrefValue>) {
        store.edit { prefs ->
            prefs.clear()
            for ((name, value) in entries) {
                if (BackupScope.isSensitiveKey(name)) continue
                when (value) {
                    is PrefValue.Bool -> prefs[booleanPreferencesKey(name)] = value.value
                    is PrefValue.Int32 -> prefs[intPreferencesKey(name)] = value.value
                    is PrefValue.Int64 -> prefs[longPreferencesKey(name)] = value.value
                    is PrefValue.Flt -> prefs[floatPreferencesKey(name)] = value.value
                    is PrefValue.Dbl -> prefs[doublePreferencesKey(name)] = value.value
                    is PrefValue.Str -> prefs[stringPreferencesKey(name)] = value.value
                    is PrefValue.StrSet -> prefs[stringSetPreferencesKey(name)] = value.value
                }
            }
        }
    }

    private fun fromSharedPreferences(name: String): Map<String, PrefValue> {
        val out = LinkedHashMap<String, PrefValue>()
        for ((key, value) in app.getSharedPreferences(name, Context.MODE_PRIVATE).all) {
            if (BackupScope.isSensitiveKey(key)) continue
            toPrefValue(value)?.let { out[key] = it }
        }
        return out
    }

    private fun writeSharedPreferences(name: String, entries: Map<String, PrefValue>) {
        val editor = app.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
        for ((key, value) in entries) {
            if (BackupScope.isSensitiveKey(key)) continue
            when (value) {
                is PrefValue.Bool -> editor.putBoolean(key, value.value)
                is PrefValue.Int32 -> editor.putInt(key, value.value)
                is PrefValue.Int64 -> editor.putLong(key, value.value)
                is PrefValue.Flt -> editor.putFloat(key, value.value)
                is PrefValue.Dbl -> editor.putString(key, value.value.toString())
                is PrefValue.Str -> editor.putString(key, value.value)
                is PrefValue.StrSet -> editor.putStringSet(key, HashSet(value.value))
            }
        }
        if (!editor.commit()) throw IOException("Einstellungen $name konnten nicht gespeichert werden")
    }

    /** A learner who restores a backup has used the app: skip the welcome and onboarding on this phone. */
    private suspend fun markSetupDone() {
        val first = app.getSharedPreferences("sonare_first_run", Context.MODE_PRIVATE).edit()
            .putBoolean("welcome_completed", true)
            .putBoolean("personalisation_done", true)
        if (!first.commit()) throw IOException("Start-Einstellungen konnten nicht gespeichert werden")
        app.onboardingDataStore.edit { it[OnboardingPrefs.ONBOARDING_COMPLETED] = true }
    }

    // ---- files --------------------------------------------------------------------------------

    private fun readDirectory(scopeDir: String, dir: File): Map<String, ByteArray> {
        val out = LinkedHashMap<String, ByteArray>()
        val children = dir.listFiles() ?: return out
        for (file in children.sortedBy { it.name }) {
            if (!file.isFile || !BackupScope.isSafeFileName(file.name) || BackupScope.isTransientFile(file.name)) continue
            if (!BackupScope.includesFile(scopeDir, file.name)) continue
            if (file.length() > BackupScope.MAX_FILE_BYTES) continue
            out[file.name] = file.readBytes()
        }
        return out
    }

    /** Writes each directory to `<dir>.import-tmp` and reads sizes back; the live directory is untouched. */
    private fun stageFiles(files: Map<String, Map<String, ByteArray>>): Map<String, File> {
        val staged = LinkedHashMap<String, File>()
        try {
            for (dir in BackupScope.ALL_FILE_DIRS) {
                // Optional directories missing from an older snapshot are left exactly as they are on the device.
                if (dir in BackupScope.OPTIONAL_FILE_DIRS && dir !in files) continue
                val tmp = File(app.filesDir, "$dir.import-tmp")
                tmp.deleteRecursively()
                File(app.filesDir, "$dir.import-old").deleteRecursively()
                if (!tmp.mkdirs()) throw IOException("Ordner $dir konnte nicht angelegt werden")
                staged[dir] = tmp
                for ((name, bytes) in files[dir].orEmpty()) {
                    require(BackupScope.isSafeFileName(name)) { "Dateiname $name" }
                    val target = File(tmp, name)
                    target.writeBytes(bytes)
                    if (target.length() != bytes.size.toLong()) throw IOException("Datei $name unvollständig geschrieben")
                }
            }
        } catch (e: Exception) {
            staged.values.forEach { it.deleteRecursively() }
            throw e
        }
        return staged
    }

    private fun swapFiles(staged: Map<String, File>) {
        val swapped = ArrayList<Triple<File, File, File>>() // target, old, staged
        try {
            for ((dir, tmp) in staged) {
                val target = File(app.filesDir, dir)
                val old = File(app.filesDir, "$dir.import-old")
                if (target.exists() && !target.renameTo(old)) throw IOException("Ordner $dir konnte nicht ersetzt werden")
                if (!tmp.renameTo(target)) {
                    if (old.exists()) old.renameTo(target)
                    throw IOException("Ordner $dir konnte nicht ersetzt werden")
                }
                swapped.add(Triple(target, old, tmp))
            }
        } catch (e: Exception) {
            // Put every already-swapped directory back before the caller restores the rest.
            for ((target, old, _) in swapped.asReversed()) {
                target.deleteRecursively()
                if (old.exists()) old.renameTo(target)
            }
            throw e
        }
        swapped.forEach { (_, old, _) -> old.deleteRecursively() }
    }

    private companion object {
        const val TAG = "LearnerDataBackup"
    }
}
