package com.example.domain.vocabulary

import android.content.Context

/** Leitner state per card in SharedPreferences (no DB migration). Format: id -> "box,dueDay". */
class FlashcardStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("flashcards_v1", Context.MODE_PRIVATE)

    fun load(): Map<String, CardState> = runCatching {
        prefs.all.mapNotNull { (k, v) ->
            val p = (v as? String)?.split(",") ?: return@mapNotNull null
            val box = p.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
            val due = p.getOrNull(1)?.toLongOrNull() ?: return@mapNotNull null
            k to CardState(box, due)
        }.toMap()
    }.getOrDefault(emptyMap())

    fun save(id: String, state: CardState) {
        prefs.edit().putString(id, "${state.box},${state.dueDay}").apply()
    }
}
