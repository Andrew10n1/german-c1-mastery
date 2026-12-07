package com.example.ui.screens

import android.content.Context
import androidx.core.content.edit

/**
 * Small on-device state for the real-text reader (7 Dec 2026): which Originaltexte were read to the end
 * and the learner's reading size. Plain SharedPreferences; cleared by "Alle Lerndaten löschen" and
 * excluded from backup (see MainViewModel.deleteAllLearnerData and backup_rules.xml).
 */
internal object ReadingState {
    const val PREFS = "sonare_reading_state"
    private const val KEY_READ = "read_ids"
    private const val KEY_SIZE = "reader_size_index"

    /** Reading sizes in sp: small, default, large, extra large. */
    val SIZES_SP = intArrayOf(17, 19, 22, 25)
    const val DEFAULT_SIZE_INDEX = 1

    fun readIds(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_READ, emptySet()).orEmpty().toSet()

    fun setRead(context: Context, id: String, read: Boolean) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val next = readIds(context).let { if (read) it + id else it - id }
        prefs.edit { putStringSet(KEY_READ, next) }
    }

    fun sizeIndex(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_SIZE, DEFAULT_SIZE_INDEX).coerceIn(0, SIZES_SP.lastIndex)

    fun setSizeIndex(context: Context, index: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putInt(KEY_SIZE, index.coerceIn(0, SIZES_SP.lastIndex)) }
    }
}

/**
 * Pure rules of the Originaltexte reader (7 Dec 2026): how far through the text the learner is, and
 * the editorial sizing of the lead paragraph. No Android types so they are unit-testable.
 */
internal object ReaderTypography {
    /** Comfortable measure for body text; longer lines are harder to track on tablets and landscape. */
    const val MAX_MEASURE_DP = 640

    /** The first paragraph is set a little larger as an editorial lead-in. */
    const val LEAD_EXTRA_SP = 2

    fun leadSizeSp(baseSp: Int): Int = baseSp + LEAD_EXTRA_SP

    /** Size of paragraph [index]: the lead for the first one, the chosen reading size otherwise. */
    fun paragraphSizeSp(index: Int, baseSp: Int): Int = if (index == 0) leadSizeSp(baseSp) else baseSp

    /**
     * Share of the text that has scrolled past, 0..1. [firstVisibleIndex] is the first visible list
     * item, [visibleCount] how many items are on screen and [totalItems] the list size. When
     * everything fits on screen the text counts as fully visible (1).
     */
    fun progress(firstVisibleIndex: Int, visibleCount: Int, totalItems: Int): Float {
        val scrollable = totalItems - visibleCount
        if (totalItems <= 0 || scrollable <= 0) return 1f
        return (firstVisibleIndex.toFloat() / scrollable).coerceIn(0f, 1f)
    }

    fun percent(progress: Float): Int = (progress.coerceIn(0f, 1f) * 100f + 0.5f).toInt()

    /** Spoken state of the progress bar, e.g. "42 Prozent gelesen". */
    fun descriptionDe(progress: Float): String = "${percent(progress)} Prozent gelesen"
}
