package com.example.data.resource

/** Register of an item or reply: where it is appropriate (3 Dec 2026, Instinct). */
enum class Register(val labelDe: String) {
    FORMELL("formell"), NEUTRAL("neutral"), INFORMELL("informell")
}

/** Sprachstil options. Both selected = mix; weights split the share. */
object Sprachstil {
    const val STANDARD = "STANDARD"
    const val UMGANGSSPRACHE = "UMGANGSSPRACHE"
    val ALL = listOf(STANDARD to "Standard C1", UMGANGSSPRACHE to "Umgangssprache")
}

/**
 * The personalisation spine (3 Dec 2026, Instinct): one immutable value that every consumer
 * reads (Entdecken, Tagesplan, Coach, Debrief, Sprechen, Prüfung, vocab). Nothing reads raw
 * preferences. Build it once in the view model; pass it down; ask it, don't re-derive.
 *
 * - [fields]: Fachgebiet id -> weight 0-100 (only weight > 0 counts).
 * - [interests]: selected interest topics.
 * - [styles]: Sprachstil id -> weight 0-100.
 *
 * Content opts in by tags: a candidate's tag set may contain Fachgebiet ids, topic names and
 * Register names. [pick] orders candidates by how well they match; with an empty profile or no
 * match it returns the input order, so neutral content keeps working.
 */
