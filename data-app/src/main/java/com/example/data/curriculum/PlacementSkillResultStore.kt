package com.example.data.curriculum

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.data.settings.AppPreferenceStores
import com.example.domain.engine.PlacementEvidence
import com.example.domain.engine.PlacementSkill
import com.example.domain.engine.SkillProfile
import com.example.domain.engine.SkillRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

/** Persists the per-skill placement result in its own DataStore file (4 Dec 2026, Instinct); no Room change.
 *  The planner can read [flow] or [load] to find the weakest measured skill. Only the latest result is kept. */
object PlacementSkillResultStore {
    private val KEY_JSON = stringPreferencesKey("profile_json")
    private val KEY_SAVED_AT = longPreferencesKey("saved_at_ms")

    data class Stored(val profile: SkillProfile, val savedAtMs: Long)

    private fun store(context: Context) =
        AppPreferenceStores.get(context, "german_c1_placement_skills", "german_c1_placement_skills_prefs")

    suspend fun save(context: Context, profile: SkillProfile, nowMs: Long = System.currentTimeMillis()) {
        store(context).edit {
            it[KEY_JSON] = toJson(profile)
            it[KEY_SAVED_AT] = nowMs
        }
    }

    fun flow(context: Context): Flow<Stored?> = store(context).data.map { prefs ->
        val raw = prefs[KEY_JSON] ?: return@map null
        fromJson(raw)?.let { Stored(it, prefs[KEY_SAVED_AT] ?: 0L) }
    }

    suspend fun load(context: Context): Stored? = flow(context).firstOrNull()

    fun toJson(profile: SkillProfile): String = JSONArray().apply {
        profile.rows.forEach { r ->
            put(JSONObject().apply {
                put("skill", r.skill.name); put("score", r.score.toDouble()); put("level", r.levelLabel)
                put("evidence", r.evidence.name); put("count", r.evidenceCount)
                r.extraRecordingScore?.let { put("extraScore", it.toDouble()) }
                r.extraRecordingLevel?.let { put("extraLevel", it) }
            })
        }
    }.toString()

    /** Null when the stored text is unreadable or lacks rows; unknown rows are skipped, never guessed. */
    fun fromJson(raw: String): SkillProfile? = runCatching {
        val arr = JSONArray(raw)
        val rows = (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val o = arr.getJSONObject(i)
                SkillRow(
                    skill = PlacementSkill.valueOf(o.getString("skill")),
                    score = o.getDouble("score").toFloat(),
                    levelLabel = o.getString("level"),
                    evidence = PlacementEvidence.valueOf(o.getString("evidence")),
                    evidenceCount = o.getInt("count"),
                    extraRecordingScore = if (o.has("extraScore")) o.getDouble("extraScore").toFloat() else null,
                    extraRecordingLevel = if (o.has("extraLevel")) o.getString("extraLevel") else null
                )
            }.getOrNull()
        }
        if (rows.isEmpty()) null else SkillProfile(rows)
    }.getOrNull()
}
