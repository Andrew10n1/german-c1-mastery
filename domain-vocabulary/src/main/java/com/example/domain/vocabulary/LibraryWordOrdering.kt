package com.example.domain.vocabulary

import com.example.data.local.SavedWordReviewItem

/** Sort orders offered in Bibliothek (30 Nov 2026, Instinct; uncompiled). */
enum class LibraryWordSort(val label: String) {
    NEWEST("Neueste"),
    ALPHABETICAL("A bis Z"),
    DUE("Fällig zuerst")
}

object LibraryWordOrdering {
    fun sorted(items: List<SavedWordReviewItem>, sort: LibraryWordSort): List<SavedWordReviewItem> = when (sort) {
        LibraryWordSort.NEWEST -> items.sortedByDescending { it.word.createdAt }
        LibraryWordSort.ALPHABETICAL -> items.sortedBy { it.word.lemma.ifBlank { it.word.word }.lowercase() }
        // Items with a schedule first (earliest due), unscheduled words after them.
        LibraryWordSort.DUE -> items.sortedWith(
            compareBy<SavedWordReviewItem> { it.nextReviewAt == null }.thenBy { it.nextReviewAt ?: Long.MAX_VALUE }
        )
    }

    /** Distinct source titles with their word counts, biggest first, blank titles skipped. */
    fun sourcesWithCounts(items: List<SavedWordReviewItem>): List<Pair<String, Int>> =
        items.map { it.word.sourceTitle.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }.eachCount()
            .toList()
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first.lowercase() })
}