data class PersonalisationProfile(
    val fields: Map<String, Int> = emptyMap(),
    val interests: Set<String> = emptySet(),
    val styles: Map<String, Int> = emptyMap()
) {
    private val activeFields: List<Fachgebiet> =
        Fachgebiet.ALL.filter { (fields[it.id] ?: 0) > 0 }

    val isEmpty: Boolean get() = activeFields.isEmpty() && interests.isEmpty() && styleShares().size <= 1

    val fieldIds: Set<String> get() = activeFields.map { it.id }.toSet()

    /** Interests plus the topics of the selected fields. */
    fun effectiveInterests(): Set<String> = interests + activeFields.flatMap { it.topics }

    /** Share of one field in the mix, 0..1; fields sum to 1. */
    fun fieldShare(id: String): Float {
        val total = activeFields.sumOf { fields[it.id] ?: 0 }
        return if (total == 0) 0f else (fields[id] ?: 0).coerceAtLeast(0).toFloat() / total
    }

    fun styleShares(): Map<String, Float> {
        val on = Sprachstil.ALL.map { it.first }.filter { (styles[it] ?: 0) > 0 }
        if (on.isEmpty()) return mapOf(Sprachstil.STANDARD to 1f)
        val total = on.sumOf { styles[it] ?: 0 }.toFloat()
        return on.associateWith { (styles[it] ?: 0) / total }
    }

    /**
     * Deterministic weighted rotation: the field for slot [index] (a day, a stint, a session).
     * A 75/25 mix returns the heavier field in three of four consecutive indexes.
     */
    fun fieldFor(index: Int): Fachgebiet? {
        if (activeFields.isEmpty()) return null
        val slots = activeFields.flatMap { f -> List(((fields[f.id] ?: 50) / 25).coerceAtLeast(1)) { f } }
        return slots[Math.floorMod(index, slots.size)]
    }

    /** Register for slot [index], rotating by style weights (Standard only when none chosen). */
    fun registerFor(index: Int): Register {
        val shares = styleShares()
        val slots = shares.flatMap { (id, s) -> List((s * 4).toInt().coerceAtLeast(1)) { id } }
        val id = slots[Math.floorMod(index, slots.size)]
        return if (id == Sprachstil.UMGANGSSPRACHE) Register.INFORMELL else Register.NEUTRAL
    }

    /** Match strength of a tag set: field matches weigh by share, topics and register add. */
    fun score(tags: Set<String>): Float {
        val lower = tags.map { it.lowercase() }.toSet()
        var s = 0f
        for (f in activeFields) {
            if (f.id.lowercase() in lower) s += 4f * fieldShare(f.id) * activeFields.size
            else if (f.topics.any { it.lowercase() in lower }) s += 1f * fieldShare(f.id) * activeFields.size
        }
        s += interests.count { it.lowercase() in lower }
        if (Register.INFORMELL.name.lowercase() in lower) s += 2f * (styleShares()[Sprachstil.UMGANGSSPRACHE] ?: 0f)
        return s
    }

    /**
     * Candidates best first. Stable for ties. When nothing matches, the original order.
     * [limit] caps the result; [requireMatch] drops non-matching candidates (for "Für dich").
     */
    fun <T> pick(
        candidates: List<T>,
        limit: Int = Int.MAX_VALUE,
        requireMatch: Boolean = false,
        tags: (T) -> Set<String>
    ): List<T> {
        val scored = candidates.map { it to score(tags(it)) }
        val out = if (scored.none { it.second > 0f }) {
            if (requireMatch) emptyList() else candidates
        } else {
            val sorted = scored.sortedByDescending { it.second }.map { it.first }
            if (requireMatch) scored.filter { it.second > 0f }.sortedByDescending { it.second }.map { it.first } else sorted
        }
        return out.take(limit)
    }

    /** Short German line for Heute, e.g. "Automotive 50 · Coaching 50". Empty when no fields. */
    fun mixLabel(): String {
        if (activeFields.isEmpty()) return ""
        return activeFields.joinToString("  ·  ") { f ->
            "${f.shortDe} ${(fieldShare(f.id) * 100).toInt()}"
        }
    }

    /** One line for AI prompts: field mix, interests, register. Empty when nothing is chosen. */
    fun promptLine(): String {
        val parts = mutableListOf<String>()
        if (activeFields.isNotEmpty()) parts += "Fachgebiet " + activeFields.joinToString(", ") { "${it.labelDe} ${(fieldShare(it.id) * 100).toInt()}%" }
        if (interests.isNotEmpty()) parts += "Interessen " + interests.sorted().joinToString(", ")
        val shares = styleShares()
        if (shares.containsKey(Sprachstil.UMGANGSSPRACHE)) {
            parts += "Sprachstil " + shares.entries.joinToString(", ") { (id, v) ->
                "${if (id == Sprachstil.UMGANGSSPRACHE) "Umgangssprache (als informell kennzeichnen)" else "Standard C1"} ${(v * 100).toInt()}%"
            }
        }
        return if (parts.isEmpty()) "" else parts.joinToString("; ") + "."
    }

    /**
     * Live payoff line while the user turns the dial, e.g. "Heute: 2 Lesetexte zu Automotive
     * und Coaching, 1 Sprechrunde". Empty without fields. Counts come from the Tagesplan preview.
     */
    fun payoffLine(readings: Int, speakingRounds: Int): String {
        if (activeFields.isEmpty()) return ""
        val names = activeFields.map { it.shortDe }
        val where = if (names.size == 1) names[0] else names.dropLast(1).joinToString(", ") + " und " + names.last()
        val parts = mutableListOf<String>()
        if (readings > 0) parts += "$readings ${if (readings == 1) "Lesetext" else "Lesetexte"} zu $where"
        if (speakingRounds > 0) parts += "$speakingRounds ${if (speakingRounds == 1) "Sprechrunde" else "Sprechrunden"}"
        return if (parts.isEmpty()) "" else "Heute: " + parts.joinToString(", ")
    }

    companion object {
        const val SUGGESTION_INTERVAL_DAYS = 14

        /**
         * One new field to suggest every two weeks, as a quiet card on Heute (no notification).
         * Null while the interval has not passed, when no fields are chosen yet, or when all
         * fields are selected. [lastSuggestedEpochDay] < 0 means never suggested.
         */
        fun suggestField(selectedIds: Set<String>, lastSuggestedEpochDay: Long, todayEpochDay: Long): Fachgebiet? {
            if (selectedIds.isEmpty()) return null
            if (lastSuggestedEpochDay >= 0 && todayEpochDay - lastSuggestedEpochDay < SUGGESTION_INTERVAL_DAYS) return null
            return Fachgebiet.ALL.firstOrNull { it.id !in selectedIds }
        }
    }
}

