package com.example.data.curriculum

import android.content.Context
import com.example.data.resource.PersonalisationProfile
import com.example.data.resource.Register
import org.json.JSONArray
import org.json.JSONObject

/**
 * Loader for the field text banks (3 Dec 2026, Instinct). Lane O writes the banks; each item
 * carries tags (Fachgebiet ids plus topic names) so [PersonalisationProfile.pick] can choose
 * for the user's field mix, and optional "...Informell" variants chosen by register.
 * A missing, unreadable or empty bank returns an empty list; callers then keep their neutral
 * content, so nothing breaks without a bank.
 */
enum class FieldBankKind(val assetName: String, val arrayKey: String) {
    SCENARIOS("c1_field_scenarios.json", "scenarios"),
    ERROR_FEEDBACK("c1_field_error_feedback.json", "errorFeedback"),
    SPEAKING_PROMPTS("c1_field_speaking_prompts.json", "speakingPrompts"),
    PERSONAS("c1_field_personas.json", "personas")
}

/** One bank entry: stable id, its tags, and the raw JSON for typed readers to use. */
data class FieldBankItem(val id: String, val tags: Set<String>, val json: JSONObject) {
    /** Primary field id (first tag that is a Fachgebiet id), or null. */
    val fieldId: String?
        get() = tags.firstOrNull { t -> com.example.data.resource.Fachgebiet.byId(t) != null }

    /** Text for [key] in the given register; the "<key>Informell" variant when informal and present. */
    fun text(key: String, register: Register): String {
        if (register == Register.INFORMELL) {
            val v = json.optString(key + "Informell")
            if (v.isNotBlank()) return v
        }
        return json.optString(key)
    }
}

object FieldBankLoader {
    private val cache = java.util.concurrent.ConcurrentHashMap<FieldBankKind, List<FieldBankItem>>()

    /** Parse a bank file's text; never throws, bad input gives an empty list. */
    fun parse(text: String, kind: FieldBankKind): List<FieldBankItem> = try {
        val arr: JSONArray = JSONObject(text).optJSONArray(kind.arrayKey) ?: JSONArray()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id")
            if (id.isBlank()) return@mapNotNull null
            val tags = linkedSetOf<String>()
            o.optJSONArray("tags")?.let { t -> for (k in 0 until t.length()) t.optString(k).takeIf { s -> s.isNotBlank() }?.let(tags::add) }
            // The explicit field/context value counts as a tag even when "tags" omits it.
            listOf("field", "context").forEach { key -> o.optString(key).takeIf { it.isNotBlank() }?.let(tags::add) }
            FieldBankItem(id, tags, o)
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun load(context: Context, kind: FieldBankKind): List<FieldBankItem> =
        cache.getOrPut(kind) {
            try {
                parse(context.assets.open(kind.assetName).bufferedReader().use { it.readText() }, kind)
            } catch (_: Exception) {
                emptyList()
            }
        }

    /**
     * The item for slot [index] (a day, stint or session): the user's field for that slot
     * (weighted rotation), then the item of that field at that index within the field. With no
     * fields chosen, or no item for the field, the best tag match; null when nothing matches
     * (the caller then keeps its neutral content).
     */
    fun pickForSlot(items: List<FieldBankItem>, profile: PersonalisationProfile, index: Int): FieldBankItem? {
        if (items.isEmpty() || profile.isEmpty) return null
        val field = profile.fieldFor(index)
        if (field != null) {
            val ofField = items.filter { field.id in it.tags }
            if (ofField.isNotEmpty()) return ofField[Math.floorMod(index / maxOf(1, profile.fieldIds.size), ofField.size)]
        }
        return profile.pick(items, limit = 1, requireMatch = true) { it.tags }.firstOrNull()
    }

    /** Several items best first, for lists (Sprechen prompt pool, Prüfung task contexts). */
    fun pickMany(items: List<FieldBankItem>, profile: PersonalisationProfile, limit: Int): List<FieldBankItem> =
        profile.pick(items, limit = limit, requireMatch = true) { it.tags }

    /** Up to [limit] distinct items, one slot after another, so every selected field shows up (Sprechen personas). */
    fun pickDistinct(items: List<FieldBankItem>, profile: PersonalisationProfile, limit: Int): List<FieldBankItem> {
        val out = linkedMapOf<String, FieldBankItem>()
        var i = 0
        while (out.size < limit && i < limit * 4) {
            FieldBankLoader.pickForSlot(items, profile, i)?.let { out.putIfAbsent(it.id, it) }
            i++
        }
        return out.values.toList()
    }

    /** The scene for one day: the day's epoch number is the slot, so days rotate through the selected fields. */
    fun dailyPick(items: List<FieldBankItem>, profile: PersonalisationProfile, epochDay: Long): FieldBankItem? =
        pickForSlot(items, profile, Math.floorMod(epochDay, 100000L).toInt())
}
