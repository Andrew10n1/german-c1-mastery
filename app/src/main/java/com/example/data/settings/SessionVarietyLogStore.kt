package com.example.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.domain.engine.SessionContentEntry
import com.example.domain.engine.SessionVarietyLog
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

/**
 * Session-variety log persistence — 3 Dec 2026, Instinct.
 *
 * Stores the rolling session-content log (beat type, topic id, item id per played
 * beat — never personal data) as one JSON string in a preferences DataStore, the
 * same pattern as [ErrorJournalStore]: no Room migration, the log is small and
 * rolling by design. All merge/prune logic lives in [SessionVarietyLog]; this
 * class only serializes and persists.
 */
object SessionVarietyLogStore {

    private val KEY_LOG = stringPreferencesKey("session_variety_log_v1")

    suspend fun load(dataStore: DataStore<Preferences>): List<SessionContentEntry> {
        val raw = dataStore.data.first()[KEY_LOG] ?: return emptyList()
        return decode(raw)
    }

    /**
     * Append [additions] and persist. The read-merge-write runs inside one
     * [DataStore.edit] transaction so concurrent writers cannot lose updates.
     * Returns the updated log.
     */
    suspend fun record(
        dataStore: DataStore<Preferences>,
        additions: List<SessionContentEntry>,
        todayEpochDay: Long,
    ): List<SessionContentEntry> {
        var result: List<SessionContentEntry> = emptyList()
        dataStore.edit { prefs ->
            val current = prefs[KEY_LOG]?.let { decode(it) } ?: emptyList()
            result = SessionVarietyLog.record(current, additions, todayEpochDay)
            prefs[KEY_LOG] = encode(result)
        }
        return result
    }

    suspend fun clear(dataStore: DataStore<Preferences>) {
        dataStore.edit { it.remove(KEY_LOG) }
    }

    internal fun encode(entries: List<SessionContentEntry>): String {
        val array = JSONArray()
        entries.forEach { e ->
            array.put(JSONObject().apply {
                put("epochDay", e.epochDay)
                put("beatType", e.beatType)
                put("topicId", e.topicId)
                put("itemId", e.itemId)
            })
        }
        return array.toString()
    }

    internal fun decode(raw: String): List<SessionContentEntry> = runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            SessionContentEntry(
                epochDay = o.optLong("epochDay", 0L),
                beatType = o.optString("beatType", ""),
                topicId = o.optString("topicId", ""),
                itemId = o.optString("itemId", ""),
            )
        }
    }.getOrDefault(emptyList())
}

/** Variety-log store: no legacy SharedPreferences file (new feature), so the legacy name is a no-op. */
val Context.sessionVarietyLogDataStore: DataStore<Preferences>
    get() = AppPreferenceStores.get(this, "german_c1_session_variety", "german_c1_session_variety")