// Lane A + Lane O (3 Dec 2026, Instinct): field-tagged text banks the consumers
// read through PersonalisationProfile.pick(). A missing or non-matching bank
// falls back to the existing neutral text; nothing below invents evidence.
// Schemas follow Lane O's c1_field_*.json bank layout (tags opt into the mix).

/** One field-specific typical-error item (c1_field_error_feedback.json). */
data class FieldErrorFeedback(
    val id: String,
    val fieldId: String = "",
    val pillarId: String = "",
    val archetypeId: String = "",
    val skillDomain: String = "",
    val contextSnippet: String = "",
    val situationDe: String = "",
    val typicalErrorDe: String = "",
    val correctedDe: String = "",
    val explanationDe: String = "",
    val explanationDeInformell: String = "",
    val c1AlternativesDe: List<String> = emptyList(),
    val tags: Set<String> = emptySet()
) {
    /** Explanation in the register the profile assigns to [index]. */
    fun explanationFor(register: Register): String =
        if (register == Register.INFORMELL && explanationDeInformell.isNotBlank()) {
            explanationDeInformell
        } else {
            explanationDe
        }

    companion object {
        fun fromJsonArray(json: String): List<FieldErrorFeedback> {
            // Lane O bank envelope: {"version":..., "provenance":..., "errorFeedback":[...]};
            // a bare array is accepted too.
            val arr = runCatching { org.json.JSONObject(json).optJSONArray("errorFeedback") }.getOrNull()
                ?: org.json.JSONArray(json)
            return (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val tags = o.optJSONArray("tags")?.let { t -> (0 until t.length()).map { t.getString(it) } }
                    ?: emptyList()
                val field = o.optString("field").ifBlank { o.optString("fieldId") }
                FieldErrorFeedback(
                    id = o.optString("id"),
                    fieldId = field,
                    pillarId = o.optString("pillarId"),
                    archetypeId = o.optString("archetypeId"),
                    skillDomain = o.optString("skillDomain"),
                    contextSnippet = o.optString("contextSnippet"),
                    situationDe = o.optString("situationDe"),
                    typicalErrorDe = o.optString("typicalErrorDe"),
                    correctedDe = o.optString("correctedDe"),
                    explanationDe = o.optString("explanationDe"),
                    explanationDeInformell = o.optString("explanationDeInformell"),
                    c1AlternativesDe = o.optJSONArray("c1AlternativesDe")
                        ?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList(),
                    tags = (tags + field).filter { it.isNotBlank() }.toSet()
                )
            }.filter { it.id.isNotBlank() }
        }
    }
}

/** One field-specific scenario entry (c1_field_scenarios.json, year-pack shape + tags). */
data class FieldScenario(
    val id: String,
    val scenarioFamilyId: String = "",
    val title: String = "",
    val skill: String = "",
    val context: String = "",
    val subRegister: String = "",
    val difficulty: String = "",
    val tags: Set<String> = emptySet()
) {
    companion object {
        fun fromJsonArray(json: String): List<FieldScenario> {
            // Lane O bank envelope: {"version":..., "provenance":..., "scenarios":[...]};
            // a bare array is accepted too.
            val arr = runCatching { org.json.JSONObject(json).optJSONArray("scenarios") }.getOrNull()
                ?: org.json.JSONArray(json)
            return (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val tags = o.optJSONArray("tags")?.let { t -> (0 until t.length()).map { t.getString(it) } }
                    ?: emptyList()
                FieldScenario(
                    id = o.optString("id"),
                    scenarioFamilyId = o.optString("scenarioFamilyId"),
                    title = o.optString("title"),
                    skill = o.optString("skill"),
                    context = o.optString("context"),
                    subRegister = o.optString("subRegister"),
                    difficulty = o.optString("difficulty"),
                    tags = (tags + o.optString("context") + o.optString("subRegister"))
                        .filter { it.isNotBlank() }.toSet()
                )
            }.filter { it.id.isNotBlank() }
        }
    }
}
