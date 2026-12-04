package com.example.data.curriculum

import android.content.Context
import android.util.Log
import com.example.domain.engine.PlacementSkill
import org.json.JSONObject

/**
 * Per-skill placement bank (4 Dec 2026, Instinct). Asset `c1_placement_skill_bank.json`:
 *   items[{id, skill HOEREN|LESEN, difficultyTier 1-4, passageDe (LESEN) | transcriptDe (HOEREN, spoken by TTS) | audioUnitId (HOEREN fallback),
 *          promptDe, options[4], correctIndex, explanationDe}]
 *   canDo[{id, skill SPRECHEN|SCHREIBEN, tier 1-4, statementDe}]
 * A missing or broken file serves only the built-in can-do statements; a bad item is skipped.
 */
object PlacementSkillBankLoader {
    private const val TAG = "PlacementSkillBank"
    const val ASSET_NAME = "c1_placement_skill_bank.json"

    data class SkillItem(
        val id: String, val skill: PlacementSkill, val difficultyTier: Int,
        val passageDe: String?, val audioUnitId: String?, val transcriptDe: String?, val promptDe: String,
        val options: List<String>, val correctIndex: Int, val explanationDe: String
    )

    data class CanDoStatement(val id: String, val skill: PlacementSkill, val tier: Int, val statementDe: String)

    data class Bank(val items: List<SkillItem>, val canDo: List<CanDoStatement>)

    /** Built-in du-form statements so Sprechen and Schreiben always have a baseline, even without the asset. */
    val DEFAULT_CAN_DO: List<CanDoStatement> = listOf(
        CanDoStatement("cd_sp_1", PlacementSkill.SPRECHEN, 1, "Ich kann mich im Alltag verständigen und über vertraute Themen sprechen."),
        CanDoStatement("cd_sp_2", PlacementSkill.SPRECHEN, 2, "Ich kann meine Meinung begründen und auf Einwände kurz reagieren."),
        CanDoStatement("cd_sp_3", PlacementSkill.SPRECHEN, 3, "Ich kann in Besprechungen flüssig argumentieren und höflich widersprechen."),
        CanDoStatement("cd_sp_4", PlacementSkill.SPRECHEN, 4, "Ich kann spontan und genau über komplexe Themen sprechen, auch im formellen Register."),
        CanDoStatement("cd_wr_1", PlacementSkill.SCHREIBEN, 1, "Ich kann kurze, klare Nachrichten und E-Mails schreiben."),
        CanDoStatement("cd_wr_2", PlacementSkill.SCHREIBEN, 2, "Ich kann einen zusammenhängenden Text mit Begründungen schreiben."),
        CanDoStatement("cd_wr_3", PlacementSkill.SCHREIBEN, 3, "Ich kann einen formellen Brief oder eine Stellungnahme gut gegliedert schreiben."),
        CanDoStatement("cd_wr_4", PlacementSkill.SCHREIBEN, 4, "Ich kann komplexe Sachverhalte im passenden Stil schreiben, mit präzisem Wortschatz.")
    )

    fun load(context: Context?): Bank {
        if (context == null) return Bank(emptyList(), DEFAULT_CAN_DO)
        val raw = runCatching { context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() } }.getOrNull()
            ?: return Bank(emptyList(), DEFAULT_CAN_DO)
        return runCatching { parse(JSONObject(raw)) }
            .onFailure { Log.w(TAG, "$ASSET_NAME unreadable, using defaults: ${it.message}") }
            .getOrDefault(Bank(emptyList(), DEFAULT_CAN_DO))
    }

    fun parse(root: JSONObject): Bank {
        val seen = mutableSetOf<String>()
        val items = mutableListOf<SkillItem>()
        root.optJSONArray("items")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                runCatching {
                    val skill = PlacementSkill.valueOf(o.getString("skill"))
                    require(skill == PlacementSkill.HOEREN || skill == PlacementSkill.LESEN)
                    val options = o.getJSONArray("options").let { a -> (0 until a.length()).map(a::getString) }
                    val answer = o.getInt("correctIndex")
                    require(options.size == 4 && options.distinct().size == 4 && answer in options.indices)
                    val passage = o.optString("passageDe").ifBlank { null }
                    val audio = o.optString("audioUnitId").ifBlank { null }
                    val transcript = o.optString("transcriptDe").ifBlank { null }
                    require(if (skill == PlacementSkill.LESEN) passage != null else (transcript != null || audio != null))
                    val id = o.getString("id")
                    require(seen.add(id))
                    items += SkillItem(
                        id, skill, o.getInt("difficultyTier").coerceIn(1, 4), passage, audio, transcript,
                        o.getString("promptDe"), options, answer, o.getString("explanationDe")
                    )
                }.onFailure { Log.w(TAG, "Skipping placement skill item ${o.optString("id", "?")}: ${it.message}") }
            }
        }
        val canDo = mutableListOf<CanDoStatement>()
        root.optJSONArray("canDo")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                runCatching {
                    val skill = PlacementSkill.valueOf(o.getString("skill"))
                    require(skill == PlacementSkill.SPRECHEN || skill == PlacementSkill.SCHREIBEN)
                    canDo += CanDoStatement(o.getString("id"), skill, o.getInt("tier").coerceIn(1, 4), o.getString("statementDe"))
                }.onFailure { Log.w(TAG, "Skipping can-do ${o.optString("id", "?")}: ${it.message}") }
            }
        }
        return Bank(items, if (canDo.isEmpty()) DEFAULT_CAN_DO else canDo)
    }
}
