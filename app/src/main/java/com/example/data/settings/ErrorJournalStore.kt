package com.example.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeObservation
import com.example.domain.errorjournal.MistakeRecord
import com.example.domain.errorjournal.MistakeSkill
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

/**
 * Fehler-Journal persistence — Lane H, 2 Dec 2026 (Instinct).
 *
 * Stores the learner's mistake journal as one JSON string in a preferences
 * DataStore (no Room migration). The journal is small by nature (recurring
 * mistakes, not every answer), so a single preference value is honest and
 * simple. All merge/score logic lives in [ErrorJournalEngine]; this class only
 * serializes and persists.
 */
object ErrorJournalStore {

    private val KEY_JOURNAL = stringPreferencesKey("error_journal_v1")
    private const val MAX_RECORDS = 200

    suspend fun load(dataStore: DataStore<Preferences>): List<MistakeRecord> {
        val raw = dataStore.data.first()[KEY_JOURNAL] ?: return emptyList()
        return decode(raw)
    }

    /** Record a mistake sighting and persist. Returns the updated journal. */
    suspend fun record(
        dataStore: DataStore<Preferences>,
        observation: MistakeObservation,
    ): List<MistakeRecord> {
        val updated = ErrorJournalEngine.record(load(dataStore), observation)
            .sortedByDescending { it.lastSeenEpochSec }
            .take(MAX_RECORDS)
        save(dataStore, updated)
        return updated
    }

    /** Mark a correct production for [key] and persist. Returns the updated journal. */
    suspend fun markCorrect(
        dataStore: DataStore<Preferences>,
        key: String,
    ): List<MistakeRecord> {
        val updated = ErrorJournalEngine.markCorrect(load(dataStore), key)
        save(dataStore, updated)
        return updated
    }

    suspend fun clear(dataStore: DataStore<Preferences>) {
        dataStore.edit { it.remove(KEY_JOURNAL) }
    }

    private suspend fun save(dataStore: DataStore<Preferences>, records: List<MistakeRecord>) {
        val encoded = encode(records)
        dataStore.edit { it[KEY_JOURNAL] = encoded }
    }

    internal fun encode(records: List<MistakeRecord>): String {
        val array = JSONArray()
        records.forEach { r ->
            array.put(JSONObject().apply {
                put("key", r.key)
                put("category", r.category.name)
                put("wrong", r.wrongForm)
                put("correct", r.correctForm)
                put("context", r.exampleContext)
                put("occurrences", r.occurrences)
                put("skills", JSONArray(r.skills.map { it.name }))
                put("firstSeen", r.firstSeenEpochSec)
                put("lastSeen", r.lastSeenEpochSec)
                put("consecutiveCorrect", r.consecutiveCorrect)
                put("mastered", r.mastered)
            })
        }
        return array.toString()
    }

    internal fun decode(raw: String): List<MistakeRecord> {
        val array = JSONArray(raw)
        val out = mutableListOf<MistakeRecord>()
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            val skillsJson = o.getJSONArray("skills")
            val skills = buildSet {
                for (j in 0 until skillsJson.length()) {
                    runCatching { MistakeSkill.valueOf(skillsJson.getString(j)) }.getOrNull()?.let { add(it) }
                }
            }
            out += MistakeRecord(
                key = o.getString("key"),
                category = runCatching { MistakeCategory.valueOf(o.getString("category")) }
                    .getOrDefault(MistakeCategory.WORD_CHOICE),
                wrongForm = o.getString("wrong"),
                correctForm = o.getString("correct"),
                exampleContext = o.optString("context", ""),
                occurrences = o.getInt("occurrences"),
                skills = skills,
                firstSeenEpochSec = o.getLong("firstSeen"),
                lastSeenEpochSec = o.getLong("lastSeen"),
                consecutiveCorrect = o.optInt("consecutiveCorrect", 0),
                mastered = o.optBoolean("mastered", false),
            )
        }
        return out
    }
}

/** Journal store: no legacy SharedPreferences file (new feature), so the legacy name is a no-op. */
val Context.errorJournalDataStore: DataStore<Preferences>
    get() = AppPreferenceStores.get(this, "german_c1_error_journal", "german_c1_error_journal")
