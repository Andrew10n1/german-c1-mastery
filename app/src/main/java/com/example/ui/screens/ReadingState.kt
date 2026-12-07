package com.example.ui.screens

import android.content.Context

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
        prefs.edit().putStringSet(KEY_READ, next).apply()
    }

    fun sizeIndex(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_SIZE, DEFAULT_SIZE_INDEX).coerceIn(0, SIZES_SP.lastIndex)

    fun setSizeIndex(context: Context, index: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_SIZE, index.coerceIn(0, SIZES_SP.lastIndex)).apply()
    }
}
