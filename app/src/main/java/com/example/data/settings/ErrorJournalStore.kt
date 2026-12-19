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
        // Bug sweep 8 Dec 2026: a corrupt preferences file made data.first() throw an IOException
        // into the produceState of the journal screens (crash on open); degrade to an empty journal.
        val prefs = try {
            dataStore.data.first()
        } catch (error: java.io.IOException) {
            return emptyList()
        }
        val raw = prefs[KEY_JOURNAL] ?: return emptyList()
        return decode(raw)
    }

    /** Journal-only read: missing data, unreadable data and partial recovery are distinct. */
    internal sealed interface JournalRead {
        data class Ready(val records: List<MistakeRecord>, val unreadableRows: Int = 0) : JournalRead
        data object Unavailable : JournalRead
    }

    internal suspend fun readJournal(dataStore: DataStore<Preferences>): JournalRead = try {
        val raw = dataStore.data.first()[KEY_JOURNAL]
        if (raw == null) JournalRead.Ready(emptyList()) else decodeJournalRead(raw)
    } catch (_: java.io.IOException) {
        JournalRead.Unavailable
    }

    internal fun decodeJournalRead(raw: String): JournalRead {
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return JournalRead.Unavailable
        val keys = hashSetOf<String>()
        val records = (0 until array.length()).mapNotNull { index ->
            runCatching { decodeRecord(array.getJSONObject(index)) }.getOrNull()?.takeIf { keys.add(it.key) }
        }
        if (array.length() > 0 && records.isEmpty()) return JournalRead.Unavailable
        return JournalRead.Ready(records, array.length() - records.size)
    }

    internal enum class WeakSpotChange { CorrectPair, IncorrectPair, MarkMastered }

    internal sealed interface WeakSpotWrite {
        data class Saved(val record: MistakeRecord) : WeakSpotWrite
        data class Changed(val current: MistakeRecord?) : WeakSpotWrite
        data object Unavailable : WeakSpotWrite
    }

    /** Update the observed journal record only. A stale tap or a partial recovery cannot rewrite the notebook. */
    internal suspend fun writeWeakSpot(
        dataStore: DataStore<Preferences>, expected: MistakeRecord, change: WeakSpotChange,
    ): WeakSpotWrite {
        var result: WeakSpotWrite = WeakSpotWrite.Unavailable
        try {
            dataStore.edit { prefs ->
                val raw = prefs[KEY_JOURNAL]
                val read = if (raw == null) JournalRead.Ready(emptyList()) else decodeJournalRead(raw)
                if (read !is JournalRead.Ready || read.unreadableRows != 0) return@edit
                val current = read.records.firstOrNull { it.key == expected.key }
                if (current == null || current != expected || current.mastered) {
                    result = WeakSpotWrite.Changed(current)
                    return@edit
                }
                val updated = when (change) {
                    WeakSpotChange.CorrectPair -> ErrorJournalEngine.markCorrect(read.records, current.key).first { it.key == current.key }
                    WeakSpotChange.IncorrectPair -> current.copy(consecutiveCorrect = 0)
                    WeakSpotChange.MarkMastered -> current.copy(mastered = true)
                }
                prefs[KEY_JOURNAL] = encode(read.records.map { if (it.key == current.key) updated else it })
                result = WeakSpotWrite.Saved(updated)
            }
        } catch (_: java.io.IOException) {
            return WeakSpotWrite.Unavailable
        }
        return result
    }

    /**
     * Record a mistake sighting and persist. The read-merge-write runs inside one
     * [DataStore.edit] transaction so concurrent callers cannot lose updates.
     * Returns the updated journal.
     */
    suspend fun record(
        dataStore: DataStore<Preferences>,
        observation: MistakeObservation,
    ): List<MistakeRecord> = update(dataStore) { ErrorJournalEngine.record(it, observation) }

    internal enum class SuggestionReceipt { Saved, AlreadyThere, Unavailable }

    /** Explicit adoption of a model suggestion is never counted as another observed slip. */
    internal suspend fun saveOwnTextSuggestion(
        dataStore: DataStore<Preferences>, observation: MistakeObservation,
    ): SuggestionReceipt {
        val key = ErrorJournalEngine.keyOf(observation.category, observation.wrongForm, observation.correctForm)
        var result = SuggestionReceipt.Unavailable
        try {
            dataStore.edit { prefs ->
                val read = prefs[KEY_JOURNAL]?.let(::decodeJournalRead) ?: JournalRead.Ready(emptyList())
                if (read !is JournalRead.Ready || read.unreadableRows != 0) return@edit
                if (read.records.any { it.key == key }) {
                    result = SuggestionReceipt.AlreadyThere
                    return@edit
                }
                val next = capRecords(ErrorJournalEngine.record(read.records, observation))
                if (next.any { it.key == key }) {
                    prefs[KEY_JOURNAL] = encode(next)
                    result = SuggestionReceipt.Saved
                }
            }
        } catch (_: java.io.IOException) {
            return SuggestionReceipt.Unavailable
        }
        return result
    }

    /** Mark a correct production for [key] and persist. Returns the updated journal. */
    suspend fun markCorrect(
        dataStore: DataStore<Preferences>,
        key: String,
    ): List<MistakeRecord> = update(dataStore) { ErrorJournalEngine.markCorrect(it, key) }

    /** The learner marks a weak spot "gemeistert": applies the engine's own streak rule until MASTERY_STREAK is reached. */
    suspend fun markMastered(
        dataStore: DataStore<Preferences>,
        key: String,
    ): List<MistakeRecord> = update(dataStore) { records ->
        (1..com.example.domain.errorjournal.MASTERY_STREAK).fold(records) { acc, _ -> ErrorJournalEngine.markCorrect(acc, key) }
    }

    /**
     * Mark a correct production of [correctForm] against every open record whose
     * correct form matches it (case-insensitive). Callers that only know the right
     * answer (quiz picks) use this to retire matching patterns.
     */
    suspend fun markCorrectForm(
        dataStore: DataStore<Preferences>,
        correctForm: String,
    ): List<MistakeRecord> = update(dataStore) { records ->
        val target = correctForm.trim().lowercase()
        records.filter { !it.mastered && it.correctForm.trim().lowercase() == target }
            .fold(records) { acc, r -> ErrorJournalEngine.markCorrect(acc, r.key) }
    }

    private suspend fun update(
        dataStore: DataStore<Preferences>,
        transform: (List<MistakeRecord>) -> List<MistakeRecord>,
    ): List<MistakeRecord> {
        var result: List<MistakeRecord> = emptyList()
        dataStore.edit { prefs ->
            val current = prefs[KEY_JOURNAL]?.let { decode(it) } ?: emptyList()
            result = capRecords(transform(current))
            prefs[KEY_JOURNAL] = encode(result)
        }
        return result
    }

    /** Active records are capped by recency; mastered records are never evicted. */
    internal fun capRecords(records: List<MistakeRecord>): List<MistakeRecord> {
        val (mastered, active) = records.partition { it.mastered }
        return active.sortedByDescending { it.lastSeenEpochSec }.take(MAX_RECORDS) + mastered
    }

    suspend fun clear(dataStore: DataStore<Preferences>) {
        dataStore.edit { it.remove(KEY_JOURNAL) }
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

    /** Corrupt payloads yield an empty journal; a single bad record is skipped, not fatal. */
    internal fun decode(raw: String): List<MistakeRecord> {
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<MistakeRecord>()
        for (i in 0 until array.length()) {
            val record = runCatching { decodeRecord(array.getJSONObject(i)) }.getOrNull() ?: continue
            out += record
        }
        return out
    }

    private fun decodeRecord(o: JSONObject): MistakeRecord {
            val skillsJson = o.getJSONArray("skills")
            val skills = buildSet {
                for (j in 0 until skillsJson.length()) {
                    runCatching { MistakeSkill.valueOf(skillsJson.getString(j)) }.getOrNull()?.let { add(it) }
                }
            }
            return MistakeRecord(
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
}

/** Journal store: no legacy SharedPreferences file (new feature), so the legacy name is a no-op. */
val Context.errorJournalDataStore: DataStore<Preferences>
    get() = AppPreferenceStores.get(this, "german_c1_error_journal", "german_c1_error_journal")
