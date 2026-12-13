package com.example.coach

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.domain.errorjournal.MistakeCategory
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

/**
 * Coach memory persistence (13 Dec 2026). The session logs live as one JSON value in the Fehler-Journal DataStore
 * (`errorJournalDataStore`), next to the journal they summarise. That store is already in the learner backup (every key is
 * copied) and "Alle Lerndaten löschen" clears it whole, so the coach memory follows both without a new scope entry.
 */
object CoachMemoryStore {
    internal val KEY_SESSIONS = stringPreferencesKey("coach_sessions_v1")

    suspend fun load(dataStore: DataStore<Preferences>): List<CoachSessionLog> {
        val prefs = try {
            dataStore.data.first()
        } catch (error: java.io.IOException) {
            return emptyList()
        }
        return decode(prefs[KEY_SESSIONS] ?: return emptyList())
    }

    /** Appends one log inside a single edit transaction and keeps the newest [CoachPlanner.MAX_LOGS]. */
    suspend fun append(dataStore: DataStore<Preferences>, log: CoachSessionLog) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_SESSIONS]?.let { decode(it) }.orEmpty()
            prefs[KEY_SESSIONS] = encode(CoachPlanner.append(current, log))
        }
    }

    internal fun encode(logs: List<CoachSessionLog>): String {
        val arr = JSONArray()
        logs.forEach { l ->
            arr.put(
                JSONObject()
                    .put("at", l.epochSec)
                    .put("scenario", l.scenarioId)
                    .put("topic", l.topic.name)
                    .put("register", l.register.name)
                    .put("turns", l.learnerTurns)
                    .put("errors", l.errorCount)
                    .put("categories", JSONObject().apply { l.categoryCounts.forEach { (k, v) -> put(k.name, v) } })
                    .put("focus", JSONArray(l.focusKeys))
                    .put("hits", JSONArray(l.focusHits))
            )
        }
        return arr.toString()
    }

    /** Corrupt or unknown entries are skipped, never guessed. */
    internal fun decode(raw: String): List<CoachSessionLog> {
        val arr = try { JSONArray(raw) } catch (_: Exception) { return emptyList() }
        val out = ArrayList<CoachSessionLog>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val log = runCatching {
                val cats = o.optJSONObject("categories")
                val counts = LinkedHashMap<MistakeCategory, Int>()
                cats?.keys()?.forEach { k -> MistakeCategory.values().firstOrNull { it.name == k }?.let { counts[it] = cats.optInt(k) } }
                CoachSessionLog(
                    epochSec = o.getLong("at"),
                    scenarioId = o.getString("scenario"),
                    topic = CoachTopic.valueOf(o.getString("topic")),
                    register = CoachRegister.valueOf(o.getString("register")),
                    learnerTurns = o.optInt("turns"),
                    errorCount = o.optInt("errors"),
                    categoryCounts = counts,
                    focusKeys = o.optJSONArray("focus").strings(),
                    focusHits = o.optJSONArray("hits").strings(),
                )
            }.getOrNull() ?: continue
            out += log
        }
        return out
    }

    private fun JSONArray?.strings(): List<String> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotEmpty() } }
}
