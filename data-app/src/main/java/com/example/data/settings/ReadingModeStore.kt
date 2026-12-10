package com.example.data.settings

import android.content.Context
import androidx.core.content.edit

/**
 * Sepia/AMOLED reading modes (10 Dec 2026, item 10, lane S): the learner's preferred reading
 * appearance. Own file next to AppPreferenceStores so the lanes do not touch the same file; same
 * SharedPreferences pattern as ReadingState, cleared by "Alle Lerndaten löschen" together with the
 * other learner-state prefs.
 */
object ReadingModeStore {
    const val PREFS = "sonare_reading_mode"
    private const val KEY_MODE = "mode"

    const val MODE_STANDARD = 0
    const val MODE_SEPIA = 1
    const val MODE_AMOLED = 2

    val ALL_MODES = intArrayOf(MODE_STANDARD, MODE_SEPIA, MODE_AMOLED)

    fun mode(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_MODE, MODE_STANDARD)
            .let { if (it in ALL_MODES) it else MODE_STANDARD }

    fun setMode(context: Context, mode: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit { putInt(KEY_MODE, if (mode in ALL_MODES) mode else MODE_STANDARD) }
    }
}
