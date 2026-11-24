package com.example.domain.vocabulary

import com.example.data.local.SavedWordReviewItem

/**
 * Collections view over the learner's saved words (feature review #7).
 * Pure grouping over existing fields — no persistence change, no invented
 * mastery stage. A self-rating never becomes a "mastery" group.
 */
enum class SavedVocabularyGrouping(val labelDe: String) {
    NONE("Alle"),
    BY_SOURCE("Quelle"),
    BY_REGISTER("Register"),
    BY_STATUS("Status");

    companion object {
        val options get() = entries.map { it.labelDe }
        fun fromIndex(index: Int): SavedVocabularyGrouping =
            entries.getOrNull(index) ?: NONE
    }
}

data class SavedVocabularyGroup(
    val key: String,
    val labelDe: String,
    val items: List<SavedWordReviewItem>
)

object SavedVocabularyCollections {

    fun group(
        items: List<SavedWordReviewItem>,
        mode: SavedVocabularyGrouping,
        now: Long = System.currentTimeMillis()
    ): List<SavedVocabularyGroup> {
        if (items.isEmpty()) return emptyList()
        if (mode == SavedVocabularyGrouping.NONE) {
            return listOf(SavedVocabularyGroup("all", "Alle Ausdrücke", items))
        }

        val keyed: List<Pair<String, SavedWordReviewItem>> = when (mode) {
            SavedVocabularyGrouping.BY_SOURCE -> items.map {
                (it.word.sourceTitle.trim().ifBlank { "Ohne Quelle" }) to it
            }
            SavedVocabularyGrouping.BY_REGISTER -> items.map {
                (it.word.registerDe.trim().ifBlank { "Ohne Registerangabe" }) to it
            }
            SavedVocabularyGrouping.BY_STATUS -> items.map { item ->
                val next = item.nextReviewAt
                val label = when {
                    next == null -> "Neu · nicht geplant"
                    next <= now -> "Fällig"
                    else -> "Geplant"
                }
                label to item
            }
            SavedVocabularyGrouping.NONE -> items.map { "all" to it }
        }

        return keyed.groupBy({ it.first }, { it.second })
            .map { (key, groupItems) -> SavedVocabularyGroup(key, key, groupItems) }
            .sortedWith(compareByDescending<SavedVocabularyGroup> { it.items.size }.thenBy { it.key })
    }

    /** Practice status only — never a mastery stage (self-ratings are not evidence). */
    fun statusLabelDe(item: SavedWordReviewItem, now: Long = System.currentTimeMillis()): String =
        when {
            item.nextReviewAt == null -> "Neu"
            item.nextReviewAt!! <= now -> "Fällig"
            else -> "Geplant"
        }
}
