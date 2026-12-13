package com.example.data.backup

import org.json.JSONArray
import org.json.JSONObject

/** One typed preference value, independent of DataStore and SharedPreferences. */
sealed class PrefValue {
    data class Bool(val value: Boolean) : PrefValue()
    data class Int32(val value: Int) : PrefValue()
    data class Int64(val value: Long) : PrefValue()
    data class Flt(val value: Float) : PrefValue()
    data class Dbl(val value: Double) : PrefValue()
    data class Str(val value: String) : PrefValue()
    data class StrSet(val value: Set<String>) : PrefValue()
}

/**
 * Raw dump of one Room table. Cells are null, Long, Double, String or ByteArray (SQLite's five
 * storage classes), so the dump needs no knowledge of the entity classes and survives column
 * additions.
 */
class TableDump(val columns: List<String>, val rows: List<List<Any?>>)

/**
 * Everything a backup carries, decoded and validated. Pure data: no Android types.
 *
 * Replace semantics: every store in [BackupScope] is cleared and refilled from here, so a store that
 * is absent from a file would silently erase local data. [validateComplete] therefore refuses files
 * that lack a section.
 */
class BackupPayload(
    val roomTables: Map<String, TableDump>,
    val dataStores: Map<String, Map<String, PrefValue>>,
    val sharedPrefs: Map<String, Map<String, PrefValue>>,
    val files: Map<String, Map<String, ByteArray>>
) {

    fun toJson(): JSONObject {
        val tables = JSONObject()
        roomTables.forEach { (name, dump) ->
            tables.put(
                name,
                JSONObject()
                    .put("columns", JSONArray(dump.columns))
                    .put("rows", JSONArray().also { rows -> dump.rows.forEach { rows.put(rowToJson(it)) } })
            )
        }
        return JSONObject()
            .put("roomTables", tables)
            .put("dataStores", prefsToJson(dataStores))
            .put("sharedPrefs", prefsToJson(sharedPrefs))
            .put(
                "files",
                JSONObject().also { root ->
                    files.forEach { (dir, entries) ->
                        root.put(dir, JSONObject().also { o -> entries.forEach { (n, b) -> o.put(n, BackupBase64.encode(b)) } })
                    }
                }
            )
    }

    /**
     * Throws [IllegalArgumentException] (message = what is missing) unless the payload covers the whole
     * scope. Tables missing from an OLDER Room version are tolerated: they did not exist then.
     */
    fun validateComplete(backupRoomVersion: Int, currentRoomVersion: Int) {
        val missingTables = BackupScope.ROOM_TABLES.filter { it !in roomTables }
        require(missingTables.isEmpty() || backupRoomVersion < currentRoomVersion) { "Tabellen fehlen: $missingTables" }
        val missingStores = BackupScope.DATA_STORES.filter { it !in dataStores }
        require(missingStores.isEmpty()) { "Einstellungen fehlen: $missingStores" }
        val missingPrefs = BackupScope.SHARED_PREFS.filter { it !in sharedPrefs }
        require(missingPrefs.isEmpty()) { "Einstellungen fehlen: $missingPrefs" }
        val missingDirs = BackupScope.FILE_DIRS.filter { it !in files }
        require(missingDirs.isEmpty()) { "Dateien fehlen: $missingDirs" }
    }

    companion object {

        /** @throws IllegalArgumentException for any structural problem; never returns a half-valid payload. */
        fun fromJson(json: JSONObject): BackupPayload = try {
            decode(json)
        } catch (e: org.json.JSONException) {
            throw IllegalArgumentException("json: ${e.message}")
        } catch (e: ClassCastException) {
            throw IllegalArgumentException("type: ${e.message}")
        }

        private fun decode(json: JSONObject): BackupPayload {
            val tablesJson = json.getJSONObject("roomTables")
            val tables = linkedMapOf<String, TableDump>()
            for (name in tablesJson.keys().asSequence().toList()) {
                require(name in BackupScope.ROOM_TABLES) { "Unbekannte Tabelle: $name" }
                val t = tablesJson.getJSONObject(name)
                val colsJson = t.getJSONArray("columns")
                val columns = (0 until colsJson.length()).map { colsJson.getString(it) }
                require(columns.isNotEmpty() && columns.all { BackupScope.isSafeIdentifier(it) } && columns.toSet().size == columns.size) {
                    "Ungültige Spalten in $name"
                }
                val rowsJson = t.getJSONArray("rows")
                val rows = (0 until rowsJson.length()).map { r ->
                    val row = rowsJson.getJSONArray(r)
                    require(row.length() == columns.size) { "Zeilenbreite in $name" }
                    (0 until row.length()).map { c -> cellFromJson(row.get(c)) }
                }
                tables[name] = TableDump(columns, rows)
            }
            return BackupPayload(
                roomTables = tables,
                dataStores = prefsFromJson(json.getJSONObject("dataStores"), BackupScope.DATA_STORES),
                sharedPrefs = prefsFromJson(json.getJSONObject("sharedPrefs"), BackupScope.ALL_SHARED_PREFS),
                files = filesFromJson(json.getJSONObject("files"))
            )
        }

        private fun rowToJson(row: List<Any?>): JSONArray {
            val array = JSONArray()
            row.forEach { cell ->
                array.put(
                    when (cell) {
                        null -> JSONObject.NULL
                        is Long -> cell
                        is Int -> cell.toLong()
                        is Double -> JSONObject().put("r", cell.toString())
                        is Float -> JSONObject().put("r", cell.toDouble().toString())
                        is String -> cell
                        is ByteArray -> JSONObject().put("b", BackupBase64.encode(cell))
                        else -> throw IllegalArgumentException("Zellentyp ${cell.javaClass.simpleName}")
                    }
                )
            }
            return array
        }

        private fun cellFromJson(value: Any?): Any? = when (value) {
            null, JSONObject.NULL -> null
            is Long -> value
            is Int -> value.toLong()
            is String -> value
            is JSONObject -> when {
                value.has("r") -> value.getString("r").toDouble()
                value.has("b") -> BackupBase64.decode(value.getString("b"))
                else -> throw IllegalArgumentException("Zelle")
            }
            else -> throw IllegalArgumentException("Zelle")
        }

        private fun prefsToJson(stores: Map<String, Map<String, PrefValue>>): JSONObject {
            val root = JSONObject()
            stores.forEach { (store, entries) ->
                val o = JSONObject()
                entries.forEach { (key, v) -> o.put(key, prefToJson(v)) }
                root.put(store, o)
            }
            return root
        }

        private fun prefToJson(v: PrefValue): JSONObject = when (v) {
            is PrefValue.Bool -> JSONObject().put("t", "bool").put("v", v.value)
            is PrefValue.Int32 -> JSONObject().put("t", "int").put("v", v.value.toString())
            is PrefValue.Int64 -> JSONObject().put("t", "long").put("v", v.value.toString())
            is PrefValue.Flt -> JSONObject().put("t", "float").put("v", v.value.toString())
            is PrefValue.Dbl -> JSONObject().put("t", "double").put("v", v.value.toString())
            is PrefValue.Str -> JSONObject().put("t", "str").put("v", v.value)
            is PrefValue.StrSet -> JSONObject().put("t", "set").put("v", JSONArray(v.value.sorted()))
        }

        private fun prefsFromJson(root: JSONObject, allowed: List<String>): Map<String, Map<String, PrefValue>> {
            val out = linkedMapOf<String, Map<String, PrefValue>>()
            for (store in root.keys().asSequence().toList()) {
                require(store in allowed) { "Unbekannter Speicher: $store" }
                val o = root.getJSONObject(store)
                val entries = linkedMapOf<String, PrefValue>()
                for (key in o.keys().asSequence().toList()) {
                    // Defence in depth: a hand-edited file must not smuggle keys back in.
                    if (BackupScope.isSensitiveKey(key)) continue
                    entries[key] = prefFromJson(o.getJSONObject(key))
                }
                out[store] = entries
            }
            return out
        }

        private fun prefFromJson(o: JSONObject): PrefValue = when (o.getString("t")) {
            "bool" -> PrefValue.Bool(o.getBoolean("v"))
            "int" -> PrefValue.Int32(o.getString("v").toInt())
            "long" -> PrefValue.Int64(o.getString("v").toLong())
            "float" -> PrefValue.Flt(o.getString("v").toFloat())
            "double" -> PrefValue.Dbl(o.getString("v").toDouble())
            "str" -> PrefValue.Str(o.getString("v"))
            "set" -> {
                val a = o.getJSONArray("v")
                PrefValue.StrSet((0 until a.length()).map { a.getString(it) }.toSet())
            }
            else -> throw IllegalArgumentException("Wertetyp")
        }

        private fun filesFromJson(root: JSONObject): Map<String, Map<String, ByteArray>> {
            val out = linkedMapOf<String, Map<String, ByteArray>>()
            for (dir in root.keys().asSequence().toList()) {
                require(dir in BackupScope.ALL_FILE_DIRS) { "Unbekannter Ordner: $dir" }
                val o = root.getJSONObject(dir)
                val entries = linkedMapOf<String, ByteArray>()
                for (name in o.keys().asSequence().toList()) {
                    require(BackupScope.isSafeFileName(name) && !BackupScope.isTransientFile(name)) { "Dateiname: $name" }
                    val bytes = BackupBase64.decode(o.getString(name))
                    require(bytes.size <= BackupScope.MAX_FILE_BYTES) { "Datei zu groß: $name" }
                    entries[name] = bytes
                }
                out[dir] = entries
            }
            return out
        }
    }
}
