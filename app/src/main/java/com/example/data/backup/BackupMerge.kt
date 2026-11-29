package com.example.data.backup

import org.json.JSONArray
import org.json.JSONObject

/**
 * Cross-device state: a versioned, human-inspectable JSON envelope holding the
 * learner's progress (saved vocabulary, diagnostics rows, session progress
 * preferences) that can be exported to a file and imported on another device —
 * no account server needed; the file is the transport.
 *
 * The merge is pure and testable here: rows carry a `stamp` (millis) and the
 * importer keeps whichever side is newer, so re-importing an older backup can
 * never roll local progress back.
 */
object BackupMerge {

    const val SCHEMA_VERSION = 1
    const val TYPE = "german-c1-mastery-backup"

    data class Row(val id: String, val stamp: Long, val payload: JSONObject)

    data class Snapshot(
        val schemaVersion: Int,
        val deviceLabel: String,
        val createdAt: Long,
        val tables: Map<String, List<Row>>
    )

    fun envelope(snapshot: Snapshot): JSONObject = JSONObject().apply {
        put("type", TYPE)
        put("schemaVersion", snapshot.schemaVersion)
        put("deviceLabel", snapshot.deviceLabel)
        put("createdAt", snapshot.createdAt)
        put("tables", JSONObject().apply {
            snapshot.tables.forEach { (name, rows) ->
                put(name, JSONArray().apply {
                    rows.forEach { r ->
                        put(JSONObject().put("id", r.id).put("stamp", r.stamp).put("data", r.payload))
                    }
                })
            }
        })
    }

    fun parse(json: String): Snapshot? = runCatching {
        val root = JSONObject(json)
        if (root.optString("type") != TYPE) return null
        // D25 (29 Nov 2026): never import a backup written against a
        // different schema — its rows may not match the current entities,
        // and silently applying them could corrupt local state.
        if (root.optInt("schemaVersion", -1) != SCHEMA_VERSION) return null
        val tables = mutableMapOf<String, List<Row>>()
        val t = root.getJSONObject("tables")
        t.keys().asSequence().forEach { name ->
            tables[name] = t.getJSONArray(name).map { any ->
                val o = any as JSONObject
                Row(o.getString("id"), o.getLong("stamp"), o.getJSONObject("data"))
            }
        }
        Snapshot(root.getInt("schemaVersion"), root.optString("deviceLabel", ""), root.getLong("createdAt"), tables)
    }.getOrNull()

    /**
     * Merges [incoming] (from the backup file) over [local]. Per row, the newer
     * stamp wins; ties keep the local row. Rows only in one side are kept.
     * Returns id → row per table, ready for the DAO upsert loop.
     */
    fun merge(local: Map<String, List<Row>>, incoming: Map<String, List<Row>>): Map<String, List<Row>> {
        val tables = (local.keys + incoming.keys).toMutableSet()
        return tables.associateWith { table ->
            val byId = linkedMapOf<String, Row>()
            local[table].orEmpty().forEach { byId[it.id] = it }
            incoming[table].orEmpty().forEach { inc ->
                val cur = byId[inc.id]
                if (cur == null || inc.stamp > cur.stamp) byId[inc.id] = inc
            }
            byId.values.toList()
        }
    }

    fun rowOf(id: String, stamp: Long, data: JSONObject) = Row(id, stamp, data)
}

private inline fun <T> JSONArray.map(transform: (Any?) -> T): List<T> =
    (0 until length()).map { transform(get(it)) }
